package com.kasku.app.ui

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kasku.app.*

@Composable
private fun Header(judul: String, subjudul: String? = null, onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            onClick = onBack,
            shape = CircleShape,
            color = CurrentCardBg,
            shadowElevation = 2.dp,
            modifier = Modifier.size(44.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Kembali", tint = CurrentTextPrimary)
            }
        }
        Spacer(Modifier.width(14.dp))
        Column {
            Text(judul, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold, color = CurrentTextPrimary)
            if (!subjudul.isNullOrBlank()) {
                Text(subjudul, fontSize = 12.sp, color = CurrentTextSecondary)
            }
        }
    }
}

@Composable
private fun KolomNominal(
    nilai: String,
    label: String = "Nominal",
    quickAmounts: List<Long> = emptyList(),
    rubahStyle: RubahNominalStyle = RubahNominalStyle.FAJAR,
    lautStyle: LautNominalStyle = LautNominalStyle.CAHAYA,
    serigalaStyle: SerigalaNominalStyle = SerigalaNominalStyle.BULAN,
    onChange: (String) -> Unit
) {
    val n = nilai.toLongOrNull() ?: 0L
    val isRubah = LocalKasKuTheme.current.id == "Rubah"
    val isLaut = LocalKasKuTheme.current.id == "Laut"
    val isSerigala = LocalKasKuTheme.current.id == "Serigala"
    val isKoi = LocalKasKuTheme.current.id == "Koi"
    val rpColor = when {
        isRubah && rubahStyle == RubahNominalStyle.MALAM -> Color(0xFFFFB454)
        isLaut -> Color(0xFF7CE8FF)
        isSerigala -> Color(0xFFDCE8FC)
        isKoi -> Color(0xFF5EEAD4)
        else -> CurrentLime
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = when {
            isRubah && rubahStyle == RubahNominalStyle.MALAM -> Color(0xFF191C33)
            isRubah -> Color(0xFF1B302F)
            isLaut && lautStyle == LautNominalStyle.PALUNG -> Color(0xFF040D1B)
            isLaut -> Color(0xFF09233D)
            isSerigala && serigalaStyle == SerigalaNominalStyle.SUNYI -> Color(0xFF0C1426)
            isSerigala -> Color(0xFF142442)
            isKoi -> Color(0xFF063026)
            else -> CurrentInk
        },
        shadowElevation = 4.dp
    ) {
        Box(Modifier.fillMaxWidth()) {
            when {
                isRubah -> RubahNominalCardBackground(style = rubahStyle, modifier = Modifier.matchParentSize())
                isLaut -> LautNominalCardBackground(style = lautStyle, modifier = Modifier.matchParentSize())
                isSerigala -> SerigalaNominalCardBackground(style = serigalaStyle, modifier = Modifier.matchParentSize())
                isKoi -> KoiNominalCardBackground(modifier = Modifier.matchParentSize())
            }
            Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                Text(label, color = Color.White.copy(alpha = 0.80f), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Rp ",
                        color = rpColor,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    BasicTextField(
                        value = nilai,
                        onValueChange = { onChange(it.filter(Char::isDigit).take(13)) },
                        singleLine = true,
                        textStyle = TextStyle(
                            fontSize = 30.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        ),
                        cursorBrush = SolidColor(rpColor),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (nilai.isEmpty()) {
                                    Text(
                                        "0",
                                        color = Color.White.copy(alpha = 0.35f),
                                        fontSize = 30.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                inner()
                            }
                        }
                    )
                }
                if (quickAmounts.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        quickAmounts.forEach { amt ->
                            val aktif = n == amt
                            Surface(
                                onClick = { onChange(amt.toString()) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (aktif) CurrentLime else Color.White.copy(alpha = if (isRubah || isLaut || isSerigala) 0.16f else 0.12f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        rpSingkat(amt),
                                        color = if (aktif) (if (isRubah) Color.White else if (isLaut) Color(0xFF041424) else if (isSerigala) Color(0xFF0B1526) else CurrentInk) else Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(t: String) {
    Text(
        t,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        color = CurrentTextSecondary,
        modifier = Modifier.padding(bottom = 6.dp)
    )
}

@Composable
private fun SegmentedAkunRow(
    selected: String,
    disabledAkun: String? = null,
    onSelect: (String) -> Unit
) {
    val isDark = LocalKasKuTheme.current.isDarkLatar
    val isLaut = LocalKasKuTheme.current.id == "Laut"
    val isSerigala = LocalKasKuTheme.current.id == "Serigala"
    val opsi = listOf("Tunai" to "Tunai", "Mobile Banking" to "M-Banking", "E-Wallet" to "E-Wallet")
    val trackColor = when {
        isLaut -> Color(0xFF102E4F).copy(alpha = 0.78f)
        isSerigala -> Color(0xFF1B2A46).copy(alpha = 0.78f)
        isDark -> Color(0xFF2B2E37)
        else -> CurrentLatar.copy(alpha = 0.9f)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(trackColor)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        opsi.forEach { (value, label) ->
            val aktif = selected == value
            val nonaktif = disabledAkun == value
            Surface(
                onClick = { if (!nonaktif) onSelect(value) },
                enabled = !nonaktif,
                shape = RoundedCornerShape(12.dp),
                color = if (aktif) CurrentLime else Color.Transparent,
                shadowElevation = if (aktif) 1.dp else 0.dp,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        label,
                        fontSize = 12.sp,
                        fontWeight = if (aktif) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = when {
                            nonaktif -> CurrentTextSecondary.copy(alpha = 0.4f)
                            aktif -> if (isLaut) Color(0xFF041424) else if (isSerigala) Color(0xFF0B1526) else if (isDark) Color.White else CurrentInk
                            else -> CurrentTextPrimary
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun InlineCatatanField(
    nilai: String,
    placeholder: String,
    onChange: (String) -> Unit
) {
    val isDark = LocalKasKuTheme.current.isDarkLatar
    val isLaut = LocalKasKuTheme.current.id == "Laut"
    val isSerigala = LocalKasKuTheme.current.id == "Serigala"
    val bg = when {
        isLaut -> Color(0xFF102E4F).copy(alpha = 0.78f)
        isSerigala -> Color(0xFF1B2A46).copy(alpha = 0.78f)
        isDark -> Color(0xFF2B2E37)
        else -> CurrentLatar.copy(alpha = 0.85f)
    }
    BasicTextField(
        value = nilai,
        onValueChange = onChange,
        singleLine = true,
        textStyle = TextStyle(fontSize = 14.sp, color = CurrentTextPrimary),
        cursorBrush = SolidColor(CurrentLime),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        decorationBox = { inner ->
            Box(contentAlignment = Alignment.CenterStart) {
                if (nilai.isEmpty()) {
                    Text(placeholder, color = CurrentTextSecondary.copy(alpha = 0.72f), fontSize = 13.sp)
                }
                inner()
            }
        }
    )
}

@Composable
private fun DividerHalus() {
    val isDark = LocalKasKuTheme.current.isDarkLatar
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 10.dp),
        thickness = 1.dp,
        color = if (isDark) Color.White.copy(alpha = 0.08f) else CurrentInk.copy(alpha = 0.07f)
    )
}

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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Header("Isi Saldo", "Tambah saldo ke akun pilihanmu", onSelesai)

        KolomNominal(
            nilai = nominal,
            label = "Nominal isi saldo",
            quickAmounts = listOf(100_000L, 250_000L, 500_000L, 1_000_000L),
            onChange = { nominal = it }
        )

        Spacer(Modifier.height(10.dp))

        // Grouped Form Card
        Kartu {
            SectionLabel("Sumber Dana")
            BarisChip {
                Kategori.sumber.forEach { item ->
                    PilihChip(item, sumber == item) { sumber = item }
                }
            }

            DividerHalus()

            SectionLabel("Masuk ke Akun")
            SegmentedAkunRow(selected = tujuan, onSelect = { tujuan = it })

            DividerHalus()

            SectionLabel("Catatan (opsional)")
            InlineCatatanField(
                nilai = catatan,
                placeholder = "Contoh: kiriman bulanan",
                onChange = { catatan = it }
            )
        }

        Spacer(Modifier.height(12.dp))

        // Summary Highlight
        Kartu {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Saldo setelah diisi", fontSize = 12.sp, color = CurrentTextSecondary)
                    if (n > 0) {
                        Text("+ ${rp(n)}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CurrentHijau)
                    }
                }
                Text(
                    rp(r.sisa + n),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = CurrentTextPrimary
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        TombolUtama("Simpan saldo", enabled = n > 0) {
            vm.tambah(n, Tipe.MASUK, sumber, tujuan, catatan.ifBlank { "$sumber ($tujuan)" })
            onSelesai()
        }

        Spacer(Modifier.height(14.dp))

        // Secondary & Management Actions grouped cleanly
        Kartu {
            SectionLabel("Kelola & Aksi Lainnya")

            OutlinedButton(
                onClick = onTransfer,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = CurrentTextPrimary),
                border = BorderStroke(1.dp, CurrentTextPrimary.copy(alpha = 0.25f))
            ) {
                Icon(Icons.Outlined.SwapHoriz, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Transfer Saldo Antar Akun", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }

            Spacer(Modifier.height(8.dp))

            OutlinedButton(
                onClick = { tampilkanDialogBatalkanIsi = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = warnaOrange),
                border = BorderStroke(1.dp, warnaOrange.copy(alpha = 0.45f))
            ) {
                Icon(Icons.Outlined.Restore, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Batalkan Isi Saldo Terakhir", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }

            DividerHalus()

            SectionLabel("Reset Saldo Akun ke Rp 0")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Tunai" to "Tunai", "Mobile Banking" to "M-Bank", "E-Wallet" to "E-Wallet").forEach { (akun, label) ->
                    OutlinedButton(
                        onClick = { targetResetAkun = akun },
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = warnaOrange),
                        border = BorderStroke(1.dp, warnaOrange.copy(alpha = 0.45f))
                    ) {
                        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }

            DividerHalus()

            TextButton(
                onClick = { tampilkanDialogHapusRiwayat = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.textButtonColors(contentColor = warnaMerah)
            ) {
                Icon(Icons.Outlined.DeleteOutline, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Hapus Semua Riwayat Transaksi", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }

        Spacer(Modifier.height(28.dp))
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
    val warnaMerah = if (isDark) Color(0xFFF87171) else Color(0xFFDC2626)
    val melebihiSaldo = n > r.sisa && r.sisa >= 0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Header("Catat Pengeluaran", "Catat belanja biar anggaran tetap aman", onSelesai)

        // Slim balance info strip
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = CurrentCardBg,
            shadowElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Outlined.AccountBalanceWallet,
                    contentDescription = null,
                    tint = CurrentHijau,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Sisa saldo", fontSize = 12.sp, color = CurrentTextSecondary, modifier = Modifier.weight(1f))
                Text(
                    rp(r.sisa),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (r.sisa > 0) CurrentTextPrimary else warnaMerah
                )
                if (melebihiSaldo && n > 0) {
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = warnaMerah.copy(alpha = 0.12f)
                    ) {
                        Text(
                            "Kurang",
                            color = warnaMerah,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        KolomNominal(
            nilai = nominal,
            label = "Nominal pengeluaran",
            quickAmounts = listOf(20_000L, 50_000L, 100_000L, 200_000L),
            rubahStyle = RubahNominalStyle.MALAM,
            lautStyle = LautNominalStyle.PALUNG,
            serigalaStyle = SerigalaNominalStyle.SUNYI,
            onChange = { nominal = it }
        )

        if (melebihiSaldo && n > 0) {
            Spacer(Modifier.height(6.dp))
            Text(
                "Nominal melebihi sisa saldo (${rp(r.sisa)}).",
                fontSize = 12.sp,
                color = warnaMerah,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        Spacer(Modifier.height(14.dp))

        // Grouped Form Card
        Kartu {
            SectionLabel("Kategori")
            BarisChip {
                Kategori.semua.forEach { item ->
                    PilihChip(item, kategori == item) { kategori = item }
                }
            }

            DividerHalus()

            SectionLabel("Ambil dari Akun")
            SegmentedAkunRow(selected = sumberDana, onSelect = { sumberDana = it })

            DividerHalus()

            SectionLabel("Catatan (opsional)")
            InlineCatatanField(
                nilai = catatan,
                placeholder = "Contoh: kopi susu / makan siang",
                onChange = { catatan = it }
            )

            DividerHalus()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Tanggal", fontSize = 13.sp, color = CurrentTextSecondary)
                Text(
                    tanggalHariIni(),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = CurrentTextPrimary
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        TombolUtama("Simpan pengeluaran", enabled = n > 0) {
            if (r.sisa <= 0) {
                Toast.makeText(ctx, "Saldo kosong! Harap isi saldo terlebih dahulu.", Toast.LENGTH_SHORT).show()
            } else if (n > r.sisa) {
                Toast.makeText(ctx, "Saldo tidak cukup! Sisa saldo kamu ${rp(r.sisa)}.", Toast.LENGTH_SHORT).show()
            } else {
                vm.tambah(n, Tipe.KELUAR, kategori, sumberDana, catatan.ifBlank { kategori })
                onSelesai()
            }
        }

        Spacer(Modifier.height(12.dp))

        OutlinedButton(
            onClick = { tampilkanDialogBatalkanKeluar = true },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = warnaOrange),
            border = BorderStroke(1.dp, warnaOrange.copy(alpha = 0.5f))
        ) {
            Icon(Icons.Outlined.Restore, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Batalkan Pengeluaran Terakhir", fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }

        Spacer(Modifier.height(28.dp))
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Header("Transfer Saldo", "Pindahkan saldo antar akun", onSelesai)

        KolomNominal(
            nilai = nominal,
            label = "Nominal transfer",
            quickAmounts = listOf(50_000L, 100_000L, 250_000L, 500_000L),
            onChange = { nominal = it }
        )

        Spacer(Modifier.height(14.dp))

        Kartu {
            SectionLabel("Dari Akun (Sumber)")
            SegmentedAkunRow(
                selected = dariAkun,
                disabledAkun = keAkun,
                onSelect = { dariAkun = it }
            )

            DividerHalus()

            SectionLabel("Ke Akun (Tujuan)")
            SegmentedAkunRow(
                selected = keAkun,
                disabledAkun = dariAkun,
                onSelect = { keAkun = it }
            )

            DividerHalus()

            SectionLabel("Catatan (opsional)")
            InlineCatatanField(
                nilai = catatan,
                placeholder = "Contoh: tarik tunai ATM",
                onChange = { catatan = it }
            )
        }

        Spacer(Modifier.height(16.dp))

        TombolUtama("Transfer Saldo", enabled = n > 0 && dariAkun != keAkun) {
            if (dariAkun == keAkun) {
                Toast.makeText(ctx, "Akun sumber dan tujuan tidak boleh sama!", Toast.LENGTH_SHORT).show()
            } else {
                vm.transferAkun(n, dariAkun, keAkun, catatan.ifBlank { "Transfer dari $dariAkun ke $keAkun" })
                Toast.makeText(ctx, "Transfer berhasil!", Toast.LENGTH_SHORT).show()
                onSelesai()
            }
        }

        Spacer(Modifier.height(28.dp))
    }
}
