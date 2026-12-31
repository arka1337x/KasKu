package com.kasku.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kasku.app.data.Anggaran
import com.kasku.app.data.KasDatabase
import com.kasku.app.data.Prefs
import com.kasku.app.data.Transaksi
import com.kasku.app.notif.Notif
import com.kasku.app.notif.Pengingat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalCoroutinesApi::class)
class KasViewModel(app: Application) : AndroidViewModel(app) {
    val prefs = Prefs(app)

    private val _currentUser = MutableStateFlow(prefs.email)
    private val _isDataReady = MutableStateFlow(false)
    val isDataReady = _isDataReady.asStateFlow()

    private val _temaAplikasi = MutableStateFlow(prefs.temaAplikasi)
    val temaAplikasi = _temaAplikasi.asStateFlow()

    private val _userRevision = MutableStateFlow(0)
    val userRevision = _userRevision.asStateFlow()

    fun ubahTema(namaTema: String) {
        prefs.temaAplikasi = namaTema
        _temaAplikasi.value = namaTema
    }

    fun refreshUser() {
        _currentUser.value = prefs.email
        _temaAplikasi.value = prefs.temaAplikasi
        _userRevision.value++
    }

    val transaksi = _currentUser.flatMapLatest { email ->
        KasDatabase.get(getApplication(), email).dao().semuaTransaksi()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val anggaran = _currentUser.flatMapLatest { email ->
        KasDatabase.get(getApplication(), email).dao().semuaAnggaran()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            Pengingat.inisialisasiSemua(app)
            val email = _currentUser.value
            val dao = KasDatabase.get(app, email).dao()
            Kategori.semua.forEach { cat ->
                if (dao.batas(cat) == null) {
                    dao.simpanAnggaran(Anggaran(cat, Kategori.batasAwal[cat] ?: 150_000L))
                }
            }
            _isDataReady.value = true
            _currentUser.collectLatest { curEmail ->
                val curDao = KasDatabase.get(app, curEmail).dao()
                Kategori.semua.forEach { cat ->
                    if (curDao.batas(cat) == null) {
                        curDao.simpanAnggaran(Anggaran(cat, Kategori.batasAwal[cat] ?: 150_000L))
                    }
                }
            }
        }
    }

    private fun getDao() = KasDatabase.get(getApplication(), prefs.email).dao()

    fun tambah(jumlah: Long, tipe: String, kategori: String, akun: String, catatan: String) {
        viewModelScope.launch(Dispatchers.IO) {
            getDao().tambah(Transaksi(jumlah = jumlah, tipe = tipe, kategori = kategori, akun = akun, catatan = catatan, tanggal = System.currentTimeMillis()))
            if (tipe == Tipe.KELUAR) {
                withContext(Dispatchers.Main) {
                    cekBatas(kategori)
                }
            }
        }
    }

    fun simpanBatas(kategori: String, batas: Long) {
        viewModelScope.launch(Dispatchers.IO) { getDao().simpanAnggaran(Anggaran(kategori, batas)) }
    }

    fun resetAkunToZero(trxList: List<Transaksi>, akunTarget: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val dao = getDao()
            val akunSaldo = hitungSaldoAkun(trxList)
            when (akunTarget) {
                "Tunai" -> {
                    if (akunSaldo.tunai > 0) {
                        dao.tambah(Transaksi(jumlah = akunSaldo.tunai, tipe = Tipe.KELUAR, kategori = "Penyesuaian", akun = "Tunai", catatan = "Reset Tunai ke Rp 0", tanggal = System.currentTimeMillis()))
                    } else if (akunSaldo.tunai < 0) {
                        dao.tambah(Transaksi(jumlah = -akunSaldo.tunai, tipe = Tipe.MASUK, kategori = "Penyesuaian", akun = "Tunai", catatan = "Reset Tunai ke Rp 0", tanggal = System.currentTimeMillis()))
                    }
                }
                "Mobile Banking" -> {
                    if (akunSaldo.bank > 0) {
                        dao.tambah(Transaksi(jumlah = akunSaldo.bank, tipe = Tipe.KELUAR, kategori = "Penyesuaian", akun = "Mobile Banking", catatan = "Reset M-Banking ke Rp 0", tanggal = System.currentTimeMillis()))
                    } else if (akunSaldo.bank < 0) {
                        dao.tambah(Transaksi(jumlah = -akunSaldo.bank, tipe = Tipe.MASUK, kategori = "Penyesuaian", akun = "Mobile Banking", catatan = "Reset M-Banking ke Rp 0", tanggal = System.currentTimeMillis()))
                    }
                }
                "E-Wallet" -> {
                    if (akunSaldo.ewallet > 0) {
                        dao.tambah(Transaksi(jumlah = akunSaldo.ewallet, tipe = Tipe.KELUAR, kategori = "Penyesuaian", akun = "E-Wallet", catatan = "Reset E-Wallet ke Rp 0", tanggal = System.currentTimeMillis()))
                    } else if (akunSaldo.ewallet < 0) {
                        dao.tambah(Transaksi(jumlah = -akunSaldo.ewallet, tipe = Tipe.MASUK, kategori = "Penyesuaian", akun = "E-Wallet", catatan = "Reset E-Wallet ke Rp 0", tanggal = System.currentTimeMillis()))
                    }
                }
            }
        }
    }

    fun hapusSemuaRiwayat() {
        viewModelScope.launch(Dispatchers.IO) {
            getDao().hapusSemuaTransaksi()
        }
    }

    fun batalkanIsiSaldoTerakhir(onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                getDao().hapusIsiSaldoTerakhir()
                withContext(Dispatchers.Main) {
                    onResult(true, "Isi saldo terakhir berhasil dibatalkan. Saldo kembali semula!")
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    onResult(false, "Tidak ada transaksi isi saldo untuk dibatalkan.")
                }
            }
        }
    }

    fun batalkanPengeluaranTerakhir(onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                getDao().hapusPengeluaranTerakhir()
                withContext(Dispatchers.Main) {
                    onResult(true, "Pengeluaran terakhir berhasil dibatalkan. Saldo dikembalikan!")
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    onResult(false, "Tidak ada transaksi pengeluaran untuk dibatalkan.")
                }
            }
        }
    }

    fun transferAkun(jumlah: Long, dariAkun: String, keAkun: String, catatan: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val dao = getDao()
            val currentTime = System.currentTimeMillis()
            dao.tambah(Transaksi(jumlah = jumlah, tipe = Tipe.KELUAR, kategori = "Transfer", akun = dariAkun, catatan = catatan.ifBlank { "Transfer ke $keAkun" }, tanggal = currentTime))
            dao.tambah(Transaksi(jumlah = jumlah, tipe = Tipe.MASUK, kategori = "Transfer", akun = keAkun, catatan = catatan.ifBlank { "Transfer dari $dariAkun" }, tanggal = currentTime + 1))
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
