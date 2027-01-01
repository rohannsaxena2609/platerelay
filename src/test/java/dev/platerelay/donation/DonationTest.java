package dev.platerelay.donation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import java.time.Instant;
import java.util.Set;
import org.junit.jupiter.api.Test;

class DonationTest {
    private static final Instant CREATED = Instant.parse("2026-12-28T10:00:00Z");
    private static final Instant EXPIRY = CREATED.plusSeconds(3600);

    private Donation donation() {
        return new Donation("donor-1", "Fresh produce", "Seasonal vegetables", 12, FoodUnit.BOX,
                EXPIRY, 12.97, 77.59, Set.of("VEGAN"), CREATED);
    }

    @Test
    void newDonationStartsAvailable() {
        assertThat(donation().getStatus()).isEqualTo(DonationStatus.AVAILABLE);
    }

    @Test
    void reservationMovesAvailableDonationToReserved() {
        Donation donation = donation();
        donation.reserve();
        assertThat(donation.getStatus()).isEqualTo(DonationStatus.RESERVED);
    }

    @Test
    void releasingBeforeExpiryRestoresAvailability() {
        Donation donation = donation();
        donation.reserve();
        donation.release(CREATED.plusSeconds(300));
        assertThat(donation.getStatus()).isEqualTo(DonationStatus.AVAILABLE);
    }

    @Test
    void releasingAtExpiryMarksDonationExpired() {
        Donation donation = donation();
        donation.reserve();
        donation.release(EXPIRY);
        assertThat(donation.getStatus()).isEqualTo(DonationStatus.EXPIRED);
    }

    @Test
    void cancellationMarksAvailableDonationCancelled() {
        Donation donation = donation();
        donation.cancel();
        assertThat(donation.getStatus()).isEqualTo(DonationStatus.CANCELLED);
    }

    @Test
    void cancellationIsRejectedAfterDonationHasBeenReserved() {
        Donation donation = donation();
        donation.reserve();
        assertThatThrownBy(donation::cancel)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Only an available donation can be cancelled.");
    }

    @Test
    void completingReservedDonationMarksItCompleted() {
        Donation donation = donation();
        donation.reserve();
        donation.complete();
        assertThat(donation.getStatus()).isEqualTo(DonationStatus.COMPLETED);
    }

    @Test
    void expiringAvailableDonationMarksItExpired() {
        Donation donation = donation();
        donation.expire();
        assertThat(donation.getStatus()).isEqualTo(DonationStatus.EXPIRED);
    }
}
