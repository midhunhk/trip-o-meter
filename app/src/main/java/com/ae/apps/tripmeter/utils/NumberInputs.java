package com.ae.apps.tripmeter.utils;

/**
 * Parses numbers typed into text fields without throwing.
 */
public final class NumberInputs {

    private NumberInputs() {
    }

    /**
     * Parses a decimal number typed by the user. A comma is accepted as the decimal separator.
     *
     * @param text the text from an input field, may be null
     * @return the number, or null if the text is empty or is not a finite number (for example
     * "." or "-")
     */
    public static Float parseDecimal(CharSequence text) {
        if (null == text) {
            return null;
        }
        String value = text.toString().trim().replace(',', '.');
        if (value.isEmpty()) {
            return null;
        }
        try {
            float number = Float.parseFloat(value);
            return Float.isNaN(number) || Float.isInfinite(number) ? null : number;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
