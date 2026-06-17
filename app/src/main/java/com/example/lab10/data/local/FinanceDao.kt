package com.example.lab10.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.lab10.model.FinanceItem
import kotlinx.coroutines.flow.Flow

@Dao
interface FinanceDao {

    @Query("SELECT * FROM finance_items ORDER BY id")
    fun getAll(): Flow<List<FinanceItem>>

    @Query("SELECT * FROM finance_items WHERE id = :id LIMIT 1")
    suspend fun getById(id: Int): FinanceItem?

    @Query("SELECT COUNT(*) FROM finance_items")
    suspend fun count(): Int

    @Insert
    suspend fun insert(item: FinanceItem)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<FinanceItem>)

    @Delete
    suspend fun delete(item: FinanceItem)

    @Query("DELETE FROM finance_items WHERE id = :id")
    suspend fun deleteById(id: Int)

    // Task 5 — cache replacement after a successful GET /items: wipe the
    // table and reinsert so the cache mirrors exactly what the server has.
    @Query("DELETE FROM finance_items")
    suspend fun clearAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun cacheAll(items: List<FinanceItem>)

    @Query("UPDATE finance_items SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun setFavorite(id: Int, isFavorite: Boolean)
}
