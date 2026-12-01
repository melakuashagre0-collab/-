package com.example.ui.theme

enum class ThemeMode(
    val title: String,
    val amharicTitle: String,
    val icon: String
) {
    SYSTEM("System Default", "የስልኩ ምርጫ (Auto)", "🌓"),
    LIGHT("Light Mode", "የብርሃን ሞድ (Light)", "🌕"),
    DARK("Dark Mode", "የጨለማ ሞድ (Dark)", "🌑")
}
