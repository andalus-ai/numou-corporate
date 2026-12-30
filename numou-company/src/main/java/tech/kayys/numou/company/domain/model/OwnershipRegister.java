package tech.kayys.numou.company.domain.model;

import tech.kayys.numou.company.domain.event.OwnershipChanged;
import tech.kayys.numou.company.domain.identifier.LegalEntityId;
import tech.kayys.numou.company.domain.identifier.OwnershipRegisterId;
import tech.kayys.numou.company.domain.identifier.ShareClassId;
import tech.kayys.numou.company.domain.valueobject.OwnershipChange;
import tech.kayys.numou.company.domain.valueobject.OwnershipChangeType;
import tech.kayys.numou.company.domain.valueobject.OwnershipPosition;
import tech.kayys.numou.company.domain.valueobject.ShareClass;
import tech.kayys.numou.company.domain.valueobject.ShareQuantity;
import tech.kayys.numou.ecosystem.domain.party.PartyId;
import tech.kayys.numou.foundation.domain.entity.AbstractAggregateRoot;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Legal issued-share register for exactly one legal entity.
 *
 * <p>It owns direct share classes, current positions, and an append-only
 * sequence of effective-dated ownership changes. It does not own share
 * valuation, accounting entries, partnership economics, or beneficial-owner
 * determinations.
 *
 * <p>Changes must be applied in non-decreasing effective-time order. This
 * deliberately avoids silently rewriting current positions when a retroactive
 * correction is submitted; corrections require an explicit later workflow.
 */
public final class OwnershipRegister extends AbstractAggregateRoot<OwnershipRegisterId> {

    private static final long serialVersionUID = 1L;

    private LegalEntityId legalEntityId;
    private Map<ShareClassId, ShareClass> shareClasses = new HashMap<>();
    private Map<PositionKey, BigDecimal> positions = new HashMap<>();
    private List<OwnershipChange> changes = new ArrayList<>();
    private Instant lastEffectiveAt;

    private OwnershipRegister(OwnershipRegisterId id) {
        super(Objects.requireNonNull(id, "id cannot be null"));
    }

    private OwnershipRegister() {
        super();
    }

    public static OwnershipRegister open(OwnershipRegisterId id, LegalEntityId legalEntityId) {
        OwnershipRegister register = new OwnershipRegister(id);
        register.legalEntityId = Objects.requireNonNull(legalEntityId, "legalEntityId cannot be null");
        return register;
    }

    public void defineShareClass(ShareClass shareClass) {
        ShareClass candidate = Objects.requireNonNull(shareClass, "shareClass cannot be null");
        if (shareClasses.containsKey(candidate.id())) {
            throw new IllegalStateException("share class id already exists");
        }
        if (shareClasses.values().stream().anyMatch(existing -> existing.code().equals(candidate.code()))) {
            throw new IllegalStateException("share class code already exists");
        }
        shareClasses.put(candidate.id(), candidate);
        touch();
    }

    public void issueShares(
            PartyId shareholderPartyId, ShareClassId shareClassId,
            ShareQuantity quantity, Instant effectiveAt) {
        PartyId shareholder = Objects.requireNonNull(shareholderPartyId, "shareholderPartyId cannot be null");
        ShareClass shareClass = requireShareClass(shareClassId);
        ShareQuantity amount = Objects.requireNonNull(quantity, "quantity cannot be null");
        Instant effective = validateEffectiveAt(effectiveAt);
        BigDecimal issued = issuedShares(shareClassId);
        if (issued.add(amount.value()).compareTo(shareClass.authorizedShares().value()) > 0) {
            throw new IllegalStateException("issuance exceeds authorized shares for the share class");
        }

        PositionKey key = new PositionKey(shareholder, shareClassId);
        positions.merge(key, amount.value(), BigDecimal::add);
        appendChange(OwnershipChange.create(OwnershipChangeType.ISSUE,
                shareClassId, null, shareholder, amount, effective));
    }

