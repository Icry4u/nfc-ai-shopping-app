package com.nfcai.shopping.util;

/**
 * Utility to strip Arabic diacritical marks (tashkeel/harakat)
 * for clean UI display while keeping them for TTS pronunciation.
 */
public class TashkeelHelper {

    // Arabic diacritics Unicode range: fathatan(064B) through hamza-below(0655) + superscript-alef(0670)
    private static final String TASHKEEL_REGEX = "[\u064B-\u0655\u0670]";

    public static String strip(String text) {
        if (text == null) return null;
        return text.replaceAll(TASHKEEL_REGEX, "");
    }
}
