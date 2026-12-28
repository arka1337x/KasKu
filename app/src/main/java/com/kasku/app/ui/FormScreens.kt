package com.kasku.app.ui

import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kasku.app.*

@Composable
private fun Header(judul: String, onBack: () -> Unit) {
    Row(Modifier.padding(top = 16.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(onClick = onBack, shape = CircleShape, color = CurrentCardBg, shadowElevation = 3.dp, modifier = Modifier.size(44.dp)) {
            Box(contentAlignment = Alignment.Center) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Kembali", tint = CurrentTextPrimary) }
        }
        Spacer(Modifier.width(12.dp))
        Text(judul, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = CurrentTextPrimary)
    }
}

@Composable
private fun KolomNominal(nilai: String, onChange: (String) -> Unit) {
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), color = CurrentInk) {
        Column(Modifier.padding(20.dp)) {
            Text("Nominal", color = Color(0xFFB9C6BF), fontSize = 13.sp)
            TextField(
                value = nilai, onValueChange = { onChange(it.filter(Char::isDigit).take(13)) },
                prefix = { Text("Rp ", color = CurrentLime, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold) },
                textStyle = TextStyle(fontSize = 38.sp, fontWeight = FontWeight.ExtraBold, color = Color.White),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                    cursorColor = CurrentLime
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun Label(t: String) = Text(t, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = CurrentTextPrimary, modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))

@Composable
fun IsiSaldoScreen(vm: KasViewModel, onTransfer: () -> Unit, onSelesai: () -> Unit) {
    val ctx = LocalContext.current
    val trx by vm.transaksi.collectAsStateWithLifecycle()
    val r = remember(trx) { hitungBulan(trx) }
    var nominal by remember { mutableStateOf("") }
    var sumber by remember { mutableStateOf(Kategori.sumber[0]) }
    var tujuan by remember { mutableStateOf("Mobile Banking") }
    var catatan by remember { mutableStateOf("") }
    var targetResetAkun by remember { mutableStateOf<String?>(null) }
    var tampilkanDialogBatalkanIsi by remember { mutableStateOf(false) }
    var tampilkanDialogHapusRiwayat by remember { mutableStateOf(false) }
    val n = nominal.toLongOrNull() ?: 0L

    val isDark = LocalKasKuTheme.current.isDarkLatar
    val warnaOrange = if (isDark) Color(0xFFFB923C) else Color(0xFFC75100)
    val warnaMerah = if (isDark) Color(0xFFEF4444) else Color(0xFFDC2626)
    val warnaTransfer = CurrentTextPrimary

    Column(Modifier.fillMaxSize().statusBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        Header("Isi Saldo", onSelesai)
        KolomNominal(nominal) { nominal = it }
        BarisChip {
            listOf(100_000L, 250_000L, 500_000L, 1_000_000L).forEach {
                PilihChip(rpSingkat(it), n == it) { nominal = it.toString() }
            }
        }
        Label("Sumber Dana")
        BarisChip { Kategori.sumber.forEach { PilihChip(it, sumber == it) { sumber = it } } }
        Label("Masuk ke Akun / Kategori")
        BarisChip { listOf("Tunai", "Mobile Banking", "E-Wallet").forEach { PilihChip(it, tujuan == it) { tujuan = it } } }
        Spacer(Modifier.height(10.dp))
        KolomTeks(catatan, { catatan = it }, "Catatan (opsional)")
        Spacer(Modifier.height(14.dp))
        Kartu {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Saldo setelah diisi", fontSize = 13.sp, color = CurrentTextSecondary)
                Text(rp(r.sisa + n), fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = CurrentTextPrimary)
            }
        }
        Spacer(Modifier.height(14.dp))
        TombolUtama("Simpan saldo", enabled = n > 0) {
            vm.tambah(n, Tipe.MASUK, sumber, tujuan, catatan.ifBlank { "$sumber ($tujuan)" })
            onSelesai()
        }
        Spacer(Modifier.height(14.dp))
        Label("Reset Saldo Akun (Satu per satu)")
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { targetResetAkun = "Tunai" },
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = warnaOrange),
                border = BorderStroke(1.dp, warnaOrange.copy(alpha = 0.6f))
            ) {
                Text("Reset Tunai", fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
            OutlinedButton(
                onClick = { targetResetAkun = "Mobile Banking" },
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = warnaOrange),
                border = BorderStroke(1.dp, warnaOrange.copy(alpha = 0.6f))
            ) {
                Text("Reset M-Banking", fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = { targetResetAkun = "E-Wallet" },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = warnaOrange),
            border = BorderStroke(1.dp, warnaOrange.copy(alpha = 0.6f))
        ) {
            Text("Reset E-Wallet", fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = { tampilkanDialogBatalkanIsi = true },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = warnaOrange),
            border = BorderStroke(1.dp, warnaOrange.copy(alpha = 0.6f))
        ) {
            Text("Batalkan Isi Saldo Terakhir", fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = onTransfer,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = warnaTransfer),
            border = BorderStroke(1.dp, warnaTransfer.copy(alpha = 0.5f))
        ) {
            Text("Transfer Saldo Antar Akun", fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = { tampilkanDialogHapusRiwayat = true },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = warnaMerah),
            border = BorderStroke(1.dp, warnaMerah.copy(alpha = 0.6f))
        ) {
            Text("Hapus Semua Riwayat Transaksi", fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(24.dp))
    }

    targetResetAkun?.let { akun ->
        AlertDialog(
            onDismissRequest = { targetResetAkun = null },
            title = { Text("Reset $akun ke Rp 0?") },
            text = { Text("Saldo akun $akun saat ini akan disesuaikan menjadi Rp 0 melalui transaksi penyesuaian. Riwayat akun lainnya tetap aman.") },
            confirmButton = {
                TextButton(onClick = {
                    targetResetAkun = null
                    vm.resetAkunToZero(trx, akun)
                    onSelesai()
                }) {
                    Text("Ya, Reset $akun", color = warnaOrange, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { targetResetAkun = null }) {
                    Text("Batal")
                }
            }
        )
    }

    if (tampilkanDialogBatalkanIsi) {
        AlertDialog(
            onDismissRequest = { tampilkanDialogBatalkanIsi = false },
            title = { Text("Batalkan Isi Saldo Terakhir?") },
            text = { Text("Transaksi isi saldo terakhir akan dibatalkan/dihapus dan saldo akan kembali ke posisi sebelum diisi.") },
            confirmButton = {
                TextButton(onClick = {
                    tampilkanDialogBatalkanIsi = false
                    vm.batalkanIsiSaldoTerakhir { sukses, pesan ->
                        Toast.makeText(ctx, pesan, Toast.LENGTH_SHORT).show()
                        if (sukses) onSelesai()
                    }
                }) {
                    Text("Ya, Batalkan", color = warnaOrange, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { tampilkanDialogBatalkanIsi = false }) {
                    Text("Batal")
                }
            }
        )
    }

    if (tampilkanDialogHapusRiwayat) {
        AlertDialog(
            onDismissRequest = { tampilkanDialogHapusRiwayat = false },
            title = { Text("Hapus Semua Riwayat?") },
            text = { Text("Semua data transaksi akan dihapus permanen dari database dan saldo kembali menjadi Rp 0.") },
            confirmButton = {
                TextButton(onClick = {
                    tampilkanDialogHapusRiwayat = false
                    vm.hapusSemuaRiwayat()
                    onSelesai()
                }) {
                    Text("Ya, Hapus Semua", color = warnaMerah, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { tampilkanDialogHapusRiwayat = false }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
fun TambahScreen(vm: KasViewModel, onSelesai: () -> Unit) {
    val ctx = LocalContext.current
    val trx by vm.transaksi.collectAsStateWithLifecycle()
    val r = remember(trx) { hitungBulan(trx) }
    var nominal by remember { mutableStateOf("") }
    var kategori by remember { mutableStateOf(Kategori.semua.firstOrNull() ?: "Lainnya") }
    var sumberDana by remember { mutableStateOf("Mobile Banking") }
    var catatan by remember { mutableStateOf("") }
    var tampilkanDialogBatalkanKeluar by remember { mutableStateOf(false) }
    val n = nominal.toLongOrNull() ?: 0L

    val isDark = LocalKasKuTheme.current.isDarkLatar
    val warnaOrange = if (isDark) Color(0xFFFB923C) else Color(0xFFC75100)

    Column(Modifier.fillMaxSize().statusBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        Header("Catat Pengeluaran", onSelesai)
        Kartu {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Sisa Saldo Saat Ini", fontSize = 13.sp, color = CurrentTextSecondary)
                Text(rp(r.sisa), fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = if (r.sisa > 0) CurrentTextPrimary else Color.Red)
            }
        }
        Spacer(Modifier.height(10.dp))
        KolomNominal(nominal) { nominal = it }
        Label("Kategori")
        BarisChip { Kategori.semua.forEach { PilihChip(it, kategori == it) { kategori = it } } }
        Label("Ambil dari Akun")
        BarisChip { listOf("Tunai", "Mobile Banking", "E-Wallet").forEach { PilihChip(it, sumberDana == it) { sumberDana = it } } }
        Spacer(Modifier.height(10.dp))
        KolomTeks(catatan, { catatan = it }, "Catatan (contoh: kopi susu)")
        Spacer(Modifier.height(10.dp))
        Text("Tanggal: ${tanggalHariIni()}", fontSize = 13.sp, color = CurrentTextSecondary)
        Spacer(Modifier.height(18.dp))
        TombolUtama("Simpan", enabled = n > 0) {
            if (r.sisa <= 0) {
                Toast.makeText(ctx, "Saldo kosong! Harap isi saldo terlebih dahulu.", Toast.LENGTH_SHORT).show()
            } else if (n > r.sisa) {
                Toast.makeText(ctx, "Saldo tidak cukup! Sisa saldo kamu ${rp(r.sisa)}.", Toast.LENGTH_SHORT).show()
            } else {
                vm.tambah(n, Tipe.KELUAR, kategori, sumberDana, catatan.ifBlank { kategori })
                onSelesai()
            }
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = { tampilkanDialogBatalkanKeluar = true },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = warnaOrange),
            border = BorderStroke(1.dp, warnaOrange.copy(alpha = 0.6f))
        ) {
            Text("Batalkan Pengeluaran Terakhir", fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(24.dp))
    }

    if (tampilkanDialogBatalkanKeluar) {
        AlertDialog(
            onDismissRequest = { tampilkanDialogBatalkanKeluar = false },
            title = { Text("Batalkan Pengeluaran Terakhir?") },
            text = { Text("Transaksi pengeluaran terakhir akan dibatalkan/dihapus dan saldo akan dikembalikan ke posisi semula.") },
            confirmButton = {
                TextButton(onClick = {
                    tampilkanDialogBatalkanKeluar = false
                    vm.batalkanPengeluaranTerakhir { sukses, pesan ->
                        Toast.makeText(ctx, pesan, Toast.LENGTH_SHORT).show()
                        if (sukses) onSelesai()
                    }
                }) {
                    Text("Ya, Batalkan", color = warnaOrange, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { tampilkanDialogBatalkanKeluar = false }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
fun TransferScreen(vm: KasViewModel, onSelesai: () -> Unit) {
    val ctx = LocalContext.current
    var nominal by remember { mutableStateOf("") }
    var dariAkun by remember { mutableStateOf("Mobile Banking") }
    var keAkun by remember { mutableStateOf("Tunai") }
    var catatan by remember { mutableStateOf("") }
    val n = nominal.toLongOrNull() ?: 0L

    Column(Modifier.fillMaxSize().statusBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        Header("Transfer Saldo", onSelesai)
        KolomNominal(nominal) { nominal = it }
        BarisChip {
            listOf(50_000L, 100_000L, 250_000L, 500_000L).forEach {
                PilihChip(rpSingkat(it), n == it) { nominal = it.toString() }
            }
        }
        Label("Dari Akun (Sumber)")
        BarisChip { listOf("Tunai", "Mobile Banking", "E-Wallet").forEach { PilihChip(it, dariAkun == it) { dariAkun = it } } }
        Label("Ke Akun (Tujuan)")
        BarisChip { listOf("Tunai", "Mobile Banking", "E-Wallet").forEach { PilihChip(it, keAkun == it) { keAkun = it } } }
        Spacer(Modifier.height(10.dp))
        KolomTeks(catatan, { catatan = it }, "Catatan (opsional)")
        Spacer(Modifier.height(14.dp))
        TombolUtama("Transfer Saldo", enabled = n > 0 && dariAkun != keAkun) {
            if (dariAkun == keAkun) {
                Toast.makeText(ctx, "Akun sumber dan tujuan tidak boleh sama!", Toast.LENGTH_SHORT).show()
            } else {
                vm.transferAkun(n, dariAkun, keAkun, catatan.ifBlank { "Transfer dari $dariAkun ke $keAkun" })
                Toast.makeText(ctx, "Transfer berhasil!", Toast.LENGTH_SHORT).show()
                onSelesai()
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
