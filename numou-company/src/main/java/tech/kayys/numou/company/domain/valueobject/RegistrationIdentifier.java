package tech.kayys.numou.company.domain.valueobject;

import tech.kayys.numou.foundation.domain.valueobject.ValueObject;

import java.util.Locale;
import java.util.Objects;

/**
 * Jurisdiction-scoped identifier issued to a legal entity by a registry or authority.
 * The scheme is intentionally extensible because registration systems differ by jurisdiction.
 */
public record RegistrationIdentifier(
        String scheme,
        String value,
        String issuingJurisdiction
) implements ValueObject {

    public RegistrationIdentifier {
        scheme = requireText(scheme, "scheme").toUpperCase(Locale.ROOT);
        value = requireText(value, "value");
        issuingJurisdiction = requireJurisdiction(issuingJurisdiction);
    }

    private static String requireText(String value, String field) {
        Objects.requireNonNull(value, field + " cannot be null");
        String normalized = value.trim();
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException(field + " cannot be blank");
        }
        return normalized;
    }

    private static String requireJurisdiction(String value) {
        String normalized = requireText(value, "issuingJurisdiction").toUpperCase(Locale.ROOT);
        if (!normalized.matches("[A-Z]{2}")) {
            throw new IllegalArgumentException("issuingJurisdiction must be an ISO 3166-1 alpha-2 code");
        }
        return normalized;
    }
}
