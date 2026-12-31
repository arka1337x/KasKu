package com.kasku.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kasku.app.*
import com.kasku.app.data.Anggaran
import com.kasku.app.notif.Notif

@Composable
fun AnggaranScreen(vm: KasViewModel) {
    val ctx = LocalContext.current
    val trx by vm.transaksi.collectAsStateWithLifecycle()
    val ang by vm.anggaran.collectAsStateWithLifecycle()
    val r = remember(trx) { hitungBulan(trx) }
    var hemat by remember { mutableStateOf(vm.prefs.modeHemat) }
    var edit by remember { mutableStateOf<Anggaran?>(null) }

    val totalBatas = ang.sumOf { it.batas }
    val totalBatasTampil = if (r.masuk > 0) r.masuk else totalBatas
    val terpakai = r.perKategori.values.sum()
    val hari = hariSampaiKiriman(vm.prefs).coerceAtLeast(1)
    val batasHarian = r.sisa.coerceAtLeast(0) / hari

    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
    ) {
        Judul("Anggaran", "Ketuk kategori untuk ubah batasnya")
        Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), color = CurrentLime) {
            Column(Modifier.padding(20.dp)) {
                Text("Terpakai dari ${rp(totalBatasTampil)}", fontSize = 13.sp, color = CurrentInk)
                Text(rp(terpakai), fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = CurrentInk)
                Spacer(Modifier.height(8.dp))
                Progres(if (totalBatasTampil > 0) terpakai.toFloat() / totalBatasTampil else 0f, CurrentInk, CurrentInk.copy(alpha = 0.2f))
            }
        }
        Spacer(Modifier.height(14.dp))
        Kartu {
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                ang.forEach { a ->
                    BarisKategori(a.kategori, r.perKategori[a.kategori] ?: 0L, a.batas) { edit = a }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Kartu {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Mode Hemat", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(
                        if (hemat) "Batas harian ${rp(batasHarian)} sampai kiriman datang ($hari hari lagi)."
                        else "Aktifkan untuk lihat batas pengeluaran harianmu.",
                        fontSize = 12.sp, color = CurrentAbu, lineHeight = 17.sp
                    )
                }
                Switch(
                    checked = hemat,
                    onCheckedChange = { 
                        hemat = it
                        vm.prefs.modeHemat = it
                        if (it) {
                            Notif.kirim(
                                ctx, 999,
                                "Mode Hemat Aktif 🛡️",
                                "Pengeluaran harianmu mulai dipantau. Yuk tahan jajan dan hemat demi targetmu!"
                            )
                        }
                    },
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = CurrentLime,
                        checkedThumbColor = Color.Black,
                        uncheckedTrackColor = if (LocalKasKuTheme.current.isDarkLatar) Color(0xFF3F3F46) else Color(0xFFE4E4E7),
                        uncheckedThumbColor = if (LocalKasKuTheme.current.isDarkLatar) Color(0xFFA1A1AA) else Color(0xFF71717A)
                    )
                )
            }
        }
        Spacer(Modifier.height(110.dp))
    }

    edit?.let { a ->
        DialogAngka("Batas ${a.kategori}", a.batas, onSimpan = { vm.simpanBatas(a.kategori, it); edit = null }, onBatal = { edit = null })
    }
}
