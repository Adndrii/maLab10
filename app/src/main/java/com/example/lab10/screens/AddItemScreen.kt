package com.example.lab10.screens

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.lab10.ui.theme.AppTheme
import com.example.lab10.ui.theme.WindowWidthSizeClass
import com.example.lab10.ui.theme.rememberWindowWidthSizeClass
import com.example.lab10.viewmodel.ListViewModel

private val CATEGORIES = listOf("Їжа", "Транспорт", "Зарплата", "Комуналка", "Розваги", "Медицина", "Інше")
private const val CATEGORY_PLACEHOLDER = "Оберіть категорію"

// Validation helpers — pure functions, easy to unit-test
private fun validateTitle(value: String): String? = when {
    value.isBlank()   -> "Назва не може бути порожньою"
    value.length < 3  -> "Назва має містити щонайменше 3 символи"
    else              -> null
}

private fun validateAmount(value: String): String? {
    val num = value.toDoubleOrNull()
    return when {
        value.isBlank() -> "Вкажіть суму"
        num == null     -> "Введіть коректне число"
        num <= 0        -> "Сума має бути більше 0"
        num > 1_000_000 -> "Сума не може перевищувати 1 000 000"
        else            -> null
    }
}

private fun validateCategory(value: String): String? =
    if (value.isEmpty() || value == CATEGORY_PLACEHOLDER) "Оберіть категорію зі списку" else null

// Lab10 Task 3 — regex validation: note must be ≥ 10 chars and start with a letter/digit
private val noteRegex = Regex("^[\\p{L}\\d][\\s\\S]{9,}$")
private fun validateNote(value: String): String? = when {
    value.isBlank()              -> "Нотатка не може бути порожньою"
    !value.matches(noteRegex)    -> "Нотатка має містити щонайменше 10 символів і починатись з букви або цифри"
    else                         -> null
}

