package com.example.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.core.data.local.entity.AppLanguage
import com.example.core.designsystem.CurrencyDirectoryRow
import com.example.core.designsystem.LocalNeumorphicColors
import com.example.core.designsystem.NeumorphicInsetTextField
import com.example.core.designsystem.NeumorphicReliefButton
import com.example.core.designsystem.clearFocusOnTapOutside
import com.example.core.i18n.CurrencyCatalog
import com.example.core.i18n.InputLimits
import com.example.core.i18n.LocalAppStrings

/**
 * Searchable alphabetically sorted world currency picker displaying Flag, ISO 4217 code,
 * Symbol, and localized name for every currency.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CurrencyPickerSheet(
    language: AppLanguage,
    primaryIso: String,
    secondaryIsos: List<String>,
    isMultiSelect: Boolean,
    onSelectPrimary: (String) -> Unit,
    onToggleSecondary: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }

    val filteredCurrencies = remember(query) { CurrencyCatalog.search(query) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = neuColors.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
                .widthIn(max = 640.dp)
                .clearFocusOnTapOutside()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isMultiSelect) strings.chooseSecondaryCurrencies else strings.choosePrimaryCurrency,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = neuColors.textPrimary
            )

            NeumorphicInsetTextField(
                value = query,
                onValueChange = { query = it.take(InputLimits.MAX_TITLE_OR_NAME_LENGTH) },
                placeholder = strings.searchCurrencyPlaceholder,
                leadingIcon = Icons.Rounded.Search,
                maxLength = InputLimits.MAX_TITLE_OR_NAME_LENGTH,
                showCounter = false,
                imeAction = ImeAction.Search,
                testTag = "currency_search_input"
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                items(filteredCurrencies, key = { it.iso }) { currency ->
                    val isPrimary = currency.iso.equals(primaryIso, ignoreCase = true)
                    val isSecondary = secondaryIsos.any { it.equals(currency.iso, ignoreCase = true) }
                    val selected = if (isMultiSelect) isSecondary else isPrimary

                    CurrencyDirectoryRow(
                        currency = currency,
                        language = language,
                        selected = selected,
                        isPrimaryLocked = isMultiSelect && isPrimary,
                        primaryBadgeText = strings.primaryCurrencyLabel,
                        testTagPrefix = "currency_row",
                        onClick = {
                            if (isMultiSelect) {
                                if (!isPrimary) onToggleSecondary(currency.iso)
                            } else {
                                onSelectPrimary(currency.iso)
                                onDismiss()
                            }
                        }
                    )
                }
            }

            NeumorphicReliefButton(
                text = strings.close,
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                testTag = "currency_picker_close"
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
