package com.kasku.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kasku.app.data.Anggaran
import com.kasku.app.data.KasDatabase
import com.kasku.app.data.Prefs
import com.kasku.app.data.Transaksi
import com.kasku.app.notif.Notif
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class KasViewModel(app: Application) : AndroidViewModel(app) {
    val prefs = Prefs(app)

    private val _currentUser = MutableStateFlow(prefs.email)

    fun refreshUser() {
        _currentUser.value = prefs.email
    }

    val transaksi = _currentUser.flatMapLatest { email ->
        KasDatabase.get(getApplication(), email).dao().semuaTransaksi()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val anggaran = _currentUser.flatMapLatest { email ->
        KasDatabase.get(getApplication(), email).dao().semuaAnggaran()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            _currentUser.collectLatest { email ->
                val dao = KasDatabase.get(getApplication(), email).dao()
                if (dao.jumlahAnggaran() == 0) {
                    Kategori.semua.forEach { dao.simpanAnggaran(Anggaran(it, Kategori.batasAwal.getValue(it))) }
                }
            }
        }
    }

    private fun getDao() = KasDatabase.get(getApplication(), prefs.email).dao()

    fun tambah(jumlah: Long, tipe: String, kategori: String, akun: String, catatan: String) {
        viewModelScope.launch {
            getDao().tambah(Transaksi(jumlah = jumlah, tipe = tipe, kategori = kategori, akun = akun, catatan = catatan, tanggal = System.currentTimeMillis()))
            if (tipe == Tipe.KELUAR) cekBatas(kategori)
        }
    }

    fun simpanBatas(kategori: String, batas: Long) {
        viewModelScope.launch { getDao().simpanAnggaran(Anggaran(kategori, batas)) }
    }

    fun resetSaldoToZero(currentSisa: Long) {
        viewModelScope.launch {
            val dao = getDao()
            if (currentSisa > 0) {
                dao.tambah(Transaksi(jumlah = currentSisa, tipe = Tipe.KELUAR, kategori = "Penyesuaian", akun = "Bank", catatan = "Reset saldo ke Rp 0", tanggal = System.currentTimeMillis()))
            } else if (currentSisa < 0) {
                dao.tambah(Transaksi(jumlah = -currentSisa, tipe = Tipe.MASUK, kategori = "Penyesuaian", akun = "Bank", catatan = "Reset saldo ke Rp 0", tanggal = System.currentTimeMillis()))
            }
        }
    }

    fun hapusSemuaRiwayat() {
        viewModelScope.launch {
            getDao().hapusSemuaTransaksi()
        }
    }

    private suspend fun cekBatas(k: String) {
        if (!prefs.reminder("batas", true)) return
        val dao = getDao()
        val batas = dao.batas(k) ?: return
        if (batas <= 0) return
        val terpakai = dao.totalKeluar(k, awalBulan())
        val persen = (terpakai * 100 / batas).toInt()
        if (persen >= 80) {
            Notif.kirim(
                getApplication(), 100 + k.hashCode() % 100,
                "$k sudah $persen% dari batas",
                "Terpakai ${rp(terpakai)} dari ${rp(batas)}. Tahan dulu ya!"
            )
        }
    }
}
