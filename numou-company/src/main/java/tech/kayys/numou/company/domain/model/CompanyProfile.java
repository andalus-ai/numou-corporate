package tech.kayys.numou.company.domain.model;

import tech.kayys.numou.company.domain.identifier.CompanyProfileId;
import tech.kayys.numou.company.domain.identifier.LegalEntityId;
import tech.kayys.numou.company.domain.valueobject.Address;
import tech.kayys.numou.ecosystem.domain.party.PartyId;
import tech.kayys.numou.foundation.domain.entity.AbstractAggregateRoot;

import java.time.Instant;
import java.util.Objects;

/**
 * Business-facing profile for an organization Party.
 *
 * <p>This aggregate owns descriptive and public contact information only.
 * Legal registration belongs to LegalEntity; tenant/product configuration,
 * domains used for routing, branding assets, employee counts, and security
 * policy belong to their respective capabilities.
 *
 * <p>The application boundary verifies the Party and any optional LegalEntity
 * reference before creating or changing this profile.
 */
public final class CompanyProfile extends AbstractAggregateRoot<CompanyProfileId> {

    private static final long serialVersionUID = 1L;

    private PartyId partyId;
    private LegalEntityId legalEntityId;
    private String displayName;
    private String email;
    private String phone;
    private String website;
    private String industry;
    private String businessType;
    private Address address;

    private CompanyProfile(CompanyProfileId id) {
        super(Objects.requireNonNull(id, "id cannot be null"));
    }

    private CompanyProfile() {
        super();
    }

    public static CompanyProfile create(
            CompanyProfileId id,
            PartyId partyId,
            LegalEntityId legalEntityId,
            String displayName) {
        CompanyProfile profile = new CompanyProfile(id);
        profile.partyId = Objects.requireNonNull(partyId, "partyId cannot be null");
        profile.legalEntityId = legalEntityId;
        profile.displayName = requireText(displayName, "displayName");
        return profile;
    }

    public void updateContactInformation(String email, String phone, String website) {
        this.email = optionalText(email, "email");
        this.phone = optionalText(phone, "phone");
        this.website = optionalText(website, "website");
        touch();
    }

    public void updateBusinessDescription(String industry, String businessType) {
        this.industry = optionalText(industry, "industry");
        this.businessType = optionalText(businessType, "businessType");
        touch();
    }

    public void changeDisplayName(String displayName) {
        this.displayName = requireText(displayName, "displayName");
        touch();
    }

    public void changeAddress(Address address) {
        this.address = address;
        touch();
    }

    /** Re-associates the profile after the application layer validates the reference. */
    public void associateLegalEntity(LegalEntityId legalEntityId) {
        this.legalEntityId = Objects.requireNonNull(legalEntityId, "legalEntityId cannot be null");
        touch();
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

    private static String optionalText(String value, String field) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim();
        return normalized.isEmpty() ? null : normalized;
    }

    public PartyId getPartyId() { return partyId; }
    public LegalEntityId getLegalEntityId() { return legalEntityId; }
    public String getDisplayName() { return displayName; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getWebsite() { return website; }
    public String getIndustry() { return industry; }
    public String getBusinessType() { return businessType; }
    public Address getAddress() { return address; }
}
