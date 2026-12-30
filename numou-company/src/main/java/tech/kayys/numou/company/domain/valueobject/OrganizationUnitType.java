package tech.kayys.numou.company.domain.valueobject;

/**
 * Structural classifications for corporate organizational units.
 *
 * <p>A subsidiary is intentionally not a unit type: it is a separate
 * LegalEntity with its own legal lifecycle.
 */
public enum OrganizationUnitType {
    HEADQUARTERS,
    BRANCH,
    DIVISION,
    DEPARTMENT
}
