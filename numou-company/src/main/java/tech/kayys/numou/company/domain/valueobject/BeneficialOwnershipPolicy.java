package tech.kayys.numou.company.domain.valueobject;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;

/**
 * Explicit jurisdiction policy for an ownership-based beneficial-owner screen.
 * No global threshold is supplied by the domain.
 */
public record BeneficialOwnershipPolicy(
        String jurisdictionCode,
        String policyCode,
        String policyVersion,
        BigDecimal ownershipThresholdPercentage,
        Instant effectiveFrom,
        Instant effectiveUntil
) implements Serializable {

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    public BeneficialOwnershipPolicy {
        jurisdictionCode = requireCode(jurisdictionCode, "jurisdictionCode");
        policyCode = requireCode(policyCode, "policyCode");
        policyVersion = requireText(policyVersion, "policyVersion");
        Objects.requireNonNull(ownershipThresholdPercentage, "ownershipThresholdPercentage cannot be null");
        Objects.requireNonNull(effectiveFrom, "effectiveFrom cannot be null");
        BigDecimal normalizedThreshold = ownershipThresholdPercentage.stripTrailingZeros();
        if (normalizedThreshold.scale() < 0) normalizedThreshold = normalizedThreshold.setScale(0);
        if (normalizedThreshold.signum() <= 0 || normalizedThreshold.compareTo(HUNDRED) > 0) {
            throw new IllegalArgumentException("ownership threshold must be greater than 0 and at most 100");
        }
        if (normalizedThreshold.scale() > 8 || normalizedThreshold.precision() > 18) {
            throw new IllegalArgumentException("ownership threshold supports at most 18 digits and 8 decimal places");
        }
        ownershipThresholdPercentage = normalizedThreshold;
        if (effectiveUntil != null && !effectiveUntil.isAfter(effectiveFrom)) {
            throw new IllegalArgumentException("effectiveUntil must be after effectiveFrom");
        }
    }

    public boolean isEffectiveAt(Instant instant) {
        Objects.requireNonNull(instant, "instant cannot be null");
        return !instant.isBefore(effectiveFrom)
                && (effectiveUntil == null || instant.isBefore(effectiveUntil));
    }

    private static String requireCode(String value, String field) {
        String normalized = requireText(value, field).toUpperCase(Locale.ROOT);
        if (!normalized.matches("[A-Z0-9][A-Z0-9._-]{0,63}")) {
            throw new IllegalArgumentException(field + " contains unsupported characters");
        }
        return normalized;
    }

    private static String requireText(String value, String field) {
        Objects.requireNonNull(value, field + " cannot be null");
        String normalized = value.trim();
        if (normalized.isEmpty()) throw new IllegalArgumentException(field + " cannot be blank");
        return normalized;
    }
}
