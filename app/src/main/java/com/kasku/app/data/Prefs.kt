package com.kasku.app.data

import android.content.Context

class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("kasku", Context.MODE_PRIVATE)

    var sudahLogin: Boolean
        get() = sp.getBoolean("login", false)
        set(v) { sp.edit().putBoolean("login", v).apply() }

    var email: String
        get() = sp.getString("email", "") ?: ""
        set(v) { sp.edit().putString("email", v).apply() }

    fun getPassword(email: String): String? = sp.getString("pwd_${email.lowercase().trim()}", null)
    fun setPassword(email: String, pwd: String) {
        sp.edit().putString("pwd_${email.lowercase().trim()}", pwd).apply()
    }

    var namaLengkap: String
        get() = sp.getString("nama_lengkap", "") ?: ""
        set(v) { sp.edit().putString("nama_lengkap", v).apply() }

    var bio: String
        get() = sp.getString("bio", "Anak kos hemat 💸") ?: "Anak kos hemat 💸"
        set(v) { sp.edit().putString("bio", v).apply() }

    var avatarWarna: String
        get() = sp.getString("avatar_warna", "Lime") ?: "Lime"
        set(v) { sp.edit().putString("avatar_warna", v).apply() }

    var avatarPath: String?
        get() = sp.getString("avatar_path", null)
        set(v) { sp.edit().putString("avatar_path", v).apply() }

    var temaAplikasi: String
        get() = sp.getString("tema_aplikasi", "Mint") ?: "Mint"
        set(v) { sp.edit().putString("tema_aplikasi", v).apply() }

    var tanggalKiriman: Int
        get() = sp.getInt("tgl_kiriman", 1)
        set(v) { sp.edit().putInt("tgl_kiriman", v).apply() }

    var tipeKiriman: String
        get() = sp.getString("tipe_kiriman", "bulanan") ?: "bulanan"
        set(v) { sp.edit().putString("tipe_kiriman", v).apply() }

    var modeHemat: Boolean
        get() = sp.getBoolean("mode_hemat", false)
        set(v) { sp.edit().putBoolean("mode_hemat", v).apply() }

    var targetNama: String
        get() = sp.getString("target_nama", "Laptop baru") ?: "Laptop baru"
        set(v) { sp.edit().putString("target_nama", v).apply() }

    var targetNominal: Long
        get() = sp.getLong("target_nominal", 3_000_000L)
        set(v) { sp.edit().putLong("target_nominal", v).apply() }

    fun reminder(key: String, def: Boolean = (key == "harian" || key == "batas")): Boolean = sp.getBoolean("r_$key", def)
    fun setReminder(key: String, v: Boolean) { sp.edit().putBoolean("r_$key", v).apply() }

    fun reminderHour(key: String, defaultHour: Int): Int = sp.getInt("r_hour_$key", defaultHour)
    fun setReminderHour(key: String, hour: Int) { sp.edit().putInt("r_hour_$key", hour).apply() }

    fun reminderMinute(key: String, defaultMinute: Int): Int = sp.getInt("r_min_$key", defaultMinute)
    fun setReminderMinute(key: String, min: Int) { sp.edit().putInt("r_min_$key", min).apply() }

    fun reminderDays(key: String, defaultDays: Set<Int> = setOf(1,2,3,4,5,6,7)): Set<Int> {
        val s = sp.getString("r_days_$key", null) ?: return defaultDays
        if (s.isBlank()) return emptySet()
        return s.split(",").mapNotNull { it.toIntOrNull() }.toSet()
    }
    fun setReminderDays(key: String, days: Set<Int>) {
        sp.edit().putString("r_days_$key", days.joinToString(",")).apply()
    }

    fun reminderDayOfMonth(key: String, defaultDay: Int): Int = sp.getInt("r_dom_$key", defaultDay)
    fun setReminderDayOfMonth(key: String, day: Int) { sp.edit().putInt("r_dom_$key", day).apply() }

    fun isPanduanSelesai(userEmail: String = email): Boolean {
        val key = userEmail.lowercase().trim()
        return sp.getBoolean("panduan_${if (key.isBlank()) "default" else key}", false)
    }

    fun setPanduanSelesai(userEmail: String = email, selesai: Boolean) {
        val key = userEmail.lowercase().trim()
        sp.edit().putBoolean("panduan_${if (key.isBlank()) "default" else key}", selesai).apply()
    }

    var sudahLihatPanduan: Boolean
        get() = isPanduanSelesai(email)
        set(v) { setPanduanSelesai(email, v) }
}
