package tech.kayys.numou.company.domain.model;

import org.junit.jupiter.api.Test;
import tech.kayys.numou.company.domain.identifier.CompanyProfileId;
import tech.kayys.numou.company.domain.identifier.LegalEntityId;
import tech.kayys.numou.company.domain.valueobject.Address;
import tech.kayys.numou.ecosystem.domain.party.PartyId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CompanyProfileTest {

    private static CompanyProfile profile() {
        return CompanyProfile.create(
                CompanyProfileId.generate(),
                PartyId.generate(),
                null,
                "  Example Group  ");
    }

    @Test
    void createsProfileAgainstCanonicalPartyWithoutRequiringLegalEntity() {
        CompanyProfile profile = profile();

        assertThat(profile.getPartyId()).isNotNull();
        assertThat(profile.getLegalEntityId()).isNull();
        assertThat(profile.getDisplayName()).isEqualTo("Example Group");
    }

    @Test
    void rejectsMissingPartyAndBlankDisplayName() {
        assertThatThrownBy(() -> CompanyProfile.create(
                CompanyProfileId.generate(), null, null, "Example"))
                .isInstanceOf(NullPointerException.class);

        assertThatThrownBy(() -> CompanyProfile.create(
                CompanyProfileId.generate(), PartyId.generate(), null, " "))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void updatesOnlyProfileOwnedInformation() {
        CompanyProfile profile = profile();
        LegalEntityId legalEntityId = LegalEntityId.generate();
        Address address = new Address("Jl. Merdeka 1", "Bandung", "West Java", "40111", "ID");

        profile.updateContactInformation("hello@example.test", "+6222000000", "https://example.test");
        profile.updateBusinessDescription("Technology", "Software");
        profile.changeAddress(address);
        profile.associateLegalEntity(legalEntityId);

        assertThat(profile.getEmail()).isEqualTo("hello@example.test");
        assertThat(profile.getPhone()).isEqualTo("+6222000000");
        assertThat(profile.getWebsite()).isEqualTo("https://example.test");
        assertThat(profile.getIndustry()).isEqualTo("Technology");
        assertThat(profile.getBusinessType()).isEqualTo("Software");
        assertThat(profile.getAddress()).isEqualTo(address);
        assertThat(profile.getLegalEntityId()).isEqualTo(legalEntityId);
    }

    @Test
    void normalizesOptionalBlankContactValuesToNull() {
        CompanyProfile profile = profile();

        profile.updateContactInformation(" ", null, "");

        assertThat(profile.getEmail()).isNull();
        assertThat(profile.getPhone()).isNull();
        assertThat(profile.getWebsite()).isNull();
    }
}