// Lab10 Task 2-5 — full-screen form replacing the AddItemDialog from Lab9
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddItemScreen(
    viewModel: ListViewModel,
    onNavigateBack: () -> Unit
) {
    var title     by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var category  by remember { mutableStateOf("") }
    var isExpense by remember { mutableStateOf(true) }
    var priority  by remember { mutableStateOf(5f) }
    var note      by remember { mutableStateOf("") }

    // Touched flags — validation fires on blur, not on every keystroke
    var titleTouched    by remember { mutableStateOf(false) }
    var amountTouched   by remember { mutableStateOf(false) }
    var categoryTouched by remember { mutableStateOf(false) }
    var noteTouched     by remember { mutableStateOf(false) }

    val titleError    = if (titleTouched) validateTitle(title) else null
    val amountError   = if (amountTouched) validateAmount(amountText) else null
    val categoryError = if (categoryTouched) validateCategory(category) else null
    val noteError     = if (noteTouched) validateNote(note) else null

    // derivedStateOf avoids recomposing the button on unrelated state changes
    val isFormValid by remember {
        derivedStateOf {
            validateTitle(title) == null &&
            validateAmount(amountText) == null &&
            validateCategory(category) == null &&
            validateNote(note) == null
        }
    }

    // Focus management — Task 4
    val titleFocus  = remember { FocusRequester() }
    val amountFocus = remember { FocusRequester() }
    val noteFocus   = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    val windowSizeClass = rememberWindowWidthSizeClass()
    val isExpanded = windowSizeClass == WindowWidthSizeClass.Expanded

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Нова фінансова операція") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                }
            )
        }
    ) { innerPadding ->
        // imePadding ensures the active field is never hidden behind the soft keyboard (Task 4)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                // Tap outside any field to dismiss keyboard (Task 4)
                .pointerInput(Unit) { detectTapGestures { focusManager.clearFocus() } },
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .then(
                        // Task 5 — tablet: constrain to 600 dp and center; phone: full width
                        if (isExpanded) Modifier.widthIn(max = 600.dp) else Modifier.fillMaxWidth()
                    )
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // ── Section 1: Основна інформація ──────────────────────────
                FormSectionHeader(title = "Основна інформація")

                // Field 1 — Text: title (min 3 chars)
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Назва операції *") },
                    singleLine = true,
                    isError = titleError != null,
                    supportingText = { if (titleError != null) Text(titleError, color = MaterialTheme.colorScheme.error) },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { amountFocus.requestFocus() }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(titleFocus)
                        .onFocusChanged { if (!it.isFocused && title.isNotEmpty()) titleTouched = true }
                )

                // Field 2 — Number: amount (0 < x ≤ 1 000 000)
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Сума *") },
                    singleLine = true,
                    isError = amountError != null,
                    supportingText = { if (amountError != null) Text(amountError, color = MaterialTheme.colorScheme.error) },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(amountFocus)
                        .onFocusChanged { if (!it.isFocused && amountText.isNotEmpty()) amountTouched = true }
                )

                // Field 3 — Dropdown: category
                CategoryDropdown(
                    selected = category,
                    onSelect = { category = it; categoryTouched = true },
                    error = categoryError
                )

                Spacer(modifier = Modifier.height(8.dp))

                // ── Section 2: Додаткові параметри ─────────────────────────
                FormSectionHeader(title = "Додаткові параметри")

                // Field 4 — Switch: isExpense
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Тип операції", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            if (isExpense) "Витрата" else "Дохід",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isExpense,
                        onCheckedChange = { isExpense = it }
                    )
                }

                HorizontalDivider()

                // Field 5 — Slider: priority 1..10
                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Пріоритет операції", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "${priority.toInt()} / 10",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = priority,
                        onValueChange = { priority = it },
                        valueRange = 1f..10f,
                        steps = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("1 — Низький", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("10 — Критичний", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                HorizontalDivider()

                Spacer(modifier = Modifier.height(4.dp))

                // Field 6 — Text: note (regex: ≥10 chars, starts with letter/digit)
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Нотатка *") },
                    placeholder = { Text("Щонайменше 10 символів…") },
                    singleLine = false,
                    minLines = 3,
                    maxLines = 5,
                    isError = noteError != null,
                    supportingText = { if (noteError != null) Text(noteError, color = MaterialTheme.colorScheme.error) },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { focusManager.clearFocus() }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(noteFocus)
                        .onFocusChanged { if (!it.isFocused && note.isNotEmpty()) noteTouched = true }
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Save button — disabled until all fields pass validation (Task 3)
                Button(
                    onClick = {
                        // Mark all fields as touched before saving to show any remaining errors
                        titleTouched = true; amountTouched = true
                        categoryTouched = true; noteTouched = true
                        if (isFormValid) {
                            viewModel.addItem(
                                title = title.trim(),
                                amount = amountText.toDouble(),
                                category = category,
                                isExpense = isExpense,
                                priority = priority.toInt(),
                                note = note.trim()
                            )
                            onNavigateBack()
                        }
                    },
                    enabled = isFormValid,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Зберегти операцію")
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = onNavigateBack,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Скасувати")
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryDropdown(
    selected: String,
    onSelect: (String) -> Unit,
    error: String?
) {
    var expanded by remember { mutableStateOf(false) }
    val displayValue = selected.ifEmpty { CATEGORY_PLACEHOLDER }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it }
    ) {
        OutlinedTextField(
            value = displayValue,
            onValueChange = {},
            readOnly = true,
            label = { Text("Категорія *") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            isError = error != null,
            supportingText = { if (error != null) Text(error, color = MaterialTheme.colorScheme.error) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            CATEGORIES.forEach { cat ->
                DropdownMenuItem(
                    text = { Text(cat) },
                    onClick = { onSelect(cat); expanded = false }
                )
            }
        }
    }
}

@Composable
private fun FormSectionHeader(title: String) {
    Column(modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        HorizontalDivider(modifier = Modifier.padding(top = 4.dp))
    }
}

// ── Previews (Task 1 requirement) ──────────────────────────────────────────

@Preview(name = "Form — Empty (Phone)", showBackground = true, widthDp = 360, heightDp = 800)
@Preview(name = "Form — Empty (Tablet)", showBackground = true, widthDp = 840, heightDp = 1200)
@Composable
private fun AddItemScreenEmptyPreview() {
    AppTheme {
        AddItemScreenStateless(
            title = "", amountText = "", category = "", isExpense = true, priority = 5f, note = "",
            titleError = null, amountError = null, categoryError = null, noteError = null,
            isFormValid = false, onSave = {}, onCancel = {}
        )
    }
}

@Preview(name = "Form — With Errors (Phone)", showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun AddItemScreenErrorPreview() {
    AppTheme {
        AddItemScreenStateless(
            title = "AB", amountText = "-5", category = "", isExpense = true, priority = 7f, note = "Short",
            titleError = "Назва має містити щонайменше 3 символи",
            amountError = "Сума має бути більше 0",
            categoryError = "Оберіть категорію зі списку",
            noteError = "Нотатка має містити щонайменше 10 символів і починатись з букви або цифри",
            isFormValid = false, onSave = {}, onCancel = {}
        )
    }
}

@Preview(name = "Form — Valid (Phone)", showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun AddItemScreenValidPreview() {
    AppTheme {
        AddItemScreenStateless(
            title = "Продукти з супермаркету", amountText = "450.50", category = "Їжа",
            isExpense = true, priority = 6f, note = "Щотижневі покупки в АТБ",
            titleError = null, amountError = null, categoryError = null, noteError = null,
            isFormValid = true, onSave = {}, onCancel = {}
        )
    }
}

// Stateless version for Previews
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddItemScreenStateless(
    title: String, amountText: String, category: String,
    isExpense: Boolean, priority: Float, note: String,
    titleError: String?, amountError: String?, categoryError: String?, noteError: String?,
    isFormValid: Boolean, onSave: () -> Unit, onCancel: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Нова фінансова операція") },
                navigationIcon = {
                    IconButton(onClick = onCancel) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            FormSectionHeader("Основна інформація")
            OutlinedTextField(value = title, onValueChange = {}, label = { Text("Назва операції *") },
                singleLine = true, isError = titleError != null,
                supportingText = { if (titleError != null) Text(titleError, color = MaterialTheme.colorScheme.error) },
                modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = amountText, onValueChange = {}, label = { Text("Сума *") },
                singleLine = true, isError = amountError != null,
                supportingText = { if (amountError != null) Text(amountError, color = MaterialTheme.colorScheme.error) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth())
            CategoryDropdown(selected = category, onSelect = {}, error = categoryError)
            Spacer(Modifier.height(8.dp))
            FormSectionHeader("Додаткові параметри")
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Column {
                    Text("Тип операції", style = MaterialTheme.typography.bodyLarge)
                    Text(if (isExpense) "Витрата" else "Дохід", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = isExpense, onCheckedChange = {})
            }
            HorizontalDivider()
            Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    Text("Пріоритет операції", style = MaterialTheme.typography.bodyLarge)
                    Text("${priority.toInt()} / 10", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                }
                Slider(value = priority, onValueChange = {}, valueRange = 1f..10f, steps = 8, modifier = Modifier.fillMaxWidth())
            }
            HorizontalDivider()
            Spacer(Modifier.height(4.dp))
            OutlinedTextField(value = note, onValueChange = {}, label = { Text("Нотатка *") },
                singleLine = false, minLines = 3, maxLines = 5, isError = noteError != null,
                supportingText = { if (noteError != null) Text(noteError, color = MaterialTheme.colorScheme.error) },
                modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(16.dp))
            Button(onClick = onSave, enabled = isFormValid, modifier = Modifier.fillMaxWidth()) { Text("Зберегти операцію") }
            OutlinedButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) { Text("Скасувати") }
        }
    }
}
