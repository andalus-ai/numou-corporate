package tech.kayys.numou.company.domain.model;

import tech.kayys.numou.company.domain.event.LegalEntityRegistered;
import tech.kayys.numou.company.domain.identifier.LegalEntityId;
import tech.kayys.numou.company.domain.valueobject.LegalEntityStatus;
import tech.kayys.numou.company.domain.valueobject.RegistrationIdentifier;
import tech.kayys.numou.ecosystem.domain.party.PartyId;
import tech.kayys.numou.foundation.domain.entity.AbstractAggregateRoot;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;

/**
 * Corporate legal-entity aggregate.
 *
 * <p>The canonical Party is the cross-domain identity. This aggregate owns
 * legal registration and lifecycle facts only; it is neither a tenant,
 * company product profile, nor an employee/security principal.
 *
 * <p>Whether the referenced Party exists and has ORGANIZATION kind is checked
 * by the application boundary through the ecosystem Party contract.
 */
public final class LegalEntity extends AbstractAggregateRoot<LegalEntityId> {

    private static final long serialVersionUID = 1L;

    private PartyId partyId;
    private String legalName;
    private String jurisdictionCode;
    private String legalFormCode;
    private RegistrationIdentifier registrationIdentifier;
    private LegalEntityStatus status;
    private Instant registeredAt;
    private Instant suspendedAt;
    private Instant dissolvedAt;
    private String suspensionReason;
    private String dissolutionReason;

    private LegalEntity(LegalEntityId id) {
        super(Objects.requireNonNull(id, "id cannot be null"));
        this.status = LegalEntityStatus.DRAFT;
    }

    private LegalEntity() {
        super();
    }

    public static LegalEntity create(
            LegalEntityId id,
            PartyId partyId,
            String legalName,
            String jurisdictionCode,
            String legalFormCode) {
        LegalEntity entity = new LegalEntity(id);
        entity.partyId = Objects.requireNonNull(partyId, "partyId cannot be null");
        entity.legalName = requireText(legalName, "legalName");
        entity.jurisdictionCode = requireJurisdiction(jurisdictionCode);
        entity.legalFormCode = requireCode(legalFormCode, "legalFormCode");
        return entity;
    }

    public void recordRegistrationIdentifier(RegistrationIdentifier identifier) {
        requireNotDissolved();
        RegistrationIdentifier candidate = Objects.requireNonNull(identifier, "identifier cannot be null");
        if (!jurisdictionCode.equals(candidate.issuingJurisdiction())) {
            throw new IllegalArgumentException(
                    "Registration identifier jurisdiction must match the legal entity jurisdiction");
        }
        this.registrationIdentifier = candidate;
        touch();
    }

    public void register(Instant effectiveAt) {
        if (status != LegalEntityStatus.DRAFT) {
            throw new IllegalStateException("Only a draft legal entity can be registered");
        }
        Objects.requireNonNull(effectiveAt, "effectiveAt cannot be null");
        if (registrationIdentifier == null) {
            throw new IllegalStateException("A registration identifier is required before registration");
        }
        this.status = LegalEntityStatus.REGISTERED;
        this.registeredAt = effectiveAt;
        touch();
        raise(LegalEntityRegistered.of(id, partyId.value(), jurisdictionCode, legalFormCode));
    }

    public void suspend(String reason, Instant effectiveAt) {
        if (status != LegalEntityStatus.REGISTERED) {
            throw new IllegalStateException("Only a registered legal entity can be suspended");
        }
        String validatedReason = requireText(reason, "reason");
        Instant validatedEffectiveAt = Objects.requireNonNull(effectiveAt, "effectiveAt cannot be null");
        this.suspensionReason = validatedReason;
        this.suspendedAt = validatedEffectiveAt;
        this.status = LegalEntityStatus.SUSPENDED;
        touch();
    }

    public void reinstate() {
        if (status != LegalEntityStatus.SUSPENDED) {
            throw new IllegalStateException("Only a suspended legal entity can be reinstated");
        }
        this.status = LegalEntityStatus.REGISTERED;
        this.suspensionReason = null;
        this.suspendedAt = null;
        touch();
    }

    public void dissolve(String reason, Instant effectiveAt) {
        if (status != LegalEntityStatus.REGISTERED && status != LegalEntityStatus.SUSPENDED) {
            throw new IllegalStateException("Only a registered or suspended legal entity can be dissolved");
        }
        String validatedReason = requireText(reason, "reason");
        Instant validatedEffectiveAt = Objects.requireNonNull(effectiveAt, "effectiveAt cannot be null");
        this.dissolutionReason = validatedReason;
        this.dissolvedAt = validatedEffectiveAt;
        this.status = LegalEntityStatus.DISSOLVED;
        touch();
    }

    public void changeLegalName(String legalName) {
        requireNotDissolved();
        this.legalName = requireText(legalName, "legalName");
        touch();
    }

    private void requireNotDissolved() {
        if (status == LegalEntityStatus.DISSOLVED) {
            throw new IllegalStateException("A dissolved legal entity cannot be changed");
        }
    }

    private void touch() {
        setUpdatedAt(Instant.now());
        incrementVersion();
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
        String normalized = requireText(value, "jurisdictionCode").toUpperCase(Locale.ROOT);
        if (!normalized.matches("[A-Z]{2}")) {
            throw new IllegalArgumentException("jurisdictionCode must be an ISO 3166-1 alpha-2 code");
        }
        return normalized;
    }

    private static String requireCode(String value, String field) {
        String normalized = requireText(value, field).toUpperCase(Locale.ROOT);
        if (!normalized.matches("[A-Z0-9][A-Z0-9._-]{0,63}")) {
            throw new IllegalArgumentException(field + " contains unsupported characters");
        }
        return normalized;
    }

    public PartyId getPartyId() { return partyId; }
    public String getLegalName() { return legalName; }
    public String getJurisdictionCode() { return jurisdictionCode; }
    public String getLegalFormCode() { return legalFormCode; }
    public RegistrationIdentifier getRegistrationIdentifier() { return registrationIdentifier; }
    public LegalEntityStatus getStatus() { return status; }
    public Instant getRegisteredAt() { return registeredAt; }
    public Instant getSuspendedAt() { return suspendedAt; }
    public Instant getDissolvedAt() { return dissolvedAt; }
    public String getSuspensionReason() { return suspensionReason; }
    public String getDissolutionReason() { return dissolutionReason; }
}
