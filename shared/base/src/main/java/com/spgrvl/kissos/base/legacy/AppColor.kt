package com.spgrvl.kissos.base.legacy

/** The color of the buttons, the links and the cards, as the user picks it. */
enum class AppColor(val key: String) {
    Purple("purple"),
    Lavender("lavender"),
    Blue("blue"),
    Raspberry("raspberry");

    companion object {
        fun of(key: String?): AppColor = entries.firstOrNull { it.key == key } ?: Purple
    }
}
