package com.example.keuangan.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.keuangan.data.model.CategoryEntity
import com.example.keuangan.data.model.TransactionEntity
import java.time.LocalDate

class Converters {
    @TypeConverter
    fun fromDate(date: LocalDate?): String? = date?.toString()

    @TypeConverter
    fun toDate(value: String?): LocalDate? = value?.let(LocalDate::parse)
}

@Database(
    entities = [CategoryEntity::class, TransactionEntity::class],
    version = 1,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao

    companion object {
        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "keuangan.db")
                .addCallback(SeedCallback)
                .build()
    }
}

private val DEFAULT_INCOME = listOf("Gaji", "Bonus", "Usaha", "Lainnya")
private val DEFAULT_EXPENSE = listOf(
    "Makanan & Minuman",
    "Kebutuhan Pokok",
    "Transportasi",
    "Tagihan",
    "Kesehatan",
    "Pendidikan",
    "Hiburan",
    "Lainnya",
)

private object SeedCallback : RoomDatabase.Callback() {
    override fun onCreate(db: SupportSQLiteDatabase) {
        val sql = "INSERT INTO category (name, type, isDefault) VALUES (?, ?, 1)"
        DEFAULT_INCOME.forEach { db.execSQL(sql, arrayOf(it, "INCOME")) }
        DEFAULT_EXPENSE.forEach { db.execSQL(sql, arrayOf(it, "EXPENSE")) }
    }
}
