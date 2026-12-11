package com.example.feature.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.core.data.local.entity.AppLanguage
import com.example.core.data.local.entity.DigitStyle
import com.example.core.data.local.entity.FirstDayOfWeek
import com.example.core.data.local.entity.HorizontalPlacement
import com.example.core.data.local.entity.ThemePreference
import com.example.core.data.local.entity.WalletType
import com.example.core.data.preferences.UserPreferences
import com.example.core.designsystem.CategoryIconRegistry
import com.example.core.designsystem.LocalNeumorphicColors
import com.example.core.designsystem.LocalWindowWidthBucket
import com.example.core.designsystem.NeumorphicProgressBar
import com.example.core.designsystem.NeumorphicReliefButton
import com.example.core.designsystem.WindowWidthBucket
import com.example.core.designsystem.clearFocusOnTapOutside
import com.example.core.designsystem.softDropShadow
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.LocaleNumberFormatter

private const val TOTAL_ONBOARDING_STEPS = 4

/**
 * Guided 4-step bilingual onboarding and initial setup flow:
 * 1. Welcome, Language & Theme preview
 * 2. Primary Currency (required) & Secondary Currencies (optional)
 * 3. Number Formatting & First Day of Week with real-time preview
 * 4. First Wallet setup (supporting photo color extraction) or Skip
 */
