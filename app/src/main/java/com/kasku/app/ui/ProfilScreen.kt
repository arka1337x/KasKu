package com.kasku.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import java.io.File
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kasku.app.*
import com.kasku.app.data.Transaksi

@Composable
fun ProfilScreen(vm: KasViewModel, onKeluar: () -> Unit) {
    val trx by vm.transaksi.collectAsStateWithLifecycle()
    val r = remember(trx) { hitungBulan(trx) }

    var email by remember { mutableStateOf(vm.prefs.email) }
    var namaLengkap by remember { mutableStateOf(vm.prefs.namaLengkap) }
    var bio by remember { mutableStateOf(vm.prefs.bio) }
    var avatarWarna by remember { mutableStateOf(vm.prefs.avatarWarna) }
    var avatarPath by remember { mutableStateOf(vm.prefs.avatarPath) }
    var targetNama by remember { mutableStateOf(vm.prefs.targetNama) }
    var targetNominal by remember { mutableLongStateOf(vm.prefs.targetNominal) }
    var tgl by remember { mutableIntStateOf(vm.prefs.tanggalKiriman) }
    var tipeKiriman by remember { mutableStateOf(vm.prefs.tipeKiriman) }

    val namaTampil = namaLengkap.ifBlank {
        email.substringBefore("@").replaceFirstChar { it.uppercase() }.ifBlank { "Kamu" }
    }

    var dialogEditProfil by remember { mutableStateOf(false) }
    var dialogEditTarget by remember { mutableStateOf(false) }
    var dialogEditTanggal by remember { mutableStateOf(false) }
    var dialogRekapCatatan by remember { mutableStateOf(false) }
    var dialogDiagramKeuangan by remember { mutableStateOf(false) }
    var dialogPanduan by remember { mutableStateOf(false) }
    var dialogEditTema by remember { mutableStateOf(false) }
    var dialogDeveloper by remember { mutableStateOf(false) }

    val temaAktif by vm.temaAplikasi.collectAsStateWithLifecycle()
    val temaData = remember(temaAktif) { DaftarTema.get(temaAktif) }

    var filterRekap by remember { mutableStateOf("Bulan Ini") }
    val rRekap = remember(trx, filterRekap) {
        when (filterRekap) {
            "Hari Ini" -> hitungHari(trx)
            "Minggu Ini" -> hitungMinggu(trx)
            else -> hitungBulan(trx)
        }
    }

    val terkumpul = r.sisa.coerceAtLeast(0)

    val avatarBitmap = remember(avatarPath) {
        avatarPath?.let { path ->
            val file = File(path)
            if (file.exists()) {
                BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
            } else null
        }
    }

    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(24.dp))

        // Avatar + Badge Edit
        Box(
            Modifier
                .size(92.dp)
                .clickable { dialogEditProfil = true },
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(getAvatarBgColor(avatarWarna)),
                contentAlignment = Alignment.Center
            ) {
                if (avatarBitmap != null) {
                    Image(
                        bitmap = avatarBitmap,
                        contentDescription = "Foto Profil",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                    )
                } else {
                    Text(
                        namaTampil.take(1).uppercase(),
                        fontSize = 38.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = getAvatarFgColor(avatarWarna)
                    )
                }
            }
            Box(
                Modifier
                    .size(28.dp)
                    .align(Alignment.BottomEnd)
                    .clip(CircleShape)
                    .background(CurrentInk)
                    .border(2.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.Edit, "Edit Profil", tint = CurrentLime, modifier = Modifier.size(14.dp))
            }
        }

        Spacer(Modifier.height(12.dp))
        Text(namaTampil, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
        Text(email, fontSize = 13.sp, color = CurrentAbu)

        if (bio.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CurrentHijauMuda,
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Text(
                    bio,
                    fontSize = 12.sp,
                    color = CurrentHijau,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        Spacer(Modifier.height(18.dp))

        // Stats
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Stat("${hitungStreak(trx)} hari", "Streak catat", Modifier.weight(1f))
            Stat(rpSingkat(terkumpul), "Sisa bulan ini", Modifier.weight(1f))
            Stat("${trx.size}", "Transaksi", Modifier.weight(1f).clickable { dialogRekapCatatan = true })
        }

        Spacer(Modifier.height(14.dp))

        // Target Card (Clickable to edit)
        Kartu(Modifier.clickable { dialogEditTarget = true }) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Savings, null, tint = CurrentHijau, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Target: $targetNama", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                Text("${rpSingkat(terkumpul)} / ${rpSingkat(targetNominal)}", fontSize = 13.sp, color = CurrentAbu)
            }
            Spacer(Modifier.height(10.dp))
            Progres(if (targetNominal > 0) terkumpul.toFloat() / targetNominal else 0f, CurrentHijau)
            Spacer(Modifier.height(4.dp))
            Text("Klik untuk ubah target tabungan", fontSize = 10.sp, color = CurrentAbu, modifier = Modifier.align(Alignment.End))
        }

        Spacer(Modifier.height(14.dp))

        // Rekap Keuangan Card
        Kartu {
            Text("Rekap Keuangan", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Spacer(Modifier.height(10.dp))
            BarisChip {
                listOf("Hari Ini", "Minggu Ini", "Bulan Ini").forEach { p ->
                    PilihChip(p, filterRekap == p) { filterRekap = p }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                MiniStatRekap("Masuk", rp(rRekap.masuk), Modifier.weight(1f))
                MiniStatRekap("Keluar", rp(rRekap.keluar), Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Sisa ($filterRekap)", fontSize = 13.sp, color = CurrentAbu)
                Text(rp(rRekap.sisa), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = if (rRekap.sisa >= 0) CurrentHijau else Color.Red)
            }
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.fillMaxWidth().clickable { dialogDiagramKeuangan = true },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Lihat Diagram & Grafik", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CurrentHijau)
                Icon(Icons.Outlined.ChevronRight, null, tint = CurrentHijau, modifier = Modifier.size(18.dp))
            }
        }

        Spacer(Modifier.height(14.dp))

        // Menu Profil
        Kartu {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BarisMenu(Icons.Outlined.Palette, "Tema Aplikasi", temaData.nama) { dialogEditTema = true }
                BarisMenu(Icons.AutoMirrored.Outlined.ReceiptLong, "Rekap Catatan Transaksi", "${trx.size} catatan") { dialogRekapCatatan = true }
                BarisMenu(Icons.AutoMirrored.Outlined.HelpOutline, "Panduan & Petunjuk Fitur", "") { dialogPanduan = true }
                BarisMenu(Icons.Outlined.Savings, "Target Tabungan", targetNama) { dialogEditTarget = true }
                val hariNama = listOf("", "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu")
                val subJadwal = if (tipeKiriman == "mingguan") {
                    "Setiap hari ${hariNama.getOrElse(tgl.coerceIn(1, 7)) { "Senin" }}"
                } else {
                    "Setiap tanggal $tgl"
                }
                BarisMenu(Icons.Outlined.CalendarMonth, "Jadwal Kiriman", subJadwal) { dialogEditTanggal = true }
                BarisMenu(Icons.Outlined.Code, "Developer Aplikasi", "ArkaDev") { dialogDeveloper = true }
                BarisMenu(Icons.AutoMirrored.Outlined.Logout, "Keluar", "") {
                    vm.prefs.sudahLogin = false
                    vm.prefs.email = ""
                    vm.refreshUser()
                    onKeluar()
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        Text("KasKu v1.0.0 • Developed by ArkaDev", fontSize = 12.sp, color = CurrentTextSecondary, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(110.dp))
    }

    // Dialog Developer Info
    if (dialogDeveloper) {
        DialogDeveloper(onTutup = { dialogDeveloper = false })
    }

    // Dialog Diagram Keuangan
    if (dialogDiagramKeuangan) {
        DialogDiagramKeuangan(
            trxList = trx,
            onTutup = { dialogDiagramKeuangan = false }
        )
    }

    // Dialog Panduan Fitur KasKu
    if (dialogPanduan) {
        PanduanDialog(
            onSelesai = { dialogPanduan = false }
        )
    }

    // Dialog Edit Tema Aplikasi
    if (dialogEditTema) {
        DialogEditTema(
            temaAktif = temaAktif,
            onPilihTema = { id ->
                vm.ubahTema(id)
            },
            onTutup = { dialogEditTema = false }
        )
    }

    // Dialog Rekap Catatan Transaksi
    if (dialogRekapCatatan) {
        DialogRekapCatatan(
            trxList = trx,
            onTutup = { dialogRekapCatatan = false }
        )
    }

    // Dialog Edit Profil (Nama, Bio, Warna Avatar, & Foto Profil)
    if (dialogEditProfil) {
        DialogEditProfil(
            namaAwal = namaLengkap,
            bioAwal = bio,
            warnaAwal = avatarWarna,
            avatarPathAwal = avatarPath,
            onSimpan = { n, b, w, p ->
                namaLengkap = n
                bio = b
                avatarWarna = w
                avatarPath = p
                vm.prefs.namaLengkap = n
                vm.prefs.bio = b
                vm.prefs.avatarWarna = w
                vm.prefs.avatarPath = p
                vm.refreshUser()
                dialogEditProfil = false
            },
            onBatal = { dialogEditProfil = false }
        )
    }

    // Dialog Edit Target Tabungan
    if (dialogEditTarget) {
        DialogEditTarget(
            namaTargetAwal = targetNama,
            nominalAwal = targetNominal,
            onSimpan = { n, nom ->
                targetNama = n
                targetNominal = nom
                vm.prefs.targetNama = n
                vm.prefs.targetNominal = nom
                dialogEditTarget = false
            },
            onBatal = { dialogEditTarget = false }
        )
    }

    // Dialog Edit Jadwal Kiriman
    if (dialogEditTanggal) {
        DialogEditJadwalKiriman(
            tipeAwal = tipeKiriman,
            nilaiAwal = tgl,
            onSimpan = { tipe, nilai ->
                tipeKiriman = tipe
                tgl = nilai
                vm.prefs.tipeKiriman = tipe
                vm.prefs.tanggalKiriman = nilai
                dialogEditTanggal = false
            },
            onBatal = { dialogEditTanggal = false }
        )
    }
}

@Composable
private fun DialogDiagramKeuangan(
    trxList: List<Transaksi>,
    onTutup: () -> Unit
) {
    var filterPeriode by remember { mutableStateOf("Bulan Ini") }

    val ringkasan = remember(trxList, filterPeriode) {
        when (filterPeriode) {
            "Hari Ini" -> hitungHari(trxList)
            "Minggu Ini" -> hitungMinggu(trxList)
            "Semua" -> {
                val normal = trxList.filter { it.kategori != "Penyesuaian" && it.kategori != "Transfer" }
                val keluar = normal.filter { it.tipe == Tipe.KELUAR }
                Ringkasan(
                    masuk = normal.filter { it.tipe == Tipe.MASUK }.sumOf { it.jumlah },
                    keluar = keluar.sumOf { it.jumlah },
                    perKategori = keluar.groupBy { it.kategori }.mapValues { e -> e.value.sumOf { it.jumlah } }
                )
            }
            else -> hitungBulan(trxList)
        }
    }

    val totalKeluar = ringkasan.keluar
    val totalMasuk = ringkasan.masuk

    fun warnaKategori(k: String): Color = when (k) {
        "Makan" -> Hijau
        "Jajan & kopi" -> Amber
        "Transport" -> Biru
        "Kuota & Pulsa" -> Color(0xFF06B6D4)
        "Lainnya" -> Color(0xFF8B5CF6)
        "Transfer" -> Color(0xFFEC4899)
        else -> Color(0xFF6B7280)
    }

    val kategoriBreakdown = remember(ringkasan) {
        ringkasan.perKategori.entries
            .filter { it.value > 0 }
            .sortedByDescending { it.value }
    }

    AlertDialog(
        onDismissRequest = onTutup,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 16.dp),
        properties = DialogProperties(usePlatformDefaultWidth = false),
        title = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Diagram Keuangan", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = CurrentTextPrimary)
                    Text("Visualisasi pengeluaran & grafik", fontSize = 12.sp, color = CurrentTextSecondary)
                }
                IconButton(onClick = onTutup) {
                    Icon(Icons.Outlined.Close, "Tutup", tint = CurrentTextPrimary)
                }
            }
        },
        text = {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Filter Periode
                BarisChip {
                    listOf("Hari Ini", "Minggu Ini", "Bulan Ini", "Semua").forEach { p ->
                        PilihChip(p, filterPeriode == p) { filterPeriode = p }
                    }
                }

                // Donut Chart Container
                Kartu {
                    Column(
                        Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Proporsi Pengeluaran", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = CurrentTextPrimary)
                        Spacer(Modifier.height(16.dp))

                        val isDarkChart = LocalKasKuTheme.current.isDarkLatar
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(170.dp)) {
                            Canvas(modifier = Modifier.size(160.dp)) {
                                var startAngle = -90f
                                val total = totalKeluar.toFloat()
                                if (total > 0f) {
                                    kategoriBreakdown.forEach { (cat, amount) ->
                                        val sweepAngle = (amount.toFloat() / total) * 360f
                                        drawArc(
                                            color = warnaKategori(cat),
                                            startAngle = startAngle,
                                            sweepAngle = sweepAngle,
                                            useCenter = false,
                                            style = Stroke(width = 32f)
                                        )
                                        startAngle += sweepAngle
                                    }
                                } else {
                                    drawArc(
                                        color = if (isDarkChart) Color(0xFF27272A) else Color(0xFFE9ECE7),
                                        startAngle = 0f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = Stroke(width = 32f)
                                    )
                                }
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Pengeluaran", fontSize = 11.sp, color = CurrentTextSecondary)
                                Text(
                                    rpSingkat(totalKeluar),
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = CurrentTextPrimary
                                )
                            }
                        }

                        Spacer(Modifier.height(16.dp))
                    }
                }

                // Rincian Kategori Chart
                Kartu {
                    Text("Detail Pengeluaran per Kategori", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = CurrentTextPrimary)
                    Spacer(Modifier.height(12.dp))

                    if (kategoriBreakdown.isEmpty()) {
                        Text("Belum ada pengeluaran pada periode ini.", fontSize = 12.sp, color = CurrentTextSecondary)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            kategoriBreakdown.forEach { (cat, amount) ->
                                val persen = if (totalKeluar > 0) (amount.toFloat() / totalKeluar) else 0f
                                val persenTeks = (persen * 100).toInt()
                                Column {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                Modifier.size(10.dp).clip(CircleShape).background(warnaKategori(cat))
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(cat, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = CurrentTextPrimary)
                                        }
                                        Text("${rp(amount)} ($persenTeks%)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = CurrentTextPrimary)
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Progres(persen, warnaKategori(cat))
                                }
                            }
                        }
                    }
                }

                // Comparison Bar Chart (Masuk vs Keluar)
                Kartu {
                    Text("Perbandingan Masuk vs Keluar", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = CurrentTextPrimary)
                    Spacer(Modifier.height(12.dp))

                    val maxVal = maxOf(totalMasuk, totalKeluar).coerceAtLeast(1L).toFloat()
                    val ratioMasuk = totalMasuk.toFloat() / maxVal
                    val ratioKeluar = totalKeluar.toFloat() / maxVal

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Pemasukan", fontSize = 12.sp, color = CurrentHijau, fontWeight = FontWeight.Bold)
                                Text(rp(totalMasuk), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            Spacer(Modifier.height(4.dp))
                            Progres(ratioMasuk, CurrentHijau)
                        }

                        Column {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Pengeluaran", fontSize = 12.sp, color = CurrentAmber, fontWeight = FontWeight.Bold)
                                Text(rp(totalKeluar), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = CurrentTextPrimary)
                            }
                            Spacer(Modifier.height(4.dp))
                            Progres(ratioKeluar, CurrentAmber)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onTutup) {
                Text("Tutup", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun DialogRekapCatatan(
    trxList: List<Transaksi>,
    onTutup: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var filterTipe by remember { mutableStateOf("Semua") }

    val hasilFilter = remember(trxList, query, filterTipe) {
        trxList.filter { t ->
            val matchTipe = when (filterTipe) {
                "Pemasukan" -> t.tipe == Tipe.MASUK
                "Pengeluaran" -> t.tipe == Tipe.KELUAR
                else -> true
            }
            val q = query.trim().lowercase()
            val matchQuery = q.isEmpty() ||
                    t.catatan.lowercase().contains(q) ||
                    t.kategori.lowercase().contains(q) ||
                    t.akun.lowercase().contains(q) ||
                    t.jumlah.toString().contains(q)
            matchTipe && matchQuery
        }
    }

    val totalMasuk = remember(hasilFilter) { hasilFilter.filter { it.tipe == Tipe.MASUK }.sumOf { it.jumlah } }
    val totalKeluar = remember(hasilFilter) { hasilFilter.filter { it.tipe == Tipe.KELUAR }.sumOf { it.jumlah } }

    AlertDialog(
        onDismissRequest = onTutup,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 16.dp),
        properties = DialogProperties(usePlatformDefaultWidth = false),
        title = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Rekap Catatan Transaksi", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                    Text("Total ${trxList.size} catatan tersimpan", fontSize = 12.sp, color = CurrentAbu)
                }
                IconButton(onClick = onTutup) {
                    Icon(Icons.Outlined.Close, "Tutup")
                }
            }
        },
        text = {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Cari catatan, kategori, akun...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, null, tint = CurrentAbu) },
                    trailingIcon = if (query.isNotEmpty()) {
                        { IconButton(onClick = { query = "" }) { Icon(Icons.Outlined.Close, "Hapus") } }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                BarisChip {
                    listOf("Semua", "Pengeluaran", "Pemasukan").forEach { t ->
                        PilihChip(t, filterTipe == t) { filterTipe = t }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CurrentHijauMuda,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Masuk: ${rp(totalMasuk)}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CurrentHijau)
                        Text("Keluar: ${rp(totalKeluar)}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CurrentAmber)
                    }
                }

                Spacer(Modifier.height(4.dp))

                if (hasilFilter.isEmpty()) {
                    Box(
                        Modifier.fillMaxWidth().height(160.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            if (query.isNotEmpty()) "Tidak ada catatan yang cocok." else "Belum ada riwayat catatan.",
                            color = CurrentAbu, fontSize = 13.sp
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 340.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(hasilFilter, key = { it.id }) { t ->
                            BarisTransaksi(t)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onTutup) {
                Text("Tutup", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun MiniStatRekap(label: String, nilai: String, modifier: Modifier) {
    val isDark = LocalKasKuTheme.current.isDarkLatar
    Column(modifier.clip(RoundedCornerShape(14.dp)).background(if (isDark) Color(0xFF27272A) else CurrentLatar).padding(12.dp, 10.dp)) {
        Text(label, color = CurrentTextSecondary, fontSize = 12.sp)
        Text(nilai, color = CurrentTextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
}

@Composable
private fun DialogEditProfil(
    namaAwal: String,
    bioAwal: String,
    warnaAwal: String,
    avatarPathAwal: String?,
    onSimpan: (String, String, String, String?) -> Unit,
    onBatal: () -> Unit
) {
    val ctx = LocalContext.current
    var n by remember { mutableStateOf(namaAwal) }
    var b by remember { mutableStateOf(bioAwal) }
    var w by remember { mutableStateOf(warnaAwal) }
    var currentAvatarPath by remember { mutableStateOf(avatarPathAwal) }
    val opsiWarna = listOf("Lime", "Hijau", "Biru", "Amber", "Ink")

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            val path = simpanFotoProfil(ctx, it)
            if (path != null) {
                currentAvatarPath = path
            }
        }
    }

    val previewBitmap = remember(currentAvatarPath) {
        currentAvatarPath?.let { path ->
            val file = File(path)
            if (file.exists()) {
                BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
            } else null
        }
    }

    AlertDialog(
        onDismissRequest = onBatal,
        title = { Text("Edit Profil", fontWeight = FontWeight.Bold, color = CurrentTextPrimary) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
            ) {
                // Photo Preview & Picker
                Box(
                    Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(getAvatarBgColor(w))
                        .clickable { photoPickerLauncher.launch("image/*") },
                    contentAlignment = Alignment.Center
                ) {
                    if (previewBitmap != null) {
                        Image(
                            bitmap = previewBitmap,
                            contentDescription = "Preview Foto",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().clip(CircleShape)
                        )
                    } else {
                        Text(
                            n.ifBlank { "K" }.take(1).uppercase(),
                            fontSize = 32.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = getAvatarFgColor(w)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { photoPickerLauncher.launch("image/*") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.PhotoCamera, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pilih Foto", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    if (currentAvatarPath != null) {
                        OutlinedButton(
                            onClick = {
                                hapusFotoProfil(ctx)
                                currentAvatarPath = null
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red)
                        ) {
                            Icon(Icons.Outlined.Delete, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Hapus", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                OutlinedTextField(
                    value = n,
                    onValueChange = { n = it },
                    label = { Text("Nama Lengkap") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = b,
                    onValueChange = { b = it },
                    label = { Text("Status / Bio Anak Kos") },
                    placeholder = { Text("contoh: Pejuang Skripsi 🎓") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Warna Tema Avatar (Inisial):", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CurrentTextSecondary, modifier = Modifier.align(Alignment.Start))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.align(Alignment.Start)) {
                    opsiWarna.forEach { o ->
                        val bg = getAvatarBgColor(o)
                        val selected = w == o
                        Box(
                            Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(bg)
                                .then(if (selected) Modifier.border(3.dp, CurrentInk, CircleShape) else Modifier)
                                .clickable { w = o },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Box(Modifier.size(10.dp).clip(CircleShape).background(if (o == "Lime") CurrentInk else Color.White))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSimpan(n.trim(), b.trim(), w, currentAvatarPath) }) {
                Text("Simpan", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onBatal) { Text("Batal") }
        }
    )
}

@Composable
private fun DialogEditTarget(
    namaTargetAwal: String,
    nominalAwal: Long,
    onSimpan: (String, Long) -> Unit,
    onBatal: () -> Unit
) {
    var n by remember { mutableStateOf(namaTargetAwal) }
    var nom by remember { mutableStateOf(nominalAwal.toString()) }

    AlertDialog(
        onDismissRequest = onBatal,
        title = { Text("Edit Target Tabungan", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = n,
                    onValueChange = { n = it },
                    label = { Text("Nama Target") },
                    placeholder = { Text("contoh: Laptop Baru / Mudik") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nom,
                    onValueChange = { nom = it.filter(Char::isDigit) },
                    label = { Text("Nominal Target (Rp)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val nilNom = nom.toLongOrNull() ?: nominalAwal
                onSimpan(n.trim().ifBlank { "Target Tabungan" }, nilNom)
            }) {
                Text("Simpan", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onBatal) { Text("Batal") }
        }
    )
}

@Composable
private fun Stat(v: String, l: String, modifier: Modifier) {
    Kartu(modifier) {
        Text(v, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Text(l, fontSize = 11.sp, color = CurrentAbu, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun BarisMenu(ikon: ImageVector, judul: String, nilai: String, onClick: () -> Unit) {
    val isDark = LocalKasKuTheme.current.isDarkLatar
    Row(
        Modifier.fillMaxWidth().heightIn(min = 44.dp).clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ChipIkon(
            ikon,
            if (isDark) Color(0xFF27272A) else CurrentHijauMuda,
            if (isDark) CurrentLime else CurrentHijau
        )
        Spacer(Modifier.width(12.dp))
        Text(judul, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = CurrentTextPrimary, modifier = Modifier.weight(1f))
        if (nilai.isNotEmpty()) Text(nilai, fontSize = 13.sp, color = CurrentTextSecondary)
        Spacer(Modifier.width(4.dp))
        Icon(Icons.Outlined.ChevronRight, null, tint = CurrentTextSecondary)
    }
}

@Composable
private fun DialogEditJadwalKiriman(
    tipeAwal: String,
    nilaiAwal: Int,
    onSimpan: (String, Int) -> Unit,
    onBatal: () -> Unit
) {
    var tipe by remember { mutableStateOf(tipeAwal) }
    var nilaiStr by remember { mutableStateOf(nilaiAwal.toString()) }

    AlertDialog(
        onDismissRequest = onBatal,
        title = { Text("Atur Jadwal Kiriman") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Pilih Frekuensi:", fontSize = 13.sp, color = CurrentAbu, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PilihChip("Bulanan", tipe == "bulanan") { tipe = "bulanan"; if ((nilaiStr.toIntOrNull() ?: 1) > 28) nilaiStr = "1" }
                    PilihChip("Mingguan", tipe == "mingguan") { tipe = "mingguan"; if ((nilaiStr.toIntOrNull() ?: 1) > 7) nilaiStr = "1" }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    if (tipe == "bulanan") "Pilih Tanggal (1 - 28):" else "Pilih Hari (1: Senin, 2: Selasa, ..., 7: Minggu):",
                    fontSize = 13.sp, color = CurrentAbu, fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = nilaiStr,
                    onValueChange = { nilaiStr = it.filter(Char::isDigit) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val num = (nilaiStr.toIntOrNull() ?: 1).let {
                    if (tipe == "bulanan") it.coerceIn(1, 28) else it.coerceIn(1, 7)
                }
                onSimpan(tipe, num)
            }) {
                Text("Simpan", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onBatal) { Text("Batal") }
        }
    )
}

@Composable
private fun DialogEditTema(
    temaAktif: String,
    onPilihTema: (String) -> Unit,
    onTutup: () -> Unit
) {
    val isDark = LocalKasKuTheme.current.isDarkLatar
    val unselectedCardBg = if (isDark) Color(0xFF27272A) else CurrentLatar
    val unselectedTextColor = if (isDark) Color.White else CurrentInk

    AlertDialog(
        onDismissRequest = onTutup,
        title = { Text("Pilih Tema Aplikasi", fontWeight = FontWeight.Bold, color = CurrentTextPrimary) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Text("Pilih warna tema KasKu sesuai selera kamu:", fontSize = 12.sp, color = CurrentTextSecondary)
                Spacer(Modifier.height(4.dp))
                DaftarTema.semua.forEach { tema ->
                    val isSelected = tema.id == temaAktif
                    Surface(
                        onClick = { onPilihTema(tema.id) },
                        shape = RoundedCornerShape(18.dp),
                        color = if (isSelected) tema.ink else unselectedCardBg,
                        shadowElevation = if (isSelected) 4.dp else 0.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
                                    Box(
                                        Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(tema.ink)
                                            .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                                    )
                                    Box(
                                        Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(tema.lime)
                                            .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                                    )
                                    Box(
                                        Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(tema.hijau)
                                            .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    tema.nama,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = if (isSelected) tema.lime else unselectedTextColor,
                                    maxLines = 1
                                )
                            }
                            if (isSelected) {
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "Aktif",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = tema.lime,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onTutup) {
                Text("Selesai", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun DialogDeveloper(onTutup: () -> Unit) {
    val isDark = LocalKasKuTheme.current.isDarkLatar
    AlertDialog(
        onDismissRequest = onTutup,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Code, contentDescription = null, tint = CurrentLime, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(8.dp))
                Text("Developer Aplikasi", fontWeight = FontWeight.ExtraBold, color = CurrentTextPrimary)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "KasKu dikembangkan dengan penuh dedikasi untuk membantu pengelolaan keuangan harian kamu.",
                    fontSize = 13.sp,
                    color = CurrentTextSecondary
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isDark) Color(0xFF27272A) else CurrentHijauMuda,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("👨‍💻 Developer: ArkaDev", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = CurrentTextPrimary)
                        Text("📱 Aplikasi: KasKu (Catatan Keuangan)", fontSize = 12.sp, color = CurrentTextSecondary)
                        Text("⚡ Versi: 1.0.0", fontSize = 12.sp, color = CurrentTextSecondary)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onTutup) {
                Text("Tutup", fontWeight = FontWeight.Bold, color = CurrentLime)
            }
        }
    )
}
