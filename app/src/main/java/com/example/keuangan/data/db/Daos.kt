package com.example.keuangan.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.keuangan.data.model.CategoryEntity
import com.example.keuangan.data.model.MonthSummaryRow
import com.example.keuangan.data.model.SummaryRow
import com.example.keuangan.data.model.TransactionEntity
import com.example.keuangan.data.model.TransactionType
import com.example.keuangan.data.model.TransactionWithCategory
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface TransactionDao {
    @Transaction
    @Query("SELECT * FROM transactions WHERE date BETWEEN :start AND :end ORDER BY date DESC, createdAt DESC")
    fun observeInRange(start: LocalDate, end: LocalDate): Flow<List<TransactionWithCategory>>

    @Query(
        """
        SELECT COALESCE(SUM(CASE WHEN type = 'INCOME' THEN amountRupiah END), 0) AS income,
               COALESCE(SUM(CASE WHEN type = 'EXPENSE' THEN amountRupiah END), 0) AS expense
        FROM transactions WHERE date BETWEEN :start AND :end
        """,
    )
    fun observeSummary(start: LocalDate, end: LocalDate): Flow<SummaryRow>

    /** Accumulated balance (income - expense) of every transaction up to and including [end]. */
    @Query(
        """
        SELECT COALESCE(SUM(CASE WHEN type = 'INCOME' THEN amountRupiah ELSE -amountRupiah END), 0)
        FROM transactions WHERE date <= :end
        """,
    )
    fun observeBalanceUntil(end: LocalDate): Flow<Long>

    @Query(
        """
        SELECT substr(date, 1, 7) AS month,
               COALESCE(SUM(CASE WHEN type = 'INCOME' THEN amountRupiah END), 0) AS income,
               COALESCE(SUM(CASE WHEN type = 'EXPENSE' THEN amountRupiah END), 0) AS expense
        FROM transactions GROUP BY month ORDER BY month DESC
        """,
    )
    fun observeMonthlySummaries(): Flow<List<MonthSummaryRow>>

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getById(id: Long): TransactionEntity?

    @Insert
    suspend fun insert(transaction: TransactionEntity): Long

    @Update
    suspend fun update(transaction: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM transactions WHERE categoryId = :categoryId")
    suspend fun countByCategory(categoryId: Long): Int

    @Query("UPDATE transactions SET categoryId = :toId WHERE categoryId = :fromId")
    suspend fun reassignCategory(fromId: Long, toId: Long)
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM category WHERE type = :type ORDER BY id")
    fun observeByType(type: TransactionType): Flow<List<CategoryEntity>>

    @Query("SELECT COUNT(*) FROM category WHERE type = :type AND name = :name COLLATE NOCASE AND id != :excludeId")
    suspend fun countByName(name: String, type: TransactionType, excludeId: Long): Int

    @Insert
    suspend fun insert(category: CategoryEntity): Long

    @Update
    suspend fun update(category: CategoryEntity)

    @Delete
    suspend fun delete(category: CategoryEntity)
}
