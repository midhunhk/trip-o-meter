package com.ae.apps.tripmeter.utils

/** Parses numbers typed into text fields without throwing. */
object NumberInputs {

    /**
     * Parses a decimal number typed by the user. A comma is accepted as the decimal separator.
     *
     * @return the number, or null if the text is empty or is not a finite number (for example
     * "." or "-")
     */
    fun parseDecimal(text: CharSequence?): Double? {
        val value = text?.toString()?.trim()?.replace(',', '.')
        if (value.isNullOrEmpty()) return null
        return value.toDoubleOrNull()?.takeIf { it.isFinite() }
    }
}
