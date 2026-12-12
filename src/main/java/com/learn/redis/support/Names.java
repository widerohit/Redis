package com.learn.redis.support;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public final class Names {

    private Names() {
    }

    /** Key fragments we accept. Keeps Redis keys readable in the lab. */
    public static String safe(String raw) {
        if (raw == null || !raw.matches("[A-Za-z0-9_-]{1,40}")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Use 1-40 characters: letters, digits, underscore, or hyphen."
            );
        }
        return raw;
    }

    public static String text(String raw, int max, String label) {
        if (raw == null || raw.isBlank() || raw.length() > max) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    label + " is required and must be at most " + max + " characters."
            );
        }
        return raw.trim();
    }

    public static String quote(String value) {
        return "\"" + value.replace("\"", "'") + "\"";
    }

    public static void labKey(String key) {
        if (key == null || key.length() > 160 || key.chars().anyMatch(Character::isWhitespace)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "That key cannot be opened from the lab.");
        }
        if (!(key.startsWith("lab:") || key.startsWith("products::"))) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "This lab only opens keys that start with lab: or products::. FLUSHDB is intentionally not exposed."
            );
        }
    }
}
