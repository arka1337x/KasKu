package com.kasku.app.notif

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.*
import com.kasku.app.MainActivity
import com.kasku.app.data.Prefs
import java.util.Calendar
import java.util.concurrent.TimeUnit

object Notif {
    private const val CH = "kasku_pengingat"

    fun buatChannel(c: Context) {
        if (Build.VERSION.SDK_INT >= 26) {
            val m = c.getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(CH, "Pengingat KasKu", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Pengingat keuangan KasKu"
                enableLights(true)
                enableVibration(true)
            }
            m.createNotificationChannel(channel)
        }
    }

    @SuppressLint("MissingPermission")
    fun kirim(c: Context, id: Int, judul: String, isi: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return
        val pi = PendingIntent.getActivity(
            c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(c, CH)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(judul)
            .setContentText(isi)
            .setStyle(NotificationCompat.BigTextStyle().bigText(isi))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(c).notify(id, n)
    }
}

class ReminderWorker(c: Context, p: WorkerParameters) : Worker(c, p) {
    override fun doWork(): Result {
        val jenis = inputData.getString("jenis") ?: return Result.success()
        val ctx = applicationContext
        val prefs = Prefs(ctx)
        if (!prefs.reminder(jenis, jenis == "batas")) return Result.success()

        val cal = Calendar.getInstance()
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        val days = prefs.reminderDays(jenis, setOf(1, 2, 3, 4, 5, 6, 7))
        if (days.isNotEmpty() && dayOfWeek !in days) {
            return Result.success()
        }

        val tgl = cal.get(Calendar.DAY_OF_MONTH)
        when (jenis) {
            "harian" -> Notif.kirim(ctx, 1, "Sudah catat pengeluaran hari ini?", "Luangkan semenit biar keuanganmu tetap rapi.")
            "kos" -> if (tgl == 2 || tgl == 4)
                Notif.kirim(ctx, 2, "Bayar kos tanggal 5", "Sisihkan uang kos dari sekarang ya.")
            "patungan" -> if (tgl == 10)
                Notif.kirim(ctx, 3, "Patungan wifi & listrik", "Hari ini jadwal patungan, jangan lupa transfer.")
            "mingguan" -> if (dayOfWeek == Calendar.SUNDAY)
                Notif.kirim(ctx, 4, "Ringkasan mingguan", "Cek pengeluaranmu minggu ini di KasKu.")
        }
        return Result.success()
    }
}

object Pengingat {
    fun inisialisasiSemua(c: Context) {
        val prefs = Prefs(c)
        listOf("harian", "kos", "patungan", "mingguan").forEach { jenis ->
            val def = (jenis == "harian")
            if (prefs.reminder(jenis, def)) {
                aktifkan(c, jenis)
            }
        }
    }

    fun aktifkan(c: Context, jenis: String) {
        val prefs = Prefs(c)
        val defaultHour = when (jenis) { "harian" -> 20; else -> 9 }
        val jam = prefs.reminderHour(jenis, defaultHour)
        val menit = prefs.reminderMinute(jenis, 0)

        val now = Calendar.getInstance()
        val t = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, jam)
            set(Calendar.MINUTE, menit)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (before(now)) add(Calendar.DAY_OF_YEAR, 1)
        }
        val req = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(t.timeInMillis - now.timeInMillis, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf("jenis" to jenis))
            .build()
        WorkManager.getInstance(c)
            .enqueueUniquePeriodicWork("pengingat_$jenis", ExistingPeriodicWorkPolicy.UPDATE, req)
    }

    fun matikan(c: Context, jenis: String) {
        WorkManager.getInstance(c).cancelUniqueWork("pengingat_$jenis")
    }
}
