package com.kasku.app.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "transaksi")
data class Transaksi(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val jumlah: Long,
    val tipe: String,       // "MASUK" atau "KELUAR"
    val kategori: String,   // kategori pengeluaran, atau sumber dana untuk pemasukan
    val akun: String = "Bank", // "Tunai", "Bank" (Mobile Banking), atau "E-wallet"
    val catatan: String,
    val tanggal: Long
)

@Entity(tableName = "anggaran")
data class Anggaran(
    @PrimaryKey val kategori: String,
    val batas: Long
)

@Dao
interface KasDao {
    @Query("SELECT * FROM transaksi ORDER BY tanggal DESC")
    fun semuaTransaksi(): Flow<List<Transaksi>>

    @Insert
    suspend fun tambah(t: Transaksi)

    @Query("SELECT * FROM anggaran ORDER BY kategori")
    fun semuaAnggaran(): Flow<List<Anggaran>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun simpanAnggaran(a: Anggaran)

    @Query("SELECT COUNT(*) FROM anggaran")
    suspend fun jumlahAnggaran(): Int

    @Query("SELECT batas FROM anggaran WHERE kategori = :k")
    suspend fun batas(k: String): Long?

    @Query("SELECT COALESCE(SUM(jumlah), 0) FROM transaksi WHERE tipe = 'KELUAR' AND kategori = :k AND tanggal >= :desde")
    suspend fun totalKeluar(k: String, desde: Long): Long

    @Query("DELETE FROM transaksi")
    suspend fun hapusSemuaTransaksi()

    @Query("DELETE FROM transaksi WHERE id = (SELECT id FROM transaksi WHERE tipe = 'MASUK' ORDER BY tanggal DESC LIMIT 1)")
    suspend fun hapusIsiSaldoTerakhir()

    @Query("DELETE FROM transaksi WHERE id = (SELECT id FROM transaksi WHERE tipe = 'KELUAR' ORDER BY tanggal DESC LIMIT 1)")
    suspend fun hapusPengeluaranTerakhir()
}

@Database(entities = [Transaksi::class, Anggaran::class], version = 2, exportSchema = false)
abstract class KasDatabase : RoomDatabase() {
    abstract fun dao(): KasDao

    companion object {
        @Volatile private var inst: KasDatabase? = null
        private var currentSafeEmail: String = ""

        fun get(c: Context, email: String = ""): KasDatabase {
            val safe = email.lowercase().trim().ifBlank { "guest" }.replace(Regex("[^a-z0-9]"), "_")
            val dbName = "kasku_$safe.db"
            if (inst != null && currentSafeEmail == safe) return inst!!
            return synchronized(this) {
                if (inst != null && currentSafeEmail == safe) {
                    inst!!
                } else {
                    inst?.close()
                    Room.databaseBuilder(c.applicationContext, KasDatabase::class.java, dbName)
                        .fallbackToDestructiveMigration()
                        .build().also {
                            inst = it
                            currentSafeEmail = safe
                        }
                }
            }
        }
    }
}
