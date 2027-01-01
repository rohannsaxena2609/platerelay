package dev.platerelay.claim;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import dev.platerelay.donation.Donation;
import dev.platerelay.donation.FoodUnit;
import java.time.Instant;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ClaimTest {
    private static final Instant RESERVED_AT = Instant.parse("2026-12-28T10:00:00Z");
    private static final Instant RESERVED_UNTIL = RESERVED_AT.plusSeconds(900);

    private Claim claim() {
        Donation donation = new Donation("donor-1", "Produce", "Fresh produce", 5, FoodUnit.BOX,
                RESERVED_UNTIL.plusSeconds(3600), 12.97, 77.59, Set.of(), RESERVED_AT);
        return new Claim(donation, "fridge-1", null, RESERVED_AT, RESERVED_UNTIL);
    }

    @Test
    void newClaimStartsReserved() {
        assertThat(claim().getStatus()).isEqualTo(ClaimStatus.RESERVED);
    }

    @Test
    void completionRecordsTimestampAndChangesStatus() {
        Claim claim = claim();
        Instant completedAt = RESERVED_AT.plusSeconds(120);
        claim.complete(completedAt);
        assertThat(claim.getStatus()).isEqualTo(ClaimStatus.COMPLETED);
        assertThat(claim.getCompletedAt()).isEqualTo(completedAt);
    }

    @Test
    void completionAtReservationDeadlineIsRejected() {
        Claim claim = claim();
        assertThatThrownBy(() -> claim.complete(RESERVED_UNTIL))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("The reservation window has ended.");
    }

    @Test
    void releaseChangesReservedClaimToReleased() {
        Claim claim = claim();
        claim.release();
        assertThat(claim.getStatus()).isEqualTo(ClaimStatus.RELEASED);
    }

    @Test
    void expiryChangesReservedClaimToExpired() {
        Claim claim = claim();
        claim.expire();
        assertThat(claim.getStatus()).isEqualTo(ClaimStatus.EXPIRED);
    }

    @Test
    void completedClaimCannotBeReleased() {
        Claim claim = claim();
        claim.complete(RESERVED_AT.plusSeconds(120));
        assertThatThrownBy(claim::release)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Claim is COMPLETED and cannot be changed.");
    }

    @Test
    void releasedClaimCannotBeCompleted() {
        Claim claim = claim();
        claim.release();
        assertThatThrownBy(() -> claim.complete(RESERVED_AT.plusSeconds(120)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Claim is RELEASED and cannot be changed.");
    }

    @Test
    void expiredClaimCannotBeReleasedOrCompleted() {
        Claim claim = claim();
        claim.expire();

        assertThatThrownBy(claim::release)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Claim is EXPIRED and cannot be changed.");
        assertThatThrownBy(() -> claim.complete(RESERVED_AT.plusSeconds(120)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Claim is EXPIRED and cannot be changed.");
    }
}
