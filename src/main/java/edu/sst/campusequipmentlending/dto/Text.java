package edu.sst.campusequipmentlending.dto;

import java.util.List;

/** Trims input inside the DTOs, so length rules apply to the trimmed value. */
final class Text {

    private Text() {
    }

    static String strip(String value) {
        return value == null ? null : value.strip();
    }

    static List<String> strip(List<String> values) {
        return values == null ? null : values.stream().map(Text::strip).toList();
    }
}