@Composable
fun OnboardingScreen(
    preferences: UserPreferences,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectTheme: (ThemePreference) -> Unit,
    onSelectDigitStyle: (DigitStyle) -> Unit,
    onSelectDecimalPlaces: (Int) -> Unit,
    onSetGroupingEnabled: (Boolean) -> Unit,
    onSelectSymbolPosition: (HorizontalPlacement) -> Unit,
    onSelectSignPosition: (HorizontalPlacement) -> Unit,
    onSelectFirstDay: (FirstDayOfWeek) -> Unit,
    onComplete: (primaryIso: String, secondaryIsos: List<String>, walletDraft: OnboardingWalletDraft?) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val neuColors = LocalNeumorphicColors.current
    val widthBucket = LocalWindowWidthBucket.current
    val layoutDirection = LocalLayoutDirection.current

    var currentStep by rememberSaveable { mutableIntStateOf(0) }

    // Step 2: Currency state
    var selectedPrimaryIso by rememberSaveable {
        mutableStateOf(preferences.primaryCurrencyIso.takeIf { it.isNotBlank() })
    }
    var selectedSecondaryIsos by remember { mutableStateOf(preferences.secondaryCurrencyIsos) }
    var selectingSecondaryTab by rememberSaveable { mutableStateOf(false) }
    var currencySearchQuery by rememberSaveable { mutableStateOf("") }

    // Step 4: First Wallet state
    var walletType by remember { mutableStateOf(WalletType.CASH) }
    var walletName by remember { mutableStateOf("") }
    var platformName by remember { mutableStateOf("") }
    val balanceTextsByCurrency = remember { mutableStateMapOf<String, String>() }
    var walletColorHex by remember { mutableLongStateOf(CategoryIconRegistry.colorPresets.first()) }
    var walletIconUri by remember { mutableStateOf("") }
    var walletIconHash by remember { mutableStateOf("") }
    var extractedWalletColors by remember { mutableStateOf<List<Long>>(emptyList()) }
    var stepError by remember { mutableStateOf<String?>(null) }

    BackHandler(enabled = currentStep > 0) {
        stepError = null
        currentStep = (currentStep - 1).coerceAtLeast(0)
    }

    val activeCurrencies = remember(selectedPrimaryIso, selectedSecondaryIsos) {
        (listOfNotNull(selectedPrimaryIso) + selectedSecondaryIsos).distinct()
    }

    Surface(
        color = neuColors.background,
        modifier = modifier
            .fillMaxSize()
            .clearFocusOnTapOutside()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = if (widthBucket == WindowWidthBucket.EXPANDED) 920.dp else 640.dp)
            ) {
                // Header with Step Counter + Progress Bar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.appTitle,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = neuColors.textPrimary
                        )
                        val stepText = buildString {
                            append(strings.onboarding.stepLabel)
                            append(" ")
                            append(LocaleNumberFormatter.applyDigitStyle((currentStep + 1).toString(), preferences.digitStyle))
                            append(" ")
                            append(strings.onboarding.ofLabel)
                            append(" ")
                            append(LocaleNumberFormatter.applyDigitStyle(TOTAL_ONBOARDING_STEPS.toString(), preferences.digitStyle))
                        }
                        Text(
                            text = stepText,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = neuColors.slateAccent,
                            modifier = Modifier.testTag("onboarding_step_indicator")
                        )
                    }
                    NeumorphicProgressBar(
                        progress = (currentStep + 1).toFloat() / TOTAL_ONBOARDING_STEPS.toFloat(),
                        fillColor = neuColors.slateAccent,
                        height = 8.dp
                    )
                }

                // Animated Step Body
                val rtlSign = if (layoutDirection == LayoutDirection.Rtl) -1 else 1
                AnimatedContent(
                    targetState = currentStep,
                    transitionSpec = {
                        val forward = targetState >= initialState
                        val enterOffset = { width: Int -> (width / 5) * rtlSign * if (forward) 1 else -1 }
                        val exitOffset = { width: Int -> (width / 5) * rtlSign * if (forward) -1 else 1 }
                        (fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                            slideInHorizontally(tween(260, easing = FastOutSlowInEasing), enterOffset))
                            .togetherWith(
                                fadeOut(tween(180, easing = FastOutSlowInEasing)) +
                                    slideOutHorizontally(tween(220, easing = FastOutSlowInEasing), exitOffset)
                            )
                    },
                    label = "onboarding_step_transition",
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) { step ->
                    when (step) {
                        0 -> OnboardingWelcomeStep(
                            preferences = preferences,
                            onSelectLanguage = onSelectLanguage,
                            onSelectTheme = onSelectTheme
                        )
                        1 -> OnboardingCurrenciesStep(
                            preferences = preferences,
                            selectedPrimaryIso = selectedPrimaryIso,
                            selectedSecondaryIsos = selectedSecondaryIsos,
                            selectingSecondaryStep = selectingSecondaryTab,
                            searchQuery = currencySearchQuery,
                            onSelectTab = { selectingSecondaryTab = it },
                            onSearchQueryChange = { currencySearchQuery = it },
                            onSelectPrimary = { iso ->
                                selectedPrimaryIso = iso
                                selectedSecondaryIsos = selectedSecondaryIsos - iso
                                stepError = null
                            },
                            onToggleSecondary = { iso ->
                                selectedSecondaryIsos = if (iso in selectedSecondaryIsos) {
                                    selectedSecondaryIsos - iso
                                } else {
                                    selectedSecondaryIsos + iso
                                }
                            }
                        )
                        2 -> OnboardingFormattingStep(
                            preferences = preferences,
                            previewCurrencyIso = selectedPrimaryIso ?: "USD",
                            onSelectDigitStyle = onSelectDigitStyle,
                            onSelectDecimalPlaces = onSelectDecimalPlaces,
                            onSetGroupingEnabled = onSetGroupingEnabled,
                            onSelectSymbolPosition = onSelectSymbolPosition,
                            onSelectSignPosition = onSelectSignPosition,
                            onSelectFirstDay = onSelectFirstDay
                        )
                        else -> OnboardingFirstWalletStep(
                            preferences = preferences,
                            activeCurrencies = activeCurrencies,
                            walletType = walletType,
                            walletName = walletName,
                            platformName = platformName,
                            balanceTextsByCurrency = balanceTextsByCurrency,
                            colorHex = walletColorHex,
                            iconUri = walletIconUri,
                            extractedColors = extractedWalletColors,
                            onWalletTypeChange = { walletType = it },
                            onWalletNameChange = {
                                walletName = it
                                stepError = null
                            },
                            onPlatformNameChange = { platformName = it },
                            onImagePicked = { uri, hash, colors, autoColor ->
                                walletIconUri = uri
                                walletIconHash = hash
                                extractedWalletColors = colors
                                walletColorHex = autoColor
                                stepError = null
                            },
                            onColorSelected = {
                                walletColorHex = it
                                stepError = null
                            }
                        )
                    }
                }

                // Bottom Navigation Footer
                Surface(
                    color = neuColors.background,
                    modifier = Modifier
                        .fillMaxWidth()
                        .softDropShadow(
                            cornerRadius = 0.dp,
                            offset = 4.dp,
                            blurRadius = 10.dp,
                            surfaceColor = neuColors.background
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!stepError.isNullOrBlank()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(neuColors.coralContainer.copy(alpha = 0.7f))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = neuColors.coral,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stepError.orEmpty(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = neuColors.coral
                                )
                            }
                        }

                        if (currentStep == TOTAL_ONBOARDING_STEPS - 1) {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                TextButton(
                                    onClick = {
                                        selectedPrimaryIso?.let { primary ->
                                            onComplete(primary, selectedSecondaryIsos, null)
                                        }
                                    },
                                    modifier = Modifier.testTag("onboarding_skip_button")
                                ) {
                                    Text(
                                        text = strings.onboarding.skipForNow,
                                        color = neuColors.textSecondary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (currentStep > 0) {
                                NeumorphicReliefButton(
                                    text = strings.onboarding.back,
                                    onClick = {
                                        stepError = null
                                        currentStep -= 1
                                    },
                                    modifier = Modifier.weight(1f),
                                    testTag = "onboarding_back_button"
                                )
                            }

                            val nextEnabled = currentStep != 1 || selectedPrimaryIso != null
                            val nextText = when (currentStep) {
                                TOTAL_ONBOARDING_STEPS - 1 -> strings.onboarding.saveWalletAndFinish
                                else -> strings.onboarding.next
                            }

                            NeumorphicReliefButton(
                                text = nextText,
                                accentColor = if (currentStep == TOTAL_ONBOARDING_STEPS - 1) {
                                    neuColors.emerald
                                } else {
                                    neuColors.slateAccent
                                },
                                contentColor = neuColors.surfaceElevated,
                                enabled = nextEnabled,
                                onClick = {
                                    stepError = null
                                    when (currentStep) {
                                        0 -> currentStep = 1
                                        1 -> if (selectedPrimaryIso != null) currentStep = 2
                                        2 -> currentStep = 3
                                        else -> {
                                            val primary = selectedPrimaryIso ?: return@NeumorphicReliefButton
                                            val cleanName = walletName.trim()
                                            if (cleanName.isBlank() || walletIconUri.isBlank() || walletIconHash.isBlank()) {
                                                stepError = strings.validationRequiredError
                                            } else {
                                                val parsedBalances = activeCurrencies.associateWith { iso ->
                                                    balanceTextsByCurrency[iso]
                                                        .orEmpty()
                                                        .replace(",", "")
                                                        .toDoubleOrNull()
                                                        ?.coerceAtLeast(0.0)
                                                        ?: 0.0
                                                }
                                                val iconKey = when (walletType) {
                                                    WalletType.CASH -> "account_balance_wallet"
                                                    WalletType.BANK_ACCOUNT -> "account_balance"
                                                    WalletType.DIGITAL_WALLET -> "smartphone"
                                                }
                                                onComplete(
                                                    primary,
                                                    selectedSecondaryIsos,
                                                    OnboardingWalletDraft(
                                                        name = cleanName,
                                                        walletType = walletType,
                                                        platformName = platformName,
                                                        initialBalancesByCurrency = parsedBalances,
                                                        colorHex = walletColorHex,
                                                        iconKey = iconKey,
                                                        iconUri = walletIconUri,
                                                        iconHash = walletIconHash
                                                    )
                                                )
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1.4f),
                                testTag = if (currentStep == TOTAL_ONBOARDING_STEPS - 1) {
                                    "onboarding_finish_wallet_button"
                                } else {
                                    "setup_continue_button"
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
