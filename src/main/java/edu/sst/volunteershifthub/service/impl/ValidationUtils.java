package edu.sst.volunteershifthub.service.impl;

import edu.sst.volunteershifthub.exception.InvalidRequestException;
import edu.sst.volunteershifthub.validation.TrimmedEmailValidator;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

final class ValidationUtils {

    static final int MAX_TAGS = 10;
    static final int MIN_TAG_LENGTH = 1;
    static final int MAX_TAG_LENGTH = 40;
    static final int MIN_NAME_LENGTH = 2;
    static final int MAX_NAME_LENGTH = 100;
    static final int MIN_DESCRIPTION_LENGTH = 5;
    static final int MAX_DESCRIPTION_LENGTH = 1000;
    static final int MAX_EMAIL_LENGTH = 254;
    static final int MAX_PAGE_SIZE = 100;

    private ValidationUtils() {}

    static String requireTrimmedLength(String value, String fieldName, int minLength, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new InvalidRequestException(fieldName + " must not be blank");
        }
        String trimmed = value.trim();
        if (trimmed.length() < minLength || trimmed.length() > maxLength) {
            throw new InvalidRequestException(
                    fieldName + " must be between " + minLength + " and " + maxLength + " characters after trimming"
            );
        }
        return trimmed;
    }

    static String requireValidEmail(String value) {
        String trimmed = requireTrimmedLength(value, "email", 1, MAX_EMAIL_LENGTH);
        if (!TrimmedEmailValidator.EMAIL_PATTERN.matcher(trimmed).matches()) {
            throw new InvalidRequestException("email must be a valid email address");
        }
        return trimmed;
    }

    static List<String> normalizeTags(List<String> tags, String fieldName) {
        if (tags == null) {
            throw new InvalidRequestException(fieldName + " must not be null");
        }
        if (tags.size() > MAX_TAGS) {
            throw new InvalidRequestException(fieldName + " must contain between 0 and " + MAX_TAGS + " tags");
        }
        List<String> result = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (String tag : tags) {
            if (tag == null || tag.isBlank()) {
                throw new InvalidRequestException(fieldName + " must not contain blank or null entries");
            }
            String trimmed = tag.trim();
            if (trimmed.length() < MIN_TAG_LENGTH || trimmed.length() > MAX_TAG_LENGTH) {
                throw new InvalidRequestException(
                        "Each entry in " + fieldName + " must be between "
                                + MIN_TAG_LENGTH + " and " + MAX_TAG_LENGTH + " characters after trimming"
                );
            }
            String key = trimmed.toLowerCase(Locale.ROOT);
            if (seen.add(key)) {
                result.add(trimmed);
            }
        }
        return result;
    }

    static Long requirePositiveId(Long id, String fieldName) {
        if (id == null || id <= 0) {
            throw new InvalidRequestException(fieldName + " must be a positive integer");
        }
        return id;
    }

    static Pageable buildPageable(int page, int size) {
        if (page < 0) {
            throw new InvalidRequestException("page must be greater than or equal to 0");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new InvalidRequestException("size must be between 1 and " + MAX_PAGE_SIZE);
        }
        return PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"));
    }
}
