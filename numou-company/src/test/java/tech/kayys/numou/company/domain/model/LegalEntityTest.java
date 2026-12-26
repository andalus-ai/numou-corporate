package tech.kayys.numou.company.domain.model;

import org.junit.jupiter.api.Test;
import tech.kayys.numou.company.domain.identifier.LegalEntityId;
import tech.kayys.numou.company.domain.valueobject.LegalEntityStatus;
import tech.kayys.numou.company.domain.valueobject.RegistrationIdentifier;
import tech.kayys.numou.ecosystem.domain.party.PartyId;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LegalEntityTest {

    private static LegalEntity draft() {
        return LegalEntity.create(
                LegalEntityId.generate(),
                PartyId.generate(),
                "  Example Holdings, Ltd. ",
                "id",
                "pt");
    }

    @Test
    void normalizesJurisdictionAndLegalFormAndStartsAsDraft() {
        LegalEntity entity = draft();

        assertThat(entity.getJurisdictionCode()).isEqualTo("ID");
        assertThat(entity.getLegalFormCode()).isEqualTo("PT");
        assertThat(entity.getLegalName()).isEqualTo("Example Holdings, Ltd.");
        assertThat(entity.getStatus()).isEqualTo(LegalEntityStatus.DRAFT);
    }

    @Test
    void requiresRegistrationIdentifierBeforeRegistration() {
        LegalEntity entity = draft();

        assertThatThrownBy(() -> entity.register(Instant.parse("2026-01-01T00:00:00Z")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("registration identifier");
    }

    @Test
    void registersAndEmitsDomainEvent() {
        LegalEntity entity = draft();
        entity.recordRegistrationIdentifier(new RegistrationIdentifier("NIB", "1234567890123", "ID"));
        Instant registeredAt = Instant.parse("2026-01-01T00:00:00Z");

        entity.register(registeredAt);

        assertThat(entity.getStatus()).isEqualTo(LegalEntityStatus.REGISTERED);
        assertThat(entity.getRegisteredAt()).isEqualTo(registeredAt);
        assertThat(entity.pullDomainEvents()).hasSize(1);
        assertThat(entity.pullDomainEvents()).isEmpty();
    }

    @Test
    void rejectsRegistrationIdentifierFromAnotherJurisdiction() {
        LegalEntity entity = draft();

        assertThatThrownBy(() -> entity.recordRegistrationIdentifier(
                new RegistrationIdentifier("REG", "ABC-1", "SG")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("jurisdiction");
    }

    @Test
    void rejectedRegistrationIdentifierDoesNotMutateAggregate() {
        LegalEntity entity = draft();

        assertThatThrownBy(() -> entity.recordRegistrationIdentifier(
                new RegistrationIdentifier("REG", "ABC-1", "SG")))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(entity.getRegistrationIdentifier()).isNull();
        entity.recordRegistrationIdentifier(new RegistrationIdentifier("NIB", "1234567890123", "ID"));
        entity.register(Instant.parse("2026-01-01T00:00:00Z"));
        assertThat(entity.getStatus()).isEqualTo(LegalEntityStatus.REGISTERED);
    }

    @Test
    void rejectedLifecycleInputDoesNotPartiallyChangeState() {
        LegalEntity entity = draft();
        entity.recordRegistrationIdentifier(new RegistrationIdentifier("NIB", "1234567890123", "ID"));
        entity.register(Instant.parse("2026-01-01T00:00:00Z"));

        assertThatThrownBy(() -> entity.suspend("  ", Instant.parse("2026-02-01T00:00:00Z")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(entity.getStatus()).isEqualTo(LegalEntityStatus.REGISTERED);
        assertThat(entity.getSuspensionReason()).isNull();
    }

    @Test
    void enforcesLifecycleAndPreventsChangesAfterDissolution() {
        LegalEntity entity = draft();
        entity.recordRegistrationIdentifier(new RegistrationIdentifier("NIB", "1234567890123", "ID"));
        entity.register(Instant.parse("2026-01-01T00:00:00Z"));
        entity.suspend("Regulator order", Instant.parse("2026-02-01T00:00:00Z"));
        entity.reinstate();
        entity.dissolve("Voluntary dissolution", Instant.parse("2026-03-01T00:00:00Z"));

        assertThat(entity.getStatus()).isEqualTo(LegalEntityStatus.DISSOLVED);
        assertThatThrownBy(() -> entity.changeLegalName("Changed Name"))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(entity::reinstate)
                .isInstanceOf(IllegalStateException.class);
    }
}
