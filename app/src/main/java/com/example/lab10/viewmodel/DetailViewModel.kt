package com.example.lab10.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.lab10.data.AppRepository
import com.example.lab10.data.Currency
import com.example.lab10.data.UserPreferencesRepository
import com.example.lab10.data.remote.NetworkResult
import com.example.lab10.model.FinanceItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

sealed interface DetailUiState {
    data object Loading : DetailUiState
    data class Success(
        val item: FinanceItem,
        val relatedItems: List<FinanceItem>,
        val categoryTotal: Double,
        val currency: Currency
    ) : DetailUiState
    data class Error(val message: String) : DetailUiState
}

class DetailViewModel(
    private val itemId: Int,
    private val repository: AppRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<DetailUiState>(DetailUiState.Loading)
    val uiState: StateFlow<DetailUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    // Task 3 — GET /items/{id}, re-run every time the screen opens rather
    // than receiving the item through the navigation arguments.
    fun retry() = load()

    private fun load() {
        viewModelScope.launch {
            _uiState.value = DetailUiState.Loading
            when (val result = repository.fetchItem(itemId)) {
                is NetworkResult.Success -> {
                    val item = result.data
                    val cached = repository.cachedItems.first()
                    val related = repository.getRelatedItems(cached, item)
                    val categoryTotal = cached.filter { it.isExpense == item.isExpense }.sumOf { it.amount }
                    val currency = preferencesRepository.settings.first().currency
                    _uiState.value = DetailUiState.Success(item, related, categoryTotal, currency)
                }
                is NetworkResult.Error -> {
                    _uiState.value = DetailUiState.Error(result.message)
                }
            }
        }
    }

    fun toggleFavorite() {
        val state = _uiState.value
        if (state is DetailUiState.Success) {
            val updated = state.item.copy(isFavorite = !state.item.isFavorite)
            _uiState.value = state.copy(item = updated)
            viewModelScope.launch { repository.toggleFavorite(state.item) }
        }
    }

    companion object {
        fun factory(
            itemId: Int,
            repository: AppRepository,
            preferencesRepository: UserPreferencesRepository
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    DetailViewModel(itemId, repository, preferencesRepository) as T
            }
    }
}
