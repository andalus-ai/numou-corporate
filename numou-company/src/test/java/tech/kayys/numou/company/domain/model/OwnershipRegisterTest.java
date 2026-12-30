package tech.kayys.numou.company.domain.model;

import org.junit.jupiter.api.Test;
import tech.kayys.numou.company.domain.identifier.LegalEntityId;
import tech.kayys.numou.company.domain.identifier.OwnershipRegisterId;
import tech.kayys.numou.company.domain.identifier.ShareClassId;
import tech.kayys.numou.company.domain.valueobject.OwnershipChangeType;
import tech.kayys.numou.company.domain.valueobject.ShareClass;
import tech.kayys.numou.company.domain.valueobject.ShareQuantity;
import tech.kayys.numou.ecosystem.domain.party.PartyId;

import java.time.Instant;
import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OwnershipRegisterTest {

    private static final Instant T1 = Instant.parse("2026-01-01T00:00:00Z");
    private static final Instant T2 = Instant.parse("2026-02-01T00:00:00Z");

    private static OwnershipRegister register(ShareClassId shareClassId) {
        OwnershipRegister register = OwnershipRegister.open(
                OwnershipRegisterId.generate(), LegalEntityId.generate());
        register.defineShareClass(new ShareClass(
                shareClassId, " ordinary ", "Ordinary shares", ShareQuantity.of("1000")));
        return register;
    }

    @Test
    void issuesSharesWithinAuthorizedLimitAndEmitsBusinessEvent() {
        ShareClassId classId = ShareClassId.generate();
        PartyId holder = PartyId.generate();
        OwnershipRegister register = register(classId);

        register.issueShares(holder, classId, ShareQuantity.of("250.5"), T1);

        assertThat(register.getPositions()).singleElement()
                .satisfies(position -> {
                    assertThat(position.shareholderPartyId()).isEqualTo(holder);
                    assertThat(position.quantity().value()).isEqualByComparingTo("250.5");
                });
        assertThat(register.getChanges()).singleElement()
                .satisfies(change -> {
                    assertThat(change.type()).isEqualTo(OwnershipChangeType.ISSUE);
                    assertThat(change.effectiveAt()).isEqualTo(T1);
                });
        assertThat(register.pullDomainEvents()).hasSize(1);
    }

    @Test
    void rejectsIssuanceBeyondAuthorizedSharesWithoutChangingRegister() {
        ShareClassId classId = ShareClassId.generate();
        OwnershipRegister register = register(classId);

        assertThatThrownBy(() -> register.issueShares(
                PartyId.generate(), classId, ShareQuantity.of("1000.01"), T1))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("authorized");

        assertThat(register.getPositions()).isEmpty();
        assertThat(register.getChanges()).isEmpty();
    }

    @Test
    void transfersSharesAtomicallyBetweenDifferentShareholders() {
        ShareClassId classId = ShareClassId.generate();
        PartyId seller = PartyId.generate();
        PartyId buyer = PartyId.generate();
        OwnershipRegister register = register(classId);
        register.issueShares(seller, classId, ShareQuantity.of("300"), T1);

        register.transferShares(seller, buyer, classId, ShareQuantity.of("125"), T2);

        assertThat(register.getPositions()).hasSize(2);
        assertThat(register.getPositions())
                .filteredOn(position -> position.shareholderPartyId().equals(seller))
                .singleElement().extracting(position -> position.quantity().value())
                .isEqualTo(new BigDecimal("175"));
        assertThat(register.getPositions())
                .filteredOn(position -> position.shareholderPartyId().equals(buyer))
                .singleElement().extracting(position -> position.quantity().value())
                .isEqualTo(new BigDecimal("125"));
        assertThat(register.getChanges()).extracting(change -> change.type())
                .containsExactly(OwnershipChangeType.ISSUE, OwnershipChangeType.TRANSFER);
    }

    @Test
    void rejectsInsufficientTransferWithoutPartialDebitOrCredit() {
        ShareClassId classId = ShareClassId.generate();
        PartyId seller = PartyId.generate();
        PartyId buyer = PartyId.generate();
        OwnershipRegister register = register(classId);
        register.issueShares(seller, classId, ShareQuantity.of("10"), T1);

        assertThatThrownBy(() -> register.transferShares(
                seller, buyer, classId, ShareQuantity.of("11"), T2))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("enough shares");

        assertThat(register.getPositions()).singleElement()
                .satisfies(position -> {
                    assertThat(position.shareholderPartyId()).isEqualTo(seller);
                    assertThat(position.quantity().value()).isEqualByComparingTo("10");
                });
        assertThat(register.getChanges()).hasSize(1);
    }

    @Test
    void cancelsSharesAndRejectsBackdatedChanges() {
        ShareClassId classId = ShareClassId.generate();
        PartyId holder = PartyId.generate();
        OwnershipRegister register = register(classId);
        register.issueShares(holder, classId, ShareQuantity.of("80"), T1);
        register.cancelShares(holder, classId, ShareQuantity.of("30"), T2);

        assertThat(register.getPositions()).singleElement()
                .satisfies(position -> assertThat(position.quantity().value()).isEqualByComparingTo("50"));
        assertThatThrownBy(() -> register.issueShares(
                PartyId.generate(), classId, ShareQuantity.of("1"), T1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("effective-time order");
        assertThat(register.getChanges()).hasSize(2);
    }

    @Test
    void validatesShareQuantityPrecisionAndPositiveValue() {
        assertThatThrownBy(() -> ShareQuantity.of("0"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ShareQuantity.of("1.123456789"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(ShareQuantity.of("1.25000000").value()).isEqualByComparingTo("1.25");
    }

    @Test
    void preventsDuplicateShareClassCodes() {
        ShareClassId first = ShareClassId.generate();
        OwnershipRegister register = register(first);

        assertThatThrownBy(() -> register.defineShareClass(new ShareClass(
                ShareClassId.generate(), "ordinary", "Another ordinary class", ShareQuantity.of("10"))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("code already exists");
    }
}
