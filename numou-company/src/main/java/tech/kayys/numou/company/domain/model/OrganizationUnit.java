package tech.kayys.numou.company.domain.model;

import tech.kayys.numou.company.domain.identifier.LegalEntityId;
import tech.kayys.numou.company.domain.identifier.OrganizationUnitId;
import tech.kayys.numou.company.domain.service.OrganizationHierarchy;
import tech.kayys.numou.company.domain.valueobject.OrganizationUnitReference;
import tech.kayys.numou.company.domain.valueobject.OrganizationUnitType;
import tech.kayys.numou.ecosystem.domain.party.PartyId;
import tech.kayys.numou.foundation.domain.entity.AbstractAggregateRoot;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Corporate organizational structure node.
 *
 * <p>Branches, divisions, and departments are structural units. A subsidiary
 * is represented by its own LegalEntity and is not a branch or unit type.
 * Workforce owns employees, employment, manager assignments, and job roles.
 */
public final class OrganizationUnit extends AbstractAggregateRoot<OrganizationUnitId> {

    private static final long serialVersionUID = 1L;

    private PartyId organizationPartyId;
    private LegalEntityId legalEntityId;
    private OrganizationUnitId parentUnitId;
    private String code;
    private String name;
    private String description;
    private OrganizationUnitType type;
    private boolean active;

    private OrganizationUnit(OrganizationUnitId id) {
        super(Objects.requireNonNull(id, "id cannot be null"));
        this.active = true;
    }

    private OrganizationUnit() {
        super();
    }

    public static OrganizationUnit create(
            OrganizationUnitId id,
            PartyId organizationPartyId,
            LegalEntityId legalEntityId,
            String code,
            String name,
            OrganizationUnitType type) {
        OrganizationUnit unit = new OrganizationUnit(id);
        unit.organizationPartyId = Objects.requireNonNull(organizationPartyId,
                "organizationPartyId cannot be null");
        unit.legalEntityId = legalEntityId;
        unit.code = requireCode(code);
        unit.name = requireText(name, "name");
        unit.type = Objects.requireNonNull(type, "type cannot be null");
        return unit;
    }

    /**
     * Changes the parent after the application layer loads the candidate
     * parent's complete ancestry (immediate parent first, root last).
     */
    public void reparent(
            OrganizationUnitReference newParent,
            List<OrganizationUnitReference> parentToRootPath) {
        OrganizationHierarchy.validateParentChange(
                getId(), organizationPartyId, newParent, parentToRootPath);
        this.parentUnitId = newParent == null ? null : newParent.id();
        touch();
    }

    public void changeName(String name) {
        this.name = requireText(name, "name");
        touch();
    }

    public void changeCode(String code) {
        this.code = requireCode(code);
        touch();
    }

    public void changeDescription(String description) {
        this.description = optionalText(description);
        touch();
    }

    public void associateLegalEntity(LegalEntityId legalEntityId) {
        this.legalEntityId = Objects.requireNonNull(legalEntityId, "legalEntityId cannot be null");
        touch();
    }

    public void deactivate() {
        if (active) {
            active = false;
            touch();
        }
    }

    public void activate() {
        if (!active) {
            active = true;
            touch();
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

    private static String requireCode(String value) {
        String normalized = requireText(value, "code").toUpperCase(Locale.ROOT);
        if (!normalized.matches("[A-Z0-9][A-Z0-9._-]{0,63}")) {
            throw new IllegalArgumentException("code contains unsupported characters");
        }
        return normalized;
    }

    private static String optionalText(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim();
        return normalized.isEmpty() ? null : normalized;
    }

    public PartyId getOrganizationPartyId() { return organizationPartyId; }
    public LegalEntityId getLegalEntityId() { return legalEntityId; }
    public OrganizationUnitId getParentUnitId() { return parentUnitId; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public OrganizationUnitType getType() { return type; }
    public boolean isActive() { return active; }
}
