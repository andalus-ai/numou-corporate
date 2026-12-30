package tech.kayys.numou.company.domain.valueobject;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Objects;

/**
 * Positive share quantity represented without binary floating-point.
 * Precision is bounded to 18 digits and at most 8 fractional digits.
 */
public record ShareQuantity(BigDecimal value) implements Comparable<ShareQuantity>, Serializable {

    public ShareQuantity {
        Objects.requireNonNull(value, "share quantity cannot be null");
        BigDecimal normalized = value.stripTrailingZeros();
        if (normalized.scale() < 0) normalized = normalized.setScale(0);
        if (normalized.signum() <= 0) throw new IllegalArgumentException("share quantity must be positive");
        if (normalized.scale() > 8 || normalized.precision() > 18) {
            throw new IllegalArgumentException("share quantity supports at most 18 digits and 8 decimal places");
        }
        value = normalized;
    }

    public static ShareQuantity of(String value) { return new ShareQuantity(new BigDecimal(value)); }
    public static ShareQuantity of(BigDecimal value) { return new ShareQuantity(value); }

    @Override public int compareTo(ShareQuantity other) {
        return value.compareTo(Objects.requireNonNull(other, "other cannot be null").value);
    }

    public boolean isGreaterThan(ShareQuantity other) { return compareTo(other) > 0; }
    public boolean isLessThan(ShareQuantity other) { return compareTo(other) < 0; }
}
