package tech.kayys.numou.company.domain.valueobject;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Objects;

/** Non-negative votes attached to one share; zero represents a non-voting class. */
public record VotingWeight(BigDecimal votesPerShare) implements Serializable {

    public VotingWeight {
        Objects.requireNonNull(votesPerShare, "votesPerShare cannot be null");
        BigDecimal normalized = votesPerShare.stripTrailingZeros();
        if (normalized.scale() < 0) normalized = normalized.setScale(0);
        if (normalized.signum() < 0) throw new IllegalArgumentException("voting weight cannot be negative");
        if (normalized.scale() > 8 || normalized.precision() > 18) {
            throw new IllegalArgumentException("voting weight supports at most 18 digits and 8 decimal places");
        }
        votesPerShare = normalized;
    }

    public static VotingWeight of(String votesPerShare) {
        return new VotingWeight(new BigDecimal(votesPerShare));
    }

    public static VotingWeight of(BigDecimal votesPerShare) {
        return new VotingWeight(votesPerShare);
    }

    public BigDecimal votesFor(ShareQuantity quantity) {
        return Objects.requireNonNull(quantity, "quantity cannot be null").value().multiply(votesPerShare);
    }
}
