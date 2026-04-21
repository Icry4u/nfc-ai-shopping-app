package com.nfcai.shopping.util;

import android.nfc.Tag;

/**
 * Helper class for NFC tag operations.
 * Converts raw NFC tag byte data to hex string for database lookup.
 */
public class NfcHelper {

    /**
     * Convert byte array to uppercase hex string.
     * Example: {0x04, 0xA1, 0xB2} → "04A1B2"
     */
    public static String bytesToHex(byte[] bytes) {
        if (bytes == null) return "";
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02X", b));
        }
        return sb.toString();
    }

    /**
     * Extract hex tag ID from an NFC Tag object.
     */
    public static String getTagId(Tag tag) {
        if (tag == null) return null;
        byte[] id = tag.getId();
        if (id == null || id.length == 0) return null;
        return bytesToHex(id);
    }
}
