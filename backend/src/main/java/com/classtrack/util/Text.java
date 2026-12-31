package com.classtrack.util;

public final class Text {

    private Text() {
    }

    /** Trims input. An empty value is stored as NULL, so unique columns allow many blanks. */
    public static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
