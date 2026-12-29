package tech.kayys.numou.company.domain.model;

import org.junit.jupiter.api.Test;
import tech.kayys.numou.company.domain.identifier.LegalEntityId;
import tech.kayys.numou.company.domain.identifier.OrganizationUnitId;
import tech.kayys.numou.company.domain.valueobject.OrganizationUnitReference;
import tech.kayys.numou.company.domain.valueobject.OrganizationUnitType;
import tech.kayys.numou.ecosystem.domain.party.PartyId;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OrganizationUnitTest {

    private final PartyId organization = PartyId.generate();

    private OrganizationUnit unit(OrganizationUnitType type) {
        return OrganizationUnit.create(
                OrganizationUnitId.generate(), organization, null, " ops ", " Operations ", type);
    }

    private OrganizationUnitReference ref(OrganizationUnit unit) {
        return new OrganizationUnitReference(unit.getId(), unit.getParentUnitId(), unit.getOrganizationPartyId());
    }

    @Test
    void createsNormalizedUnitWithCanonicalOrganizationReference() {
        OrganizationUnit unit = unit(OrganizationUnitType.HEADQUARTERS);

        assertThat(unit.getCode()).isEqualTo("OPS");
        assertThat(unit.getName()).isEqualTo("Operations");
        assertThat(unit.getOrganizationPartyId()).isEqualTo(organization);
        assertThat(unit.getType()).isEqualTo(OrganizationUnitType.HEADQUARTERS);
        assertThat(unit.isActive()).isTrue();
    }

    @Test
    void reparentsUsingValidatedImmediateParentToRootPath() {
        OrganizationUnit root = unit(OrganizationUnitType.HEADQUARTERS);
        OrganizationUnit branch = unit(OrganizationUnitType.BRANCH);
        OrganizationUnit department = unit(OrganizationUnitType.DEPARTMENT);

        branch.reparent(ref(root), List.of(ref(root)));
        department.reparent(ref(branch), List.of(ref(branch), ref(root)));

        assertThat(branch.getParentUnitId()).isEqualTo(root.getId());
        assertThat(department.getParentUnitId()).isEqualTo(branch.getId());
    }

    @Test
    void rejectsSelfParentAndAncestorCycle() {
        OrganizationUnit unit = unit(OrganizationUnitType.DIVISION);
        OrganizationUnitReference self = ref(unit);

        assertThatThrownBy(() -> unit.reparent(self, List.of(self)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsForeignOrganizationAndMalformedAncestorPath() {
        OrganizationUnit unit = unit(OrganizationUnitType.DEPARTMENT);
        OrganizationUnit otherOrganizationUnit = OrganizationUnit.create(
                OrganizationUnitId.generate(), PartyId.generate(), null,
                "OTHER", "Other", OrganizationUnitType.HEADQUARTERS);
        OrganizationUnitReference foreign = ref(otherOrganizationUnit);

        assertThatThrownBy(() -> unit.reparent(foreign, List.of(foreign)))
                .isInstanceOf(IllegalArgumentException.class);

        OrganizationUnitReference unrelated = new OrganizationUnitReference(
                OrganizationUnitId.generate(), null, organization);
        assertThatThrownBy(() -> unit.reparent(unrelated, List.of(foreign)))
                .isInstanceOf(IllegalArgumentException.class);

        OrganizationUnitReference disconnectedParent = new OrganizationUnitReference(
                OrganizationUnitId.generate(), null, organization);
        OrganizationUnitReference disconnectedRoot = new OrganizationUnitReference(
                OrganizationUnitId.generate(), null, organization);
        assertThatThrownBy(() -> unit.reparent(
                disconnectedParent, List.of(disconnectedParent, disconnectedRoot)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsRepeatedAncestorAndAllowsDetachingToRoot() {
        OrganizationUnit unit = unit(OrganizationUnitType.DEPARTMENT);
        OrganizationUnitReference parent = new OrganizationUnitReference(
                OrganizationUnitId.generate(), null, organization);

        assertThatThrownBy(() -> unit.reparent(parent, List.of(parent, parent)))
                .isInstanceOf(IllegalArgumentException.class);

        unit.reparent(null, List.of());
        assertThat(unit.getParentUnitId()).isNull();
    }

    @Test
    void supportsOptionalLegalEntityAssociationAndLifecycle() {
        OrganizationUnit unit = unit(OrganizationUnitType.BRANCH);
        LegalEntityId legalEntityId = LegalEntityId.generate();

        unit.associateLegalEntity(legalEntityId);
        unit.deactivate();
        unit.deactivate();

        assertThat(unit.getLegalEntityId()).isEqualTo(legalEntityId);
        assertThat(unit.isActive()).isFalse();

        unit.activate();
        assertThat(unit.isActive()).isTrue();
    }

    @Test
    void rejectsBlankNameAndInvalidCode() {
        assertThatThrownBy(() -> OrganizationUnit.create(
                OrganizationUnitId.generate(), organization, null, " ", "Valid", OrganizationUnitType.BRANCH))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> OrganizationUnit.create(
                OrganizationUnitId.generate(), organization, null, "OK", " ", OrganizationUnitType.BRANCH))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
