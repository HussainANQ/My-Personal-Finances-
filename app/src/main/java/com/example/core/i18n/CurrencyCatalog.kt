package com.example.core.i18n

import androidx.compose.runtime.Immutable
import com.example.core.data.local.entity.AppLanguage

/**
 * Represents an official ISO 4217 world currency with flag emoji, symbol, ISO code,
 * and bilingual English/Arabic display names.
 *
 * 1. Input Data: ISO 4217 code lookup or full catalog enumeration.
 * 2. Processing & Transformation: Stored in an alphabetically sorted catalog (`sortedBy { it.iso }`)
 *    and filtered by search query in the Currency Picker UI.
 * 3. Output & Flow Destination: Used by [LocaleNumberFormatter], [SettingsScreen], and transaction
 *    entry forms (supporting both primary and secondary currencies).
 * 4. End-to-End Data Flow: Settings Currency Picker -> UserPreferencesRepository -> DataStore
 *    -> ViewModels -> LocaleNumberFormatter -> Compose UI.
 */
@Immutable
data class CurrencyInfo(
    val iso: String,
    val symbol: String,
    val flag: String,
    val nameEn: String,
    val nameAr: String
) {
    fun localizedName(language: AppLanguage): String =
        if (language == AppLanguage.ARABIC) nameAr else nameEn
}

object CurrencyCatalog {

