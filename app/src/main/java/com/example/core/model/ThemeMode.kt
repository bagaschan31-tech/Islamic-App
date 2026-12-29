package com.example.core.model

enum class ThemeMode(val storageValue: String) {
    LIGHT("light"),
    DARK("dark"),
    SYSTEM("system");

    companion object {
        fun fromStorage(value: String?): ThemeMode =
            entries.firstOrNull { it.storageValue == value } ?: SYSTEM
    }
}

enum class ThemePresetId(
    val storageValue: String,
    val displayName: String,
    val subtitle: String,
    val prefersDarkByNature: Boolean = false
) {
    SAGE_GREEN(
        storageValue = "sage_green",
        displayName = "Sage Green",
        subtitle = "Ivory hangat & hijau sage menenangkan"
    ),
    LAVENDER_DREAM(
        storageValue = "lavender_dream",
        displayName = "Lavender Dream",
        subtitle = "Pastel lavender lembut & plum elegan"
    ),
    OCEAN_BLUE(
        storageValue = "ocean_blue",
        displayName = "Ocean Blue",
        subtitle = "Biru samudra jernih & aqua sejuk"
    ),
    ROSE_BLUSH(
        storageValue = "rose_blush",
        displayName = "Rose Blush",
        subtitle = "Kelopak mawar halus & emas lembut"
    ),
    WARM_CREAM(
        storageValue = "warm_cream",
        displayName = "Warm Cream",
        subtitle = "Krem pasir hangat & perunggu klasik"
    ),
    MINT_FRESH(
        storageValue = "mint_fresh",
        displayName = "Mint Fresh",
        subtitle = "Mint segar cerah & teal modern"
    ),
    MIDNIGHT_EMERALD(
        storageValue = "midnight_emerald",
        displayName = "Midnight Emerald",
        subtitle = "Zamrud malam mewah & aksen emas",
        prefersDarkByNature = true
    ),
    GRAPHITE_DARK(
        storageValue = "graphite_dark",
        displayName = "Graphite Dark",
        subtitle = "Grafit minimalis modern kontras tinggi",
        prefersDarkByNature = true
    ),
    CUSTOM(
        storageValue = "custom",
        displayName = "Tema Kustom",
        subtitle = "Kombinasi warna pilihan Anda sendiri"
    );

    companion object {
        val selectablePresets: List<ThemePresetId> = entries.filter { it != CUSTOM }

        fun fromStorage(value: String?): ThemePresetId =
            entries.firstOrNull { it.storageValue == value } ?: SAGE_GREEN
    }
}

data class SavedCustomThemeSlot(
    val name: String = "Tema Kustom Saya",
    val primaryHex: String = "#365E52",
    val backgroundHex: String = "#F7F5F0"
)

data class ThemeStudioConfig(
    val activePreset: ThemePresetId = ThemePresetId.SAGE_GREEN,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val customPrimaryHex: String? = null,
    val customBackgroundHex: String? = null,
    val useCustomColors: Boolean = false,
    val reduceMotion: Boolean = false,
    val savedCustomSlot: SavedCustomThemeSlot? = null
)
