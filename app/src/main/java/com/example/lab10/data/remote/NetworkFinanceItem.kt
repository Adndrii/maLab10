package com.example.lab10.data.remote

import com.example.lab10.model.FinanceItem
import kotlinx.serialization.Serializable

// Task 2 — JSON wire format for the API. `id` is nullable because the
// client never supplies it on create (the server assigns it), and
// `description` is nullable because the API may omit it for an item.
@Serializable
data class NetworkFinanceItem(
    val id: Int? = null,
    val title: String,
    val amount: Double,
    val isExpense: Boolean,
    val description: String? = null,
    val date: String,
    val isFavorite: Boolean = false
)

fun NetworkFinanceItem.toEntity(): FinanceItem = FinanceItem(
    id = id ?: 0,
    title = title,
    amount = amount,
    isExpense = isExpense,
    description = description ?: "",
    date = date,
    isFavorite = isFavorite
)

fun FinanceItem.toNetwork(): NetworkFinanceItem = NetworkFinanceItem(
    id = null,
    title = title,
    amount = amount,
    isExpense = isExpense,
    description = description,
    date = date,
    isFavorite = isFavorite
)
