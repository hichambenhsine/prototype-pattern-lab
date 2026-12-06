package org.glsid.prototypelab.model;

import java.util.Objects;

/**
 * Shared validation helpers for the template model.
 */
final class ModelValidation {

    private ModelValidation() {
    }

    static String requireText(String value, String field) {
        Objects.requireNonNull(value, field + " must not be null");
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return trimmed;
    }
}
