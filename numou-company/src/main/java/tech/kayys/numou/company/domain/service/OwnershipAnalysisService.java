package tech.kayys.numou.company.domain.service;

import tech.kayys.numou.company.domain.identifier.ShareClassId;
import tech.kayys.numou.company.domain.valueobject.OwnershipAnalysisResult;
import tech.kayys.numou.company.domain.valueobject.OwnershipChange;
import tech.kayys.numou.company.domain.valueobject.OwnershipChangeType;
import tech.kayys.numou.company.domain.valueobject.OwnershipPosition;
import tech.kayys.numou.company.domain.valueobject.ShareClass;
import tech.kayys.numou.company.domain.valueobject.ShareClassOwnership;
import tech.kayys.numou.company.domain.valueobject.ShareQuantity;
import tech.kayys.numou.company.domain.valueobject.VotingControlPosition;
import tech.kayys.numou.ecosystem.domain.party.PartyId;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Pure calculation service for direct ownership and voting power.
 *
 * <p>Ownership percentages are calculated per share class. Voting percentages
 * are calculated from each class's declared votes-per-share weight. No
 * cross-class ownership percentage is produced because unlike share classes
 * may not be economically or legally interchangeable.
 */
public final class OwnershipAnalysisService {

    private static final int PERCENTAGE_SCALE = 8;
    private static final RoundingMode ROUNDING = RoundingMode.HALF_UP;

    public OwnershipAnalysisResult analyze(
            Instant asOf,
            List<OwnershipChange> ownershipChanges,
            List<ShareClass> shareClasses) {
        Objects.requireNonNull(asOf, "asOf cannot be null");
        Objects.requireNonNull(ownershipChanges, "ownershipChanges cannot be null");
        Objects.requireNonNull(shareClasses, "shareClasses cannot be null");

        Map<ShareClassId, ShareClass> classes = new HashMap<>();
        for (ShareClass shareClass : shareClasses) {
            ShareClass candidate = Objects.requireNonNull(shareClass, "share class cannot be null");
            if (classes.putIfAbsent(candidate.id(), candidate) != null) {
                throw new IllegalArgumentException("duplicate share class id in analysis input");
            }
        }

        Map<PositionKey, BigDecimal> positions = replay(asOf, ownershipChanges, classes);
        Map<ShareClassId, BigDecimal> issuedByClass = new HashMap<>();
        positions.forEach((key, quantity) -> issuedByClass.merge(key.shareClassId(), quantity, BigDecimal::add));

        List<ShareClassOwnership> ownership = new ArrayList<>();
        Map<PartyId, BigDecimal> votesByParty = new HashMap<>();
        BigDecimal totalVotes = BigDecimal.ZERO;

        for (Map.Entry<PositionKey, BigDecimal> entry : positions.entrySet()) {
            PositionKey key = entry.getKey();
            BigDecimal quantity = entry.getValue();
            BigDecimal issued = issuedByClass.getOrDefault(key.shareClassId(), BigDecimal.ZERO);
            BigDecimal percentage = percentage(quantity, issued);
            ownership.add(new ShareClassOwnership(
                    key.partyId(), key.shareClassId(), ShareQuantity.of(quantity),
                    ShareQuantity.of(issued), percentage));

            BigDecimal votes = quantity.multiply(classes.get(key.shareClassId()).votingWeight().votesPerShare());
            votesByParty.merge(key.partyId(), votes, BigDecimal::add);
            totalVotes = totalVotes.add(votes);
        }

        ownership.sort(Comparator
                .comparing((ShareClassOwnership row) -> classes.get(row.shareClassId()).code())
                .thenComparing(row -> row.shareholderPartyId().toString()));

        List<VotingControlPosition> voting = votesByParty.entrySet().stream()
                .map(entry -> new VotingControlPosition(
                        entry.getKey(), entry.getValue(), totalVotes,
                        percentage(entry.getValue(), totalVotes)))
                .sorted(Comparator.comparing(row -> row.shareholderPartyId().toString()))
                .toList();

        return new OwnershipAnalysisResult(asOf, ownership, voting, totalVotes);
    }

    private Map<PositionKey, BigDecimal> replay(
            Instant asOf,
            List<OwnershipChange> changes,
            Map<ShareClassId, ShareClass> classes) {
        List<OwnershipChange> ordered = changes.stream()
                .map(change -> Objects.requireNonNull(change, "ownership change cannot be null"))
                .filter(change -> !change.effectiveAt().isAfter(asOf))
                .sorted(Comparator.comparing(OwnershipChange::effectiveAt)
                        .thenComparing(OwnershipChange::recordedAt)
                        .thenComparing(change -> change.changeId().toString()))
                .toList();

        Map<PositionKey, BigDecimal> positions = new HashMap<>();
        Map<ShareClassId, BigDecimal> issued = new HashMap<>();
        for (OwnershipChange change : ordered) {
            ShareClass shareClass = classes.get(change.shareClassId());
            if (shareClass == null) throw new IllegalArgumentException("ownership change references an unknown share class");

            switch (change.type()) {
                case ISSUE -> {
                    BigDecimal newIssued = issued.getOrDefault(change.shareClassId(), BigDecimal.ZERO)
                            .add(change.quantity().value());
                    if (newIssued.compareTo(shareClass.authorizedShares().value()) > 0) {
                        throw new IllegalStateException("historical issuance exceeds authorized shares");
                    }
                    issued.put(change.shareClassId(), newIssued);
                    positions.merge(new PositionKey(change.toPartyId(), change.shareClassId()),
                            change.quantity().value(), BigDecimal::add);
                }
                case TRANSFER -> {
                    debit(positions, change.fromPartyId(), change.shareClassId(), change.quantity().value());
                    positions.merge(new PositionKey(change.toPartyId(), change.shareClassId()),
                            change.quantity().value(), BigDecimal::add);
                }
                case CANCEL -> {
                    debit(positions, change.fromPartyId(), change.shareClassId(), change.quantity().value());
                    issued.merge(change.shareClassId(), change.quantity().value().negate(), BigDecimal::add);
                }
            }
        }
        return positions;
    }

    private void debit(
            Map<PositionKey, BigDecimal> positions,
            PartyId partyId,
            ShareClassId shareClassId,
            BigDecimal amount) {
        PositionKey key = new PositionKey(partyId, shareClassId);
        BigDecimal available = positions.getOrDefault(key, BigDecimal.ZERO);
        if (available.compareTo(amount) < 0) {
            throw new IllegalStateException("ownership history contains a transfer or cancellation beyond available shares");
        }
        BigDecimal remaining = available.subtract(amount);
        if (remaining.signum() == 0) positions.remove(key);
        else positions.put(key, remaining);
    }

    private BigDecimal percentage(BigDecimal numerator, BigDecimal denominator) {
        if (denominator.signum() == 0) return BigDecimal.ZERO.setScale(PERCENTAGE_SCALE);
        return numerator.multiply(BigDecimal.valueOf(100))
                .divide(denominator, PERCENTAGE_SCALE, ROUNDING);
    }

    private record PositionKey(PartyId partyId, ShareClassId shareClassId) { }
}
