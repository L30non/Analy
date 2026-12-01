package com.analy.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** created_at columns are TEXT; store them in SQLite's own "YYYY-MM-DD HH:MM:SS" format. */
final class Timestamps {
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private Timestamps() {
    }

    static String now() {
        return LocalDateTime.now().format(FORMAT);
    }
}
