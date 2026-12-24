package edu.sst.volunteershifthub.service.impl;

import edu.sst.volunteershifthub.exception.BadRequestException;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

final class ValidationUtils {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private ValidationUtils() {}

    static String requireNonBlank(String value, String fieldName, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException(fieldName + " must not be blank");
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new BadRequestException(fieldName + " must not exceed " + maxLength + " characters");
        }
        return trimmed;
    }

    static String requireValidEmail(String value) {
        String trimmed = requireNonBlank(value, "email", 255);
        if (!EMAIL_PATTERN.matcher(trimmed).matches()) {
            throw new BadRequestException("email must be a valid email address");
        }
        return trimmed;
    }

    static List<String> normalizeTags(List<String> tags, String fieldName) {
        List<String> result = new ArrayList<>();
        if (tags == null) {
            return result;
        }
        Set<String> seen = new HashSet<>();
        for (String tag : tags) {
            if (tag == null || tag.isBlank()) {
                throw new BadRequestException(fieldName + " must not contain blank or null entries");
            }
            String trimmed = tag.trim();
            if (trimmed.length() > 255) {
                throw new BadRequestException("Each entry in " + fieldName + " must not exceed 255 characters");
            }
            String key = trimmed.toLowerCase(Locale.ROOT);
            if (seen.add(key)) {
                result.add(trimmed);
            }
        }
        return result;
    }
}
