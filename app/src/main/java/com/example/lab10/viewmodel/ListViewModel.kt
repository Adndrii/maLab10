package com.example.lab10.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.lab10.data.AppRepository
import com.example.lab10.data.Currency
import com.example.lab10.data.SortMode
import com.example.lab10.data.UserPreferencesRepository
import com.example.lab10.data.remote.NetworkResult
import com.example.lab10.model.FinanceItem
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface ListUiState {
    data object Loading : ListUiState
    data class Content(val isOffline: Boolean) : ListUiState
    data class Error(val message: String) : ListUiState
}

class ListViewModel(
    private val repository: AppRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<ListUiState>(ListUiState.Loading)
    val uiState: StateFlow<ListUiState> = _uiState.asStateFlow()

    private val _rawItems = MutableStateFlow<List<FinanceItem>>(emptyList())

    private val _operationInProgress = MutableStateFlow(false)
    val operationInProgress: StateFlow<Boolean> = _operationInProgress.asStateFlow()

    private val _events = Channel<String>(Channel.BUFFERED)
    val events: Flow<String> = _events.receiveAsFlow()

    private val _filterState = MutableStateFlow("Всі")
    val filterState: StateFlow<String> = _filterState.asStateFlow()

    val filterCategories: List<String> = repository.getFilterCategories()

    val currency: StateFlow<Currency> = preferencesRepository.settings
        .map { it.currency }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Currency.UAH)

    val filteredItems: StateFlow<List<FinanceItem>> =
        combine(_rawItems, _filterState, preferencesRepository.settings) { items, filter, settings ->
            val filtered = when (filter) {
                "Витрати" -> items.filter { it.isExpense }
                "Доходи"  -> items.filter { !it.isExpense }
                "Обрані"  -> items.filter { it.isFavorite }
                else       -> items
            }
            when (settings.sortMode) {
                SortMode.BY_DATE   -> filtered.sortedBy { it.date }
                SortMode.BY_AMOUNT -> filtered.sortedByDescending { it.amount }
                SortMode.BY_NAME   -> filtered.sortedBy { it.title }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    init { refresh() }

    fun refresh() {
        viewModelScope.launch {
            _uiState.value = ListUiState.Loading
            when (val result = repository.fetchItems()) {
                is NetworkResult.Success -> {
                    _rawItems.value = result.data
                    _uiState.value = ListUiState.Content(isOffline = false)
                }
                is NetworkResult.Error -> {
                    val cached = repository.cachedItems.first()
                    if (cached.isNotEmpty()) {
                        _rawItems.value = cached
                        _uiState.value = ListUiState.Content(isOffline = true)
                    } else {
                        _uiState.value = ListUiState.Error(result.message)
                    }
                }
            }
        }
    }

    fun setFilter(filter: String) { _filterState.value = filter }

    fun toggleFavorite(item: FinanceItem) {
        val updated = item.copy(isFavorite = !item.isFavorite)
        _rawItems.value = _rawItems.value.map { if (it.id == item.id) updated else it }
        viewModelScope.launch { repository.toggleFavorite(item) }
    }

    fun deleteItem(item: FinanceItem) {
        viewModelScope.launch {
            _operationInProgress.value = true
            when (val result = repository.deleteItem(item.id)) {
                is NetworkResult.Success -> refresh()
                is NetworkResult.Error   -> _events.send("Не вдалося видалити «${item.title}»: ${result.message}")
            }
            _operationInProgress.value = false
        }
    }

    // Lab10 Task 2-3 — extended signature: category, priority, note added on top of Lab9 fields
    fun addItem(
        title: String,
        amount: Double,
        category: String,
        isExpense: Boolean,
        priority: Int,
        note: String
    ) {
        val today = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date())
        val description = "[$category] Пріоритет: $priority/10. $note"
        viewModelScope.launch {
            _operationInProgress.value = true
            val result = repository.createItem(
                title = title,
                amount = amount,
                isExpense = isExpense,
                description = description,
                date = today
            )
            when (result) {
                is NetworkResult.Success -> refresh()
                is NetworkResult.Error   -> _events.send("Не вдалося додати операцію: ${result.message}")
            }
            _operationInProgress.value = false
        }
    }

    companion object {
        fun factory(
            repository: AppRepository,
            preferencesRepository: UserPreferencesRepository
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    ListViewModel(repository, preferencesRepository) as T
            }
    }
}
