package com.kasku.app

import android.content.Context
import android.net.Uri
import com.kasku.app.data.Transaksi
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Calendar
import java.util.Locale

fun simpanFotoProfil(context: Context, uri: Uri): String? {
    return try {
        val inputStream = context.contentResolver.openInputStream(uri) ?: return null
        val file = File(context.filesDir, "profile_avatar.jpg")
        FileOutputStream(file).use { output ->
            inputStream.copyTo(output)
        }
        file.absolutePath
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

fun hapusFotoProfil(context: Context) {
    try {
        val file = File(context.filesDir, "profile_avatar.jpg")
        if (file.exists()) file.delete()
    } catch (e: Exception) {
        e.printStackTrace()
    }
}

object Tipe {
    const val MASUK = "MASUK"
    const val KELUAR = "KELUAR"
}

object Kategori {
    val semua = listOf("Makan", "Jajan & kopi", "Transport", "Kuota & Pulsa", "Lainnya")
    val batasAwal = mapOf(
        "Makan" to 600_000L,
        "Jajan & kopi" to 300_000L,
        "Transport" to 250_000L,
        "Kuota & Pulsa" to 150_000L,
        "Lainnya" to 350_000L
    )
    val sumber = listOf("Kiriman", "Gaji", "Beasiswa", "Lainnya")
}

private val idr = Locale("id", "ID")

fun rp(n: Long): String {
    val f = NumberFormat.getNumberInstance(idr).format(Math.abs(n))
    return if (n < 0) "- Rp $f" else "Rp $f"
}

fun rpSingkat(n: Long): String = when {
    n >= 1_000_000 -> String.format(Locale.US, "%.1fjt", n / 1_000_000.0).replace(".0jt", "jt")
    n >= 1_000 -> "${n / 1_000}rb"
    else -> "$n"
}

fun awalBulan(): Long {
    val c = Calendar.getInstance()
    c.set(Calendar.DAY_OF_MONTH, 1)
    c.set(Calendar.HOUR_OF_DAY, 0)
    c.set(Calendar.MINUTE, 0)
    c.set(Calendar.SECOND, 0)
    c.set(Calendar.MILLISECOND, 0)
    return c.timeInMillis
}

fun awalHari(): Long {
    val c = Calendar.getInstance()
    c.set(Calendar.HOUR_OF_DAY, 0)
    c.set(Calendar.MINUTE, 0)
    c.set(Calendar.SECOND, 0)
    c.set(Calendar.MILLISECOND, 0)
    return c.timeInMillis
}

fun awalMinggu(): Long {
    val c = Calendar.getInstance()
    c.firstDayOfWeek = Calendar.MONDAY
    c.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
    c.set(Calendar.HOUR_OF_DAY, 0)
    c.set(Calendar.MINUTE, 0)
    c.set(Calendar.SECOND, 0)
    c.set(Calendar.MILLISECOND, 0)
    return c.timeInMillis
}

fun hariSampaiKiriman(prefs: com.kasku.app.data.Prefs): Int {
    val now = LocalDate.now()
    return if (prefs.tipeKiriman == "mingguan") {
        val dayOfWeek = now.dayOfWeek.value // 1 (Mon) to 7 (Sun)
        val targetDay = prefs.tanggalKiriman.coerceIn(1, 7)
        var diff = targetDay - dayOfWeek
        if (diff <= 0) diff += 7
        diff
    } else {
        val tgl = prefs.tanggalKiriman.coerceIn(1, 28)
        var target = now.withDayOfMonth(minOf(tgl, now.lengthOfMonth()))
        if (!target.isAfter(now)) {
            val next = now.plusMonths(1)
            target = next.withDayOfMonth(minOf(tgl, next.lengthOfMonth()))
        }
        ChronoUnit.DAYS.between(now, target).toInt()
    }
}

fun hariSampaiKiriman(tgl: Int): Int {
    val now = LocalDate.now()
    var target = now.withDayOfMonth(minOf(tgl, now.lengthOfMonth()))
    if (!target.isAfter(now)) {
        val next = now.plusMonths(1)
        target = next.withDayOfMonth(minOf(tgl, next.lengthOfMonth()))
    }
    return ChronoUnit.DAYS.between(now, target).toInt()
}

private fun tgl(ms: Long): LocalDate = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate()

fun labelTanggal(ms: Long): String {
    val d = tgl(ms)
    val today = LocalDate.now()
    return when (d) {
        today -> "Hari ini"
        today.minusDays(1) -> "Kemarin"
        else -> d.format(DateTimeFormatter.ofPattern("d MMM", idr))
    }
}

fun tanggalHariIni(): String = LocalDate.now().format(DateTimeFormatter.ofPattern("d MMM yyyy", idr))

data class Ringkasan(val masuk: Long, val keluar: Long, val perKategori: Map<String, Long>) {
    val sisa: Long get() = masuk - keluar
}

fun hitungBulan(t: List<Transaksi>): Ringkasan {
    val awal = awalBulan()
    val b = t.filter { it.tanggal >= awal }
    val normal = b.filter { it.kategori != "Penyesuaian" && it.kategori != "Transfer" }
    val keluar = normal.filter { it.tipe == Tipe.KELUAR }
    return Ringkasan(
        masuk = normal.filter { it.tipe == Tipe.MASUK }.sumOf { it.jumlah },
        keluar = keluar.sumOf { it.jumlah },
        perKategori = keluar.groupBy { it.kategori }.mapValues { e -> e.value.sumOf { it.jumlah } }
    )
}

fun hitungHari(t: List<Transaksi>): Ringkasan {
    val awal = awalHari()
    val b = t.filter { it.tanggal >= awal }
    val normal = b.filter { it.kategori != "Penyesuaian" && it.kategori != "Transfer" }
    val keluar = normal.filter { it.tipe == Tipe.KELUAR }
    return Ringkasan(
        masuk = normal.filter { it.tipe == Tipe.MASUK }.sumOf { it.jumlah },
        keluar = keluar.sumOf { it.jumlah },
        perKategori = keluar.groupBy { it.kategori }.mapValues { e -> e.value.sumOf { it.jumlah } }
    )
}

fun hitungMinggu(t: List<Transaksi>): Ringkasan {
    val awal = awalMinggu()
    val b = t.filter { it.tanggal >= awal }
    val normal = b.filter { it.kategori != "Penyesuaian" && it.kategori != "Transfer" }
    val keluar = normal.filter { it.tipe == Tipe.KELUAR }
    return Ringkasan(
        masuk = normal.filter { it.tipe == Tipe.MASUK }.sumOf { it.jumlah },
        keluar = keluar.sumOf { it.jumlah },
        perKategori = keluar.groupBy { it.kategori }.mapValues { e -> e.value.sumOf { it.jumlah } }
    )
}

/** Jumlah hari berturut-turut (sampai hari ini/kemarin) yang ada catatannya. */
fun hitungStreak(t: List<Transaksi>): Int {
    val hari = t.map { tgl(it.tanggal).toEpochDay() }.toSet()
    var d = LocalDate.now().toEpochDay()
    if (d !in hari) d -= 1
    var n = 0
    while (d in hari) { n++; d-- }
    return n
}

data class SaldoAkun(val tunai: Long, val bank: Long, val ewallet: Long) {
    val total: Long get() = tunai + bank + ewallet
}

fun hitungSaldoAkun(t: List<Transaksi>): SaldoAkun {
    var tunai = 0L
    var bank = 0L
    var ewallet = 0L
    t.forEach { trx ->
        val amt = if (trx.tipe == Tipe.MASUK) trx.jumlah else -trx.jumlah
        when (trx.akun.lowercase().replace("-", "").replace(" ", "")) {
            "tunai" -> tunai += amt
            "ewallet", "e wallet" -> ewallet += amt
            else -> bank += amt
        }
    }
    return SaldoAkun(tunai, bank, ewallet)
}

