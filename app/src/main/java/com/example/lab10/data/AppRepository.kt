package com.example.lab10.data

import com.example.lab10.data.local.FinanceDao
import com.example.lab10.data.remote.FinanceApi
import com.example.lab10.data.remote.NetworkResult
import com.example.lab10.data.remote.safeApiCall
import com.example.lab10.data.remote.toEntity
import com.example.lab10.data.remote.toNetwork
import com.example.lab10.model.FinanceItem
import kotlinx.coroutines.flow.Flow
import retrofit2.HttpException

// Task 3/5 — data now comes exclusively from the network; Room only holds
// the last successful GET /items response, used as the Grid tab's source
// and as the offline fallback for the List tab when a refetch fails.
class AppRepository(
    private val dao: FinanceDao,
    private val api: FinanceApi
) {

    val cachedItems: Flow<List<FinanceItem>> = dao.getAll()

    suspend fun fetchItems(): NetworkResult<List<FinanceItem>> {
        val result = safeApiCall { api.getItems().map { it.toEntity() } }
        if (result is NetworkResult.Success) {
            dao.clearAll()
            dao.cacheAll(result.data)
        }
        return result
    }

    // Task 3 — the detail screen calls this by id on every visit instead of
    // receiving the item through navigation.
    suspend fun fetchItem(id: Int): NetworkResult<FinanceItem> =
        safeApiCall { api.getItem(id).toEntity() }

    // Task 4 — POST /items. The caller is expected to re-run fetchItems()
    // afterwards rather than trust this response as the new list state
    // (see control question 10).
    suspend fun createItem(title: String, amount: Double, isExpense: Boolean, description: String, date: String): NetworkResult<FinanceItem> {
        val draft = FinanceItem(title = title, amount = amount, isExpense = isExpense, description = description, date = date)
        return safeApiCall { api.createItem(draft.toNetwork()).toEntity() }
    }

    // Task 4 — DELETE /items/{id}
    suspend fun deleteItem(id: Int): NetworkResult<Unit> = safeApiCall {
        val response = api.deleteItem(id)
        if (!response.isSuccessful) throw HttpException(response)
    }

    // Local-only annotation layered on top of cached items; not part of the
    // required API and is reset whenever fetchItems() resyncs the cache.
    suspend fun toggleFavorite(item: FinanceItem) = dao.setFavorite(item.id, !item.isFavorite)

    fun getFilterCategories(): List<String> = listOf("Всі", "Витрати", "Доходи", "Обрані")

    fun getRelatedItems(items: List<FinanceItem>, item: FinanceItem): List<FinanceItem> =
        items.filter { it.isExpense == item.isExpense && it.id != item.id }.take(3)
}
