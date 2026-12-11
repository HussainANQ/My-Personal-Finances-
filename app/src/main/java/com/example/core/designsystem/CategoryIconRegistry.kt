package com.example.core.designsystem

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalGroceryStore
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Redeem
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Maps persisted category `iconKey` strings to Material Symbols icons and offers a wide palette
 * of distinct preset colors so every Income & Expense category can maintain a unique icon & color.
 */
object CategoryIconRegistry {

    val iconOptions: List<Pair<String, ImageVector>> = listOf(
        "restaurant" to Icons.Rounded.Restaurant,
        "local_cafe" to Icons.Rounded.LocalCafe,
        "local_grocery_store" to Icons.Rounded.LocalGroceryStore,
        "home" to Icons.Rounded.Home,
        "directions_car" to Icons.Rounded.DirectionsCar,
        "directions_bus" to Icons.Rounded.DirectionsBus,
        "bolt" to Icons.Rounded.Bolt,
        "water_drop" to Icons.Rounded.WaterDrop,
        "favorite" to Icons.Rounded.Favorite,
        "medical_services" to Icons.Rounded.MedicalServices,
        "shopping_bag" to Icons.Rounded.ShoppingBag,
        "shopping_cart" to Icons.Rounded.ShoppingCart,
        "movie" to Icons.Rounded.Movie,
        "subscriptions" to Icons.Rounded.Subscriptions,
        "flight" to Icons.Rounded.Flight,
        "school" to Icons.Rounded.School,
        "pets" to Icons.Rounded.Pets,
        "child_care" to Icons.Rounded.ChildCare,
        "fitness_center" to Icons.Rounded.FitnessCenter,
        "smartphone" to Icons.Rounded.Smartphone,
        "build" to Icons.Rounded.Build,
        "handyman" to Icons.Rounded.Handyman,
        "payments" to Icons.Rounded.Payments,
        "work" to Icons.Rounded.Work,
        "laptop_mac" to Icons.Rounded.LaptopMac,
        "storefront" to Icons.Rounded.Storefront,
        "trending_up" to Icons.AutoMirrored.Rounded.TrendingUp,
        "savings" to Icons.Rounded.Savings,
        "account_balance" to Icons.Rounded.AccountBalance,
        "account_balance_wallet" to Icons.Rounded.AccountBalanceWallet,
        "credit_card" to Icons.Rounded.CreditCard,
        "card_giftcard" to Icons.Rounded.CardGiftcard,
        "redeem" to Icons.Rounded.Redeem,
        "volunteer_activism" to Icons.Rounded.VolunteerActivism,
        "more_horiz" to Icons.Rounded.MoreHoriz
    )

    val colorPresets: List<Long> = listOf(
        0xFFF43F5E, // Rose
        0xFFEF4444, // Red
        0xFFF97316, // Orange
        0xFFF59E0B, // Amber
        0xFFEAB308, // Yellow
        0xFF84CC16, // Lime
        0xFF22C55E, // Green
        0xFF10B981, // Emerald
        0xFF14B8A6, // Teal
        0xFF06B6D4, // Cyan
        0xFF0EA5E9, // Sky
        0xFF3B82F6, // Blue
        0xFF6366F1, // Indigo
        0xFF8B5CF6, // Violet
        0xFFA855F7, // Purple
        0xFFD946EF, // Fuchsia
        0xFFEC4899, // Pink
        0xFFB45309, // Brown-Amber
        0xFF0F766E, // Deep Teal
        0xFF1D4ED8, // Royal Blue
        0xFF475569, // Deep Slate
        0xFF64748B  // Cool Slate
    )

    fun resolveIcon(key: String): ImageVector =
        iconOptions.firstOrNull { it.first == key }?.second ?: Icons.Rounded.Category
}