    public void transferShares(
            PartyId fromPartyId, PartyId toPartyId, ShareClassId shareClassId,
            ShareQuantity quantity, Instant effectiveAt) {
        PartyId from = Objects.requireNonNull(fromPartyId, "fromPartyId cannot be null");
        PartyId to = Objects.requireNonNull(toPartyId, "toPartyId cannot be null");
        if (from.equals(to)) throw new IllegalArgumentException("share transfer must change the shareholder");
        requireShareClass(shareClassId);
        ShareQuantity amount = Objects.requireNonNull(quantity, "quantity cannot be null");
        Instant effective = validateEffectiveAt(effectiveAt);
        PositionKey fromKey = new PositionKey(from, shareClassId);
        BigDecimal available = positions.getOrDefault(fromKey, BigDecimal.ZERO);
        if (available.compareTo(amount.value()) < 0) {
            throw new IllegalStateException("shareholder does not hold enough shares to transfer");
        }

        BigDecimal remaining = available.subtract(amount.value());
        if (remaining.signum() == 0) positions.remove(fromKey);
        else positions.put(fromKey, remaining);
        positions.merge(new PositionKey(to, shareClassId), amount.value(), BigDecimal::add);
        appendChange(OwnershipChange.create(OwnershipChangeType.TRANSFER,
                shareClassId, from, to, amount, effective));
    }

    public void cancelShares(
            PartyId shareholderPartyId, ShareClassId shareClassId,
            ShareQuantity quantity, Instant effectiveAt) {
        PartyId shareholder = Objects.requireNonNull(shareholderPartyId, "shareholderPartyId cannot be null");
        requireShareClass(shareClassId);
        ShareQuantity amount = Objects.requireNonNull(quantity, "quantity cannot be null");
        Instant effective = validateEffectiveAt(effectiveAt);
        PositionKey key = new PositionKey(shareholder, shareClassId);
        BigDecimal available = positions.getOrDefault(key, BigDecimal.ZERO);
        if (available.compareTo(amount.value()) < 0) {
            throw new IllegalStateException("shareholder does not hold enough shares to cancel");
        }

        BigDecimal remaining = available.subtract(amount.value());
        if (remaining.signum() == 0) positions.remove(key);
        else positions.put(key, remaining);
        appendChange(OwnershipChange.create(OwnershipChangeType.CANCEL,
                shareClassId, shareholder, null, amount, effective));
    }

    private void appendChange(OwnershipChange change) {
        changes.add(change);
        lastEffectiveAt = change.effectiveAt();
        touch();
        raise(OwnershipChanged.of(getId(), legalEntityId.value(), change));
    }

    private Instant validateEffectiveAt(Instant effectiveAt) {
        Instant candidate = Objects.requireNonNull(effectiveAt, "effectiveAt cannot be null");
        if (lastEffectiveAt != null && candidate.isBefore(lastEffectiveAt)) {
            throw new IllegalArgumentException("ownership changes must be applied in effective-time order");
        }
        return candidate;
    }

    private ShareClass requireShareClass(ShareClassId id) {
        ShareClass shareClass = shareClasses.get(Objects.requireNonNull(id, "shareClassId cannot be null"));
        if (shareClass == null) throw new IllegalArgumentException("share class is not defined in this register");
        return shareClass;
    }

    private BigDecimal issuedShares(ShareClassId shareClassId) {
        return positions.entrySet().stream()
                .filter(entry -> entry.getKey().shareClassId().equals(shareClassId))
                .map(Map.Entry::getValue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private void touch() {
        setUpdatedAt(Instant.now());
        incrementVersion();
    }

    public List<OwnershipPosition> getPositions() {
        return positions.entrySet().stream()
                .map(entry -> new OwnershipPosition(entry.getKey().shareholderPartyId(),
                        entry.getKey().shareClassId(), ShareQuantity.of(entry.getValue())))
                .toList();
    }

    public List<ShareClass> getShareClasses() {
        return List.copyOf(shareClasses.values());
    }

    public List<OwnershipChange> getChanges() {
        return List.copyOf(changes);
    }

    public LegalEntityId getLegalEntityId() { return legalEntityId; }
    public Instant getLastEffectiveAt() { return lastEffectiveAt; }

    private record PositionKey(PartyId shareholderPartyId, ShareClassId shareClassId) { }
}
