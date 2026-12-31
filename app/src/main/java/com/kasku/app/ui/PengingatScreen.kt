package com.kasku.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kasku.app.KasViewModel
import com.kasku.app.notif.Notif
import com.kasku.app.notif.Pengingat
import java.util.Calendar
import kotlinx.coroutines.delay

private data class ItemPengingat(
    val key: String, val judul: String, val defaultSub: String,
    val ikon: ImageVector, val bg: Color, val fg: Color
)

private fun hitungSisaWaktu(nowCal: Calendar, vm: KasViewModel, key: String): Pair<Long, String>? {
    if (!vm.prefs.reminder(key, key == "harian" || key == "batas") || key == "batas") return null

    val now = nowCal.timeInMillis
    val defaultHour = if (key == "harian") 20 else 9
    val jam = vm.prefs.reminderHour(key, defaultHour)
    val menit = vm.prefs.reminderMinute(key, 0)

    val target = (nowCal.clone() as Calendar).apply {
        set(Calendar.HOUR_OF_DAY, jam)
        set(Calendar.MINUTE, menit)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

    if (key == "harian") {
        if (target.timeInMillis <= now) {
            target.add(Calendar.DAY_OF_YEAR, 1)
        }
        val days = vm.prefs.reminderDays(key, setOf(1, 2, 3, 4, 5, 6, 7))
        var count = 0
        while (days.isNotEmpty() && target.get(Calendar.DAY_OF_WEEK) !in days && count < 8) {
            target.add(Calendar.DAY_OF_YEAR, 1)
            count++
        }
    } else if (key == "kos" || key == "patungan") {
        val dom = vm.prefs.reminderDayOfMonth(key, if (key == "kos") 5 else 10)
        target.set(Calendar.DAY_OF_MONTH, dom.coerceIn(1, 28))
        if (target.timeInMillis <= now) {
            target.add(Calendar.MONTH, 1)
        }
    } else if (key == "mingguan") {
        if (target.timeInMillis <= now) {
            target.add(Calendar.DAY_OF_YEAR, 1)
        }
        while (target.get(Calendar.DAY_OF_WEEK) != Calendar.SUNDAY) {
            target.add(Calendar.DAY_OF_YEAR, 1)
        }
    }

    val diff = target.timeInMillis - now
    if (diff <= 0) return Pair(0L, "Sebentar lagi...")

    val totalSec = diff / 1000
    val d = totalSec / (24 * 3600)
    val h = (totalSec % (24 * 3600)) / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60

    val text = when {
        d > 0 -> "${d} hari ${h} jam ${m} mnt ${s} dtk"
        h > 0 -> "${h} jam ${m} mnt ${s} dtk"
        m > 0 -> "${m} mnt ${s} dtk"
        else -> "${s} detik"
    }
    return Pair(diff, text)
}

@Composable
fun PengingatScreen(vm: KasViewModel) {
    val ctx = LocalContext.current
    val hBg = CurrentHijauMuda
    val hFg = CurrentHijau
    val items = remember(hBg, hFg) {
        listOf(
            ItemPengingat("harian", "Catat pengeluaran", "Setiap hari", Icons.Outlined.Notifications, hBg, hFg),
            ItemPengingat("kos", "Bayar kos", "Tiap tanggal 5", Icons.Outlined.Home, BiruMuda, Biru),
            ItemPengingat("patungan", "Patungan wifi & listrik", "Tiap tanggal 10", Icons.Outlined.AccountBalanceWallet, Color(0xFFE9ECE7), Color(0xFF3F4A44)),
            ItemPengingat("batas", "Batas jajan", "Otomatis saat 80% tercapai", Icons.Outlined.Coffee, AmberMuda, Amber),
            ItemPengingat("mingguan", "Ringkasan mingguan", "Mingguan", Icons.Outlined.CalendarMonth, hBg, hFg)
        )
    }
    val aktif = remember {
        mutableStateMapOf<String, Boolean>().apply { items.forEach { put(it.key, vm.prefs.reminder(it.key, it.key == "harian" || it.key == "batas")) } }
    }

    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            nowMillis = System.currentTimeMillis()
        }
    }
    val nowCal = remember(nowMillis) {
        Calendar.getInstance().apply { timeInMillis = nowMillis }
    }

    val listSisa = items.mapNotNull { item ->
        val isAktif = aktif[item.key] == true
        if (isAktif) {
            val sisa = hitungSisaWaktu(nowCal, vm, item.key)
            if (sisa != null) item to sisa else null
        } else null
    }.sortedBy { it.second.first }

    val terdekat = listSisa.firstOrNull()

    var itemDipilih by remember { mutableStateOf<ItemPengingat?>(null) }

    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
    ) {
        Judul("Pengingat", "Biar nggak lupa dan nggak boros")
        Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), color = CurrentInk) {
            Column(Modifier.padding(20.dp)) {
                Text("Hitung Mundur Notifikasi", color = Color(0xFFB9C6BF), fontSize = 13.sp)
                Spacer(Modifier.height(6.dp))
                if (terdekat != null) {
                    val (item, sisa) = terdekat
                    Text("Pengingat: ${item.judul}", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("⏱️ Bunyi dalam ", color = Color(0xFFB9C6BF), fontSize = 13.sp)
                        Text(sisa.second, color = CurrentLime, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    }
                } else {
                    Text("Pengingat nonaktif", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Aktifkan saklar pengingat di bawah", color = CurrentLime, fontSize = 13.sp)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Kartu {
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                items.forEach { it ->
                    val h = vm.prefs.reminderHour(it.key, when(it.key) { "harian" -> 20; else -> 9 })
                    val m = vm.prefs.reminderMinute(it.key, 0)
                    val timeStr = String.format("%02d:%02d", h, m)
                    val subText = when (it.key) {
                        "batas" -> it.defaultSub
                        "kos", "patungan" -> {
                            val defaultDom = if (it.key == "kos") 5 else 10
                            val dom = vm.prefs.reminderDayOfMonth(it.key, defaultDom)
                            "Tiap tanggal $dom · Pukul $timeStr"
                        }
                        else -> {
                            val days = vm.prefs.reminderDays(it.key, setOf(1,2,3,4,5,6,7))
                            val hariStr = if (days.size == 7) "Setiap hari" else "${days.size} hari/minggu"
                            "$hariStr · Pukul $timeStr"
                        }
                    }

                    val sisaItem = listSisa.find { s -> s.first.key == it.key }?.second

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable {
                            if (it.key != "batas") itemDipilih = it
                        }
                    ) {
                        ChipIkon(it.ikon, it.bg, it.fg)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(it.judul, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(subText, fontSize = 12.sp, color = CurrentAbu)
                            if (sisaItem != null && aktif[it.key] == true) {
                                Text("⏱️ Bunyi dlm ${sisaItem.second}", fontSize = 11.sp, color = CurrentHijau, fontWeight = FontWeight.Bold)
                            }
                        }
                        Switch(
                            checked = aktif[it.key] == true,
                            onCheckedChange = { v ->
                                aktif[it.key] = v
                                vm.prefs.setReminder(it.key, v)
                                if (it.key != "batas") {
                                    if (v) Pengingat.aktifkan(ctx, it.key) else Pengingat.matikan(ctx, it.key)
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
            }
        }
        Spacer(Modifier.height(14.dp))
        OutlinedButton(
            onClick = { Notif.kirim(ctx, 99, "Pop-up Pengingat KasKu", "Notifikasi pop-up atas berhasil muncul dengan lancar!") },
            modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(18.dp)
        ) { Text("Kirim notifikasi pop-up", fontWeight = FontWeight.ExtraBold) }
        Spacer(Modifier.height(110.dp))
    }

    itemDipilih?.let { item ->
        DialogAturPengingat(
            item = item,
            vm = vm,
            onSimpan = { jam, menit, days, dom ->
                vm.prefs.setReminderHour(item.key, jam)
                vm.prefs.setReminderMinute(item.key, menit)
                vm.prefs.setReminderDays(item.key, days)
                vm.prefs.setReminderDayOfMonth(item.key, dom)
                if (aktif[item.key] == true) {
                    Pengingat.aktifkan(ctx, item.key)
                }
                itemDipilih = null
            },
            onBatal = { itemDipilih = null }
        )
    }
}

@Composable
private fun DialogAturPengingat(
    item: ItemPengingat,
    vm: KasViewModel,
    onSimpan: (Int, Int, Set<Int>, Int) -> Unit,
    onBatal: () -> Unit
) {
    val prefs = vm.prefs
    val defaultHour = when(item.key) { "harian" -> 20; else -> 9 }
    val defaultDom = when(item.key) { "kos" -> 5; "patungan" -> 10; else -> 1 }

    var jam by remember { mutableStateOf(prefs.reminderHour(item.key, defaultHour).toString()) }
    var menit by remember { mutableStateOf(prefs.reminderMinute(item.key, 0).toString().padStart(2, '0')) }
    var tglBulan by remember { mutableStateOf(prefs.reminderDayOfMonth(item.key, defaultDom).toString()) }

    val isBulanan = item.key == "kos" || item.key == "patungan"

    val hariList = listOf(
        2 to "Senin", 3 to "Selasa", 4 to "Rabu", 5 to "Kamis", 6 to "Jumat", 7 to "Sabtu", 1 to "Minggu"
    )
    var selectedDays by remember {
        mutableStateOf(prefs.reminderDays(item.key, setOf(1,2,3,4,5,6,7)))
    }

    AlertDialog(
        onDismissRequest = onBatal,
        title = { Text(if (isBulanan) "Atur Tanggal & Waktu" else "Atur Waktu & Hari", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Pengingat: ${item.judul}", fontSize = 14.sp, color = CurrentAbu)

                if (isBulanan) {
                    OutlinedTextField(
                        value = tglBulan,
                        onValueChange = { tglBulan = it.filter(Char::isDigit) },
                        label = { Text("Tanggal Jatuh Tempo Tiap Bulan (1-31)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = jam,
                        onValueChange = { jam = it.filter(Char::isDigit) },
                        label = { Text("Jam (0-23)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    Text(":", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = menit,
                        onValueChange = { menit = it.filter(Char::isDigit) },
                        label = { Text("Menit (0-59)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                if (!isBulanan) {
                    Text("Pilih Hari Aktif:", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        hariList.chunked(2).forEach { rowDays ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                rowDays.forEach { (day, dayName) ->
                                    val checked = day in selectedDays
                                    FilterChip(
                                        selected = checked,
                                        onClick = {
                                            val newSet = selectedDays.toMutableSet()
                                            if (checked) newSet.remove(day) else newSet.add(day)
                                            selectedDays = newSet.toSet()
                                        },
                                        label = { Text(dayName) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (rowDays.size == 1) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val h = jam.toIntOrNull()?.coerceIn(0, 23) ?: defaultHour
                val m = menit.toIntOrNull()?.coerceIn(0, 59) ?: 0
                val dom = tglBulan.toIntOrNull()?.coerceIn(1, 31) ?: defaultDom
                onSimpan(h, m, selectedDays, dom)
            }) {
                Text("Simpan", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onBatal) { Text("Batal") }
        }
    )
}
