package tech.kayys.numou.company.domain.model;

import org.junit.jupiter.api.Test;
import tech.kayys.numou.company.domain.identifier.CompanyProfileId;
import tech.kayys.numou.company.domain.identifier.LegalEntityId;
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
        profile.changeWebsite("https://example.test");
        profile.updateBusinessDescription("Technology", "Software");
        profile.associateLegalEntity(legalEntityId);

        assertThat(profile.getWebsite()).isEqualTo("https://example.test");
        assertThat(profile.getIndustry()).isEqualTo("Technology");
        assertThat(profile.getBusinessType()).isEqualTo("Software");
        assertThat(profile.getLegalEntityId()).isEqualTo(legalEntityId);
    }

    @Test
    void normalizesBlankWebsiteToNull() {
        CompanyProfile profile = profile();

        profile.changeWebsite(" ");

        assertThat(profile.getWebsite()).isNull();
    }
}