    /**
     * Comprehensive alphabetically sorted (by ISO code) list of world currencies with flag,
     * symbol, ISO 4217 code, and English/Arabic names.
     */
    val allCurrencies: List<CurrencyInfo> = listOf(
        CurrencyInfo("AED", "د.إ", "🇦🇪", "UAE Dirham", "درهم إماراتي"),
        CurrencyInfo("AFN", "؋", "🇦🇫", "Afghan Afghani", "أفغاني"),
        CurrencyInfo("ALL", "L", "🇦🇱", "Albanian Lek", "ليك ألباني"),
        CurrencyInfo("AMD", "֏", "🇦🇲", "Armenian Dram", "درام أرميني"),
        CurrencyInfo("ANG", "ƒ", "🇨🇼", "Netherlands Antillean Guilder", "غيلدر أنتيلي"),
        CurrencyInfo("AOA", "Kz", "🇦🇴", "Angolan Kwanza", "كوانزا أنغولي"),
        CurrencyInfo("ARS", "$", "🇦🇷", "Argentine Peso", "بيزو أرجنتيني"),
        CurrencyInfo("AUD", "A$", "🇦🇺", "Australian Dollar", "دولار أسترالي"),
        CurrencyInfo("AWG", "ƒ", "🇦🇼", "Aruban Florin", "فلورين أروبي"),
        CurrencyInfo("AZN", "₼", "🇦🇿", "Azerbaijani Manat", "مانات أذربيجاني"),
        CurrencyInfo("BAM", "KM", "🇧🇦", "Bosnia-Herzegovina Mark", "مارك بوسني"),
        CurrencyInfo("BBD", "Bds$", "🇧🇧", "Barbadian Dollar", "دولار بربادوسي"),
        CurrencyInfo("BDT", "৳", "🇧🇩", "Bangladeshi Taka", "تاكا بنغلاديشي"),
        CurrencyInfo("BGN", "лв", "🇧🇬", "Bulgarian Lev", "ليف بلغاري"),
        CurrencyInfo("BHD", ".د.ب", "🇧🇭", "Bahraini Dinar", "دينار بحريني"),
        CurrencyInfo("BIF", "FBu", "🇧🇮", "Burundian Franc", "فرنك بوروندي"),
        CurrencyInfo("BMD", "$", "🇧🇲", "Bermudian Dollar", "دولار برمودي"),
        CurrencyInfo("BND", "B$", "🇧🇳", "Brunei Dollar", "دولار بروناي"),
        CurrencyInfo("BOB", "Bs.", "🇧🇴", "Bolivian Boliviano", "بوليفيانو"),
        CurrencyInfo("BRL", "R$", "🇧🇷", "Brazilian Real", "ريال برازيلي"),
        CurrencyInfo("BSD", "B$", "🇧🇸", "Bahamian Dollar", "دولار بهامي"),
        CurrencyInfo("BTN", "Nu.", "🇧🇹", "Bhutanese Ngultrum", "نغولترم بوتاني"),
        CurrencyInfo("BWP", "P", "🇧🇼", "Botswanan Pula", "بولا بوتسواني"),
        CurrencyInfo("BYN", "Br", "🇧🇾", "Belarusian Ruble", "روبل بيلاروسي"),
        CurrencyInfo("BZD", "BZ$", "🇧🇿", "Belize Dollar", "دولار بليزي"),
        CurrencyInfo("CAD", "CA$", "🇨🇦", "Canadian Dollar", "دولار كندي"),
        CurrencyInfo("CDF", "FC", "🇨🇩", "Congolese Franc", "فرنك كونغولي"),
        CurrencyInfo("CHF", "CHF", "🇨🇭", "Swiss Franc", "فرنك سويسري"),
        CurrencyInfo("CLP", "CLP$", "🇨🇱", "Chilean Peso", "بيزو تشيلي"),
        CurrencyInfo("CNY", "¥", "🇨🇳", "Chinese Yuan", "يوان صيني"),
        CurrencyInfo("COP", "COL$", "🇨🇴", "Colombian Peso", "بيزو كولومبي"),
        CurrencyInfo("CRC", "₡", "🇨🇷", "Costa Rican Colón", "كولون كوستاريكي"),
        CurrencyInfo("CUP", "$", "🇨🇺", "Cuban Peso", "بيزو كوبي"),
        CurrencyInfo("CVE", "$", "🇨🇻", "Cape Verdean Escudo", "إسكودو الرأس الأخضر"),
        CurrencyInfo("CZK", "Kč", "🇨🇿", "Czech Koruna", "كرونة تشيكية"),
        CurrencyInfo("DJF", "Fdj", "🇩🇯", "Djiboutian Franc", "فرنك جيبوتي"),
        CurrencyInfo("DKK", "kr", "🇩🇰", "Danish Krone", "كرونة دنماركية"),
        CurrencyInfo("DOP", "RD$", "🇩🇴", "Dominican Peso", "بيزو دومينيكاني"),
        CurrencyInfo("DZD", "د.ج", "🇩🇿", "Algerian Dinar", "دينار جزائري"),
        CurrencyInfo("EGP", "ج.م", "🇪🇬", "Egyptian Pound", "جنيه مصري"),
        CurrencyInfo("ERN", "Nfk", "🇪🇷", "Eritrean Nakfa", "ناكفا إريتري"),
        CurrencyInfo("ETB", "Br", "🇪🇹", "Ethiopian Birr", "بير إثيوبي"),
        CurrencyInfo("EUR", "€", "🇪🇺", "Euro", "يورو"),
        CurrencyInfo("FJD", "FJ$", "🇫🇯", "Fijian Dollar", "دولار فيجي"),
        CurrencyInfo("FKP", "£", "🇫🇰", "Falkland Islands Pound", "جنيه فوكلاند"),
        CurrencyInfo("GBP", "£", "🇬🇧", "British Pound", "جنيه إسترليني"),
        CurrencyInfo("GEL", "₾", "🇬🇪", "Georgian Lari", "لاري جورجي"),
        CurrencyInfo("GHS", "₵", "🇬🇭", "Ghanaian Cedi", "سيدي غاني"),
        CurrencyInfo("GIP", "£", "🇬🇮", "Gibraltar Pound", "جنيه جبل طارق"),
        CurrencyInfo("GMD", "D", "🇬🇲", "Gambian Dalasi", "دالاسي غامبي"),
        CurrencyInfo("GNF", "FG", "🇬🇳", "Guinean Franc", "فرنك غيني"),
        CurrencyInfo("GTQ", "Q", "🇬🇹", "Guatemalan Quetzal", "كيتزال غواتيمالي"),
        CurrencyInfo("GYD", "G$", "🇬🇾", "Guyanaese Dollar", "دولار غياني"),
        CurrencyInfo("HKD", "HK$", "🇭🇰", "Hong Kong Dollar", "دولار هونغ كونغ"),
        CurrencyInfo("HNL", "L", "🇭🇳", "Honduran Lempira", "ليمبيرا هندوراسي"),
        CurrencyInfo("HTG", "G", "🇭🇹", "Haitian Gourde", "غورد هايتي"),
        CurrencyInfo("HUF", "Ft", "🇭🇺", "Hungarian Forint", "فورنت مجري"),
        CurrencyInfo("IDR", "Rp", "🇮🇩", "Indonesian Rupiah", "روبية إندونيسية"),
        CurrencyInfo("ILS", "₪", "🇵🇸", "New Shekel", "شيكل"),
        CurrencyInfo("INR", "₹", "🇮🇳", "Indian Rupee", "روبية هندية"),
        CurrencyInfo("IQD", "ع.د", "🇮🇶", "Iraqi Dinar", "دينار عراقي"),
        CurrencyInfo("IRR", "﷼", "🇮🇷", "Iranian Rial", "ريال إيراني"),
        CurrencyInfo("ISK", "kr", "🇮🇸", "Icelandic Króna", "كرونة آيسلندية"),
        CurrencyInfo("JMD", "J$", "🇯🇲", "Jamaican Dollar", "دولار جامايكي"),
        CurrencyInfo("JOD", "د.أ", "🇯🇴", "Jordanian Dinar", "دينار أردني"),
        CurrencyInfo("JPY", "¥", "🇯🇵", "Japanese Yen", "ين ياباني"),
        CurrencyInfo("KES", "KSh", "🇰🇪", "Kenyan Shilling", "شلن كيني"),
        CurrencyInfo("KGS", "с", "🇰🇬", "Kyrgystani Som", "سوم قيرغيزي"),
        CurrencyInfo("KHR", "៛", "🇰🇭", "Cambodian Riel", "ريال كمبودي"),
        CurrencyInfo("KMF", "CF", "🇰🇲", "Comorian Franc", "فرنك قمري"),
        CurrencyInfo("KRW", "₩", "🇰🇷", "South Korean Won", "وون كوري جنوبي"),
        CurrencyInfo("KWD", "د.ك", "🇰🇼", "Kuwaiti Dinar", "دينار كويتي"),
        CurrencyInfo("KYD", "CI$", "🇰🇾", "Cayman Islands Dollar", "دولار جزر كايمان"),
        CurrencyInfo("KZT", "₸", "🇰🇿", "Kazakhstani Tenge", "تينغ كازاخستاني"),
        CurrencyInfo("LAK", "₭", "🇱🇦", "Laotian Kip", "كيب لاوسي"),
        CurrencyInfo("LBP", "ل.ل", "🇱🇧", "Lebanese Pound", "ليرة لبنانية"),
        CurrencyInfo("LKR", "Rs", "🇱🇰", "Sri Lankan Rupee", "روبية سريلانكية"),
        CurrencyInfo("LRD", "L$", "🇱🇷", "Liberian Dollar", "دولار ليبيري"),
        CurrencyInfo("LSL", "L", "🇱🇸", "Lesotho Loti", "لوتي ليسوتو"),
        CurrencyInfo("LYD", "ل.د", "🇱🇾", "Libyan Dinar", "دينار ليبي"),
        CurrencyInfo("MAD", "د.م.", "🇲🇦", "Moroccan Dirham", "درهم مغربي"),
        CurrencyInfo("MDL", "L", "🇲🇩", "Moldovan Leu", "ليو مولدوفي"),
        CurrencyInfo("MGA", "Ar", "🇲🇬", "Malagasy Ariary", "أرياري مدغشقري"),
        CurrencyInfo("MKD", "ден", "🇲🇰", "Macedonian Denar", "دينار مقدوني"),
        CurrencyInfo("MMK", "K", "🇲🇲", "Myanmar Kyat", "كيات ميانماري"),
        CurrencyInfo("MNT", "₮", "🇲🇳", "Mongolian Tugrik", "توغروغ منغولي"),
        CurrencyInfo("MOP", "MOP$", "🇲🇴", "Macanese Pataca", "باتاكا ماكاوية"),
        CurrencyInfo("MRU", "UM", "🇲🇷", "Mauritanian Ouguiya", "أوقية موريتانية"),
        CurrencyInfo("MUR", "₨", "🇲🇺", "Mauritian Rupee", "روبية موريشيوسية"),
        CurrencyInfo("MVR", "Rf", "🇲🇻", "Maldivian Rufiyaa", "روفيا مالديفية"),
        CurrencyInfo("MWK", "MK", "🇲🇼", "Malawian Kwacha", "كواشا ملاوية"),
        CurrencyInfo("MXN", "MX$", "🇲🇽", "Mexican Peso", "بيزو مكسيكي"),
        CurrencyInfo("MYR", "RM", "🇲🇾", "Malaysian Ringgit", "رينغيت ماليزي"),
        CurrencyInfo("MZN", "MT", "🇲🇿", "Mozambican Metical", "ميتيكال موزمبيقي"),
        CurrencyInfo("NAD", "N$", "🇳🇦", "Namibian Dollar", "دولار ناميبي"),
        CurrencyInfo("NGN", "₦", "🇳🇬", "Nigerian Naira", "نيرة نيجيرية"),
        CurrencyInfo("NIO", "C$", "🇳🇮", "Nicaraguan Córdoba", "قرطبة نيكاراغوا"),
        CurrencyInfo("NOK", "kr", "🇳🇴", "Norwegian Krone", "كرونة نرويجية"),
        CurrencyInfo("NPR", "₨", "🇳🇵", "Nepalese Rupee", "روبية نيبالية"),
        CurrencyInfo("NZD", "NZ$", "🇳🇿", "New Zealand Dollar", "دولار نيوزيلندي"),
        CurrencyInfo("OMR", "ر.ع.", "🇴🇲", "Omani Rial", "ريال عماني"),
        CurrencyInfo("PAB", "B/.", "🇵🇦", "Panamanian Balboa", "بالبوا بنمي"),
        CurrencyInfo("PEN", "S/", "🇵🇪", "Peruvian Sol", "سول بيروفي"),
        CurrencyInfo("PGK", "K", "🇵🇬", "Papua New Guinean Kina", "كينا بابوا غينيا الجديدة"),
        CurrencyInfo("PHP", "₱", "🇵🇭", "Philippine Peso", "بيزو فلبيني"),
        CurrencyInfo("PKR", "₨", "🇵🇰", "Pakistani Rupee", "روبية باكستانية"),
        CurrencyInfo("PLN", "zł", "🇵🇱", "Polish Złoty", "زلوتي بولندي"),
        CurrencyInfo("PYG", "₲", "🇵🇾", "Paraguayan Guarani", "غواراني باراغواي"),
        CurrencyInfo("QAR", "ر.ق", "🇶🇦", "Qatari Riyal", "ريال قطري"),
        CurrencyInfo("RON", "lei", "🇷🇴", "Romanian Leu", "ليو روماني"),
        CurrencyInfo("RSD", "дин.", "🇷🇸", "Serbian Dinar", "دينار صربي"),
        CurrencyInfo("RUB", "₽", "🇷🇺", "Russian Ruble", "روبل روسي"),
        CurrencyInfo("RWF", "FRw", "🇷🇼", "Rwandan Franc", "فرنك رواندي"),
        CurrencyInfo("SAR", "\u20C1", "🇸🇦", "Saudi Riyal", "ريال سعودي"),
        CurrencyInfo("SBD", "SI$", "🇸🇧", "Solomon Islands Dollar", "دولار جزر سليمان"),
        CurrencyInfo("SCR", "₨", "🇸🇨", "Seychellois Rupee", "روبية سيشيلية"),
        CurrencyInfo("SDG", "ج.س.", "🇸🇩", "Sudanese Pound", "جنيه سوداني"),
        CurrencyInfo("SEK", "kr", "🇸🇪", "Swedish Krona", "كرونة سويدية"),
        CurrencyInfo("SGD", "S$", "🇸🇬", "Singapore Dollar", "دولار سنغافوري"),
        CurrencyInfo("SHP", "£", "🇸🇭", "Saint Helena Pound", "جنيه سانت هيلانة"),
        CurrencyInfo("SLE", "Le", "🇸🇱", "Sierra Leonean Leone", "ليون سيراليوني"),
        CurrencyInfo("SOS", "Sh", "🇸🇴", "Somali Shilling", "شلن صومالي"),
        CurrencyInfo("SRD", "$", "🇸🇷", "Surinamese Dollar", "دولار سورينامي"),
        CurrencyInfo("SSP", "£", "🇸🇸", "South Sudanese Pound", "جنيه جنوب سوداني"),
        CurrencyInfo("STN", "Db", "🇸🇹", "São Tomé Dobra", "دوبرا ساو تومي"),
        CurrencyInfo("SYP", "£S", "🇸🇾", "Syrian Pound", "ليرة سورية"),
        CurrencyInfo("SZL", "E", "🇸🇿", "Swazi Lilangeni", "ليلانغيني سوازيلندي"),
        CurrencyInfo("THB", "฿", "🇹🇭", "Thai Baht", "بات تايلاندي"),
        CurrencyInfo("TJS", "ЅМ", "🇹🇯", "Tajikistani Somoni", "سوموني طاجيكي"),
        CurrencyInfo("TMT", "m", "🇹🇲", "Turkmenistani Manat", "مانات تركمانستاني"),
        CurrencyInfo("TND", "د.ت", "🇹🇳", "Tunisian Dinar", "دينار تونسي"),
        CurrencyInfo("TOP", "T$", "🇹🇴", "Tongan Paʻanga", "بانغا تونغي"),
        CurrencyInfo("TRY", "₺", "🇹🇷", "Turkish Lira", "ليرة تركية"),
        CurrencyInfo("TTD", "TT$", "🇹🇹", "Trinidad & Tobago Dollar", "دولار ترينيداد وتوباغو"),
        CurrencyInfo("TWD", "NT$", "🇹🇼", "New Taiwan Dollar", "دولار تايواني"),
        CurrencyInfo("TZS", "TSh", "🇹🇿", "Tanzanian Shilling", "شلن تنزاني"),
        CurrencyInfo("UAH", "₴", "🇺🇦", "Ukrainian Hryvnia", "هريفنيا أوكرانية"),
        CurrencyInfo("UGX", "USh", "🇺🇬", "Ugandan Shilling", "شلن أوغندي"),
        CurrencyInfo("USD", "$", "🇺🇸", "US Dollar", "دولار أمريكي"),
        CurrencyInfo("UYU", "\$U", "🇺🇾", "Uruguayan Peso", "بيزو أوروغواي"),
        CurrencyInfo("UZS", "so'm", "🇺🇿", "Uzbekistani Som", "سوم أوزبكستاني"),
        CurrencyInfo("VES", "Bs.S", "🇻🇪", "Venezuelan Bolívar", "بوليفار فنزويلي"),
        CurrencyInfo("VND", "₫", "🇻🇳", "Vietnamese Dong", "دونغ فيتنامي"),
        CurrencyInfo("VUV", "VT", "🇻🇺", "Vanuatu Vatu", "فاتو فانواتي"),
        CurrencyInfo("WST", "WS$", "🇼🇸", "Samoan Tala", "تالا ساموي"),
        CurrencyInfo("XAF", "FCFA", "🇨🇲", "Central African CFA Franc", "فرنك وسط أفريقي"),
        CurrencyInfo("XCD", "EC$", "🇦🇬", "East Caribbean Dollar", "دولار شرق الكاريبي"),
        CurrencyInfo("XOF", "CFA", "🇸🇳", "West African CFA Franc", "فرنك غرب أفريقي"),
        CurrencyInfo("XPF", "₣", "🇵🇫", "CFP Franc", "فرنك سي إف بي"),
        CurrencyInfo("YER", "﷼", "🇾🇪", "Yemeni Rial", "ريال يمني"),
        CurrencyInfo("ZAR", "R", "🇿🇦", "South African Rand", "راند جنوب أفريقي"),
        CurrencyInfo("ZMW", "ZK", "🇿🇲", "Zambian Kwacha", "كواشا زامبي"),
        CurrencyInfo("ZWL", "Z$", "🇿🇼", "Zimbabwean Dollar", "دولار زيمبابوي")
    ).sortedBy { it.iso }

    private val byIso: Map<String, CurrencyInfo> = allCurrencies.associateBy { it.iso }

    fun findByIso(iso: String): CurrencyInfo {
        val normalized = iso.trim().uppercase()
        return byIso[normalized] ?: CurrencyInfo(
            iso = normalized.ifBlank { "—" },
            symbol = normalized.ifBlank { "—" },
            flag = "🌐",
            nameEn = normalized.ifBlank { "Unselected" },
            nameAr = normalized.ifBlank { "غير محدد" }
        )
    }

    fun search(query: String): List<CurrencyInfo> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return allCurrencies
        return allCurrencies.filter {
            it.iso.lowercase().contains(q) ||
                it.nameEn.lowercase().contains(q) ||
                it.nameAr.contains(q) ||
                it.symbol.lowercase().contains(q)
        }
    }
}
