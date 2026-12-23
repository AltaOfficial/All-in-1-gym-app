package com.strive.app.search;

import java.util.List;

/** Turns a scanned code into the 14-digit form the catalog stores. Mirrors scripts/build_food_catalog.py. */
public final class Barcodes {

    private Barcodes() {
    }

    /** Barcodes to look up, best guess first. Empty when the code cannot be a product barcode. */
    public static List<String> candidates(String scanned) {
        String code = scanned.strip();
        if (!code.matches("[0-9]{8}|[0-9]{12,14}")) {
            return List.of();
        }
        String padded = pad(code);
        if (code.length() != 8 || code.charAt(0) != '0') {
            return List.of(padded);
        }

        // Eight digits can be a shortened UPC-A (UPC-E) or a complete EAN-8
        String expanded = pad(expandUpcE(code));
        if (!hasValidCheckDigit(expanded)) {
            return List.of(padded);
        }
        boolean likelyEan8 = hasValidCheckDigit(padded) && (code.charAt(1) == '0' || code.charAt(6) > '4');
        return likelyEan8 ? List.of(padded, expanded) : List.of(expanded, padded);
    }

    private static String expandUpcE(String code) {
        String system = code.substring(0, 1);
        String digits = code.substring(1, 7);
        char last = code.charAt(6);
        String body = switch (last) {
            case '0', '1', '2' -> digits.substring(0, 2) + last + "0000" + digits.substring(2, 5);
            case '3' -> digits.substring(0, 3) + "00000" + digits.substring(3, 5);
            case '4' -> digits.substring(0, 4) + "00000" + digits.charAt(4);
            default -> digits.substring(0, 5) + "0000" + last;
        };
        return system + body + code.charAt(7);
    }

    private static boolean hasValidCheckDigit(String padded) {
        int sum = 0;
        for (int i = 0; i < 14; i++) {
            sum += (padded.charAt(i) - '0') * (i % 2 == 0 ? 3 : 1);
        }
        return sum % 10 == 0;
    }

    private static String pad(String code) {
        return "0".repeat(14 - code.length()) + code;
    }
}
