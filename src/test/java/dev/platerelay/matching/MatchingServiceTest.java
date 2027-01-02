package dev.platerelay.matching;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import dev.platerelay.donation.Donation;
import dev.platerelay.donation.DonationRepository;
import dev.platerelay.donation.DonationStatus;
import dev.platerelay.donation.FoodUnit;
import dev.platerelay.recipient.RecipientRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

class MatchingServiceTest {
    private final Instant now = Instant.parse("2026-11-01T12:00:00Z");
    private final DonationRepository donations = mock(DonationRepository.class);
    private final RecipientRepository recipients = mock(RecipientRepository.class);
    private final MatchingService service = new MatchingService(donations, recipients,
            Clock.fixed(now, ZoneOffset.UTC), new SimpleMeterRegistry());

    @Test
    void ranksEligibleDonationAndExplainsScore() {
        Donation donation = donation("Fresh vegetables", 12.9716, 77.5946, Set.of("VEGAN"), now.plusSeconds(3600));
        when(donations.findCandidates(eq(DonationStatus.AVAILABLE), eq(now), anyDouble(), anyDouble(),
                anyDouble(), anyDouble())).thenReturn(List.of(donation));

        List<MatchResponse> result = service.findMatches(12.973, 77.6, 10, Set.of("VEGAN"));

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().donation().title()).isEqualTo("Fresh vegetables");
        assertThat(result.getFirst().distanceKm()).isGreaterThan(0).isLessThan(1);
        assertThat(result.getFirst().score()).isBetween(0, 100);
        assertThat(result.getFirst().reasons()).contains("Matches requested dietary tags");
    }

    @Test
    void excludesDonationMissingRequestedDietaryTags() {
        Donation donation = donation("Milk", 12.9716, 77.5946, Set.of("DAIRY"), now.plusSeconds(3600));
        when(donations.findCandidates(eq(DonationStatus.AVAILABLE), eq(now), anyDouble(), anyDouble(),
                anyDouble(), anyDouble())).thenReturn(List.of(donation));

        List<MatchResponse> result = service.findMatches(12.973, 77.6, 10, Set.of("VEGAN"));

        assertThat(result).isEmpty();
    }

    @Test
    void searchesAcrossDateLineWhenRadiusCrossesEasternBoundary() {
        Donation acrossDateLine = donation("Island pickup", 0.0, -179.9, Set.of(), now.plusSeconds(3600));
        when(donations.findCandidatesAcrossDateLine(eq(DonationStatus.AVAILABLE), eq(now), anyDouble(),
                anyDouble(), anyDouble(), anyDouble())).thenReturn(List.of(acrossDateLine));

        List<MatchResponse> result = service.findMatches(0.0, 179.9, 50, Set.of());

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().donation().title()).isEqualTo("Island pickup");
        verify(donations).findCandidatesAcrossDateLine(eq(DonationStatus.AVAILABLE), eq(now), anyDouble(),
                anyDouble(), anyDouble(), anyDouble());
    }


    @Test
    void searchesAcrossDateLineWhenRadiusCrossesWesternBoundary() {
        Donation acrossDateLine = donation("Western island pickup", 0.0, 179.9, Set.of(),
                now.plusSeconds(3600));
        when(donations.findCandidatesAcrossDateLine(eq(DonationStatus.AVAILABLE), eq(now), anyDouble(),
                anyDouble(), anyDouble(), anyDouble())).thenReturn(List.of(acrossDateLine));

        List<MatchResponse> result = service.findMatches(0.0, -179.9, 50, Set.of());

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().donation().title()).isEqualTo("Western island pickup");
        verify(donations).findCandidatesAcrossDateLine(eq(DonationStatus.AVAILABLE), eq(now), anyDouble(),
                anyDouble(), anyDouble(), anyDouble());
    }

    @Test
    void searchesAllLongitudesForLocationsAtThePole() {
        Donation nearbyAcrossLongitudes = donation("Polar pickup", 89.99999, 120.0, Set.of(), now.plusSeconds(3600));
        when(donations.findCandidatesAllLongitudes(eq(DonationStatus.AVAILABLE), eq(now), anyDouble(),
                anyDouble())).thenReturn(List.of(nearbyAcrossLongitudes));

        List<MatchResponse> result = service.findMatches(89.99999, 0.0, 50, Set.of());

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().donation().title()).isEqualTo("Polar pickup");
        verify(donations).findCandidatesAllLongitudes(eq(DonationStatus.AVAILABLE), eq(now), anyDouble(),
                anyDouble());
    }

    @Test
    void limitsMatchResultsToFiftyEvenWhenMoreCandidatesAreEligible() {
        List<Donation> candidates = java.util.stream.IntStream.range(0, 51)
                .mapToObj(index -> donation("Pickup " + index, 12.973, 77.6, Set.of(),
                        now.plusSeconds(3600)))
                .toList();
        when(donations.findCandidates(eq(DonationStatus.AVAILABLE), eq(now), anyDouble(), anyDouble(),
                anyDouble(), anyDouble())).thenReturn(candidates);

        List<MatchResponse> result = service.findMatches(12.973, 77.6, 10, Set.of());

        assertThat(result).hasSize(50);
    }

    @Test
    void breaksEqualRoundedScoresBySoonerExpiry() {
        Donation laterExpiry = donation("Later expiry", 12.973, 77.6, Set.of(), now.plusSeconds(3660));
        Donation soonerExpiry = donation("Sooner expiry", 12.973, 77.6, Set.of(), now.plusSeconds(3600));
        when(donations.findCandidates(eq(DonationStatus.AVAILABLE), eq(now), anyDouble(), anyDouble(),
                anyDouble(), anyDouble())).thenReturn(List.of(laterExpiry, soonerExpiry));

        List<MatchResponse> result = service.findMatches(12.973, 77.6, 10, Set.of());

        assertThat(result).hasSize(2);
        assertThat(result.get(0).score()).isEqualTo(result.get(1).score());
        assertThat(result).extracting(match -> match.donation().title())
                .containsExactly("Sooner expiry", "Later expiry");
        assertThat(result.get(0).minutesUntilExpiry())
                .isLessThan(result.get(1).minutesUntilExpiry());
    }

    @Test
    void computesFiniteDistanceForNearlyAntipodalCoordinates() {
        double distance = MatchingService.distanceKm(0.0, 0.0, 0.000001, 179.999999);

        assertThat(distance).isFinite().isBetween(20_000.0, 20_016.0);
    }

    @Test
    void computesHaversineDistanceForKnownCoordinates() {
        double distance = MatchingService.distanceKm(12.973, 77.6, 12.9716, 77.5946);

        assertThat(distance).isBetween(0.55, 0.70);
    }

    @Test
    void recordsReturnedMatchCountForSuccessfulSearches() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        MatchingService measuredService = new MatchingService(donations, recipients,
                Clock.fixed(now, ZoneOffset.UTC), registry);
        Donation donation = donation("Fresh vegetables", 12.973, 77.6, Set.of(), now.plusSeconds(3600));
        when(donations.findCandidates(eq(DonationStatus.AVAILABLE), eq(now), anyDouble(), anyDouble(),
                anyDouble(), anyDouble())).thenReturn(List.of(donation));

        List<MatchResponse> result = measuredService.findMatches(12.973, 77.6, 10, Set.of());

        assertThat(result).hasSize(1);
        assertThat(registry.get("platerelay.matching.requests").counter().count()).isEqualTo(1);
        assertThat(registry.get("platerelay.matching.results").counter().count()).isEqualTo(1);
        assertThat(registry.get("platerelay.matching.duration").timer().count()).isEqualTo(1);
    }

    @Test
    void recordsRequestResultAndDurationMetricsForEmptySearches() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        MatchingService measuredService = new MatchingService(donations, recipients,
                Clock.fixed(now, ZoneOffset.UTC), registry);
        when(donations.findCandidates(eq(DonationStatus.AVAILABLE), eq(now), anyDouble(), anyDouble(),
                anyDouble(), anyDouble())).thenReturn(List.of());

        List<MatchResponse> result = measuredService.findMatches(12.973, 77.6, 10, Set.of());

        assertThat(result).isEmpty();
        assertThat(registry.get("platerelay.matching.requests").counter().count()).isEqualTo(1);
        assertThat(registry.get("platerelay.matching.results").counter().count()).isZero();
        assertThat(registry.get("platerelay.matching.duration").timer().count()).isEqualTo(1);
    }

    @Test
    void excludesCandidateOutsideExactRadiusEvenWhenReturnedByBoundingQuery() {
        Donation outsideRadius = donation("Distant pickup", 13.05, 77.6, Set.of(), now.plusSeconds(3600));
        when(donations.findCandidates(eq(DonationStatus.AVAILABLE), eq(now), anyDouble(), anyDouble(),
                anyDouble(), anyDouble())).thenReturn(List.of(outsideRadius));

        List<MatchResponse> result = service.findMatches(12.973, 77.6, 1, Set.of());

        assertThat(result).isEmpty();
    }


    @Test
    void findsMatchesUsingRecipientLocationAndDietaryTags() {
        Recipient recipient = new Recipient("fridge-9", "East Hub", 12.9716, 77.5946,
                20, Set.of("VEGAN"), now);
        when(recipients.findById("fridge-9")).thenReturn(java.util.Optional.of(recipient));
        Donation donation = donation("Vegan meal", 12.9716, 77.5946, Set.of("VEGAN"), now.plusSeconds(3600));
        when(donations.findCandidates(eq(DonationStatus.AVAILABLE), eq(now), anyDouble(), anyDouble(),
                anyDouble(), anyDouble())).thenReturn(List.of(donation));

        List<MatchResponse> result = service.findMatchesForRecipient("fridge-9", 5);

        assertThat(result).singleElement()
                .extracting(match -> match.donation().title()).isEqualTo("Vegan meal");
        verify(recipients).findById("fridge-9");
        verify(donations).findCandidates(eq(DonationStatus.AVAILABLE), eq(now), anyDouble(), anyDouble(),
                anyDouble(), anyDouble());
    }


    @Test
    void rejectsMatchLookupForUnknownRecipient() {
        when(recipients.findById("missing-fridge")).thenReturn(java.util.Optional.empty());

        org.assertj.core.api.Assertions.assertThatThrownBy(
                () -> service.findMatchesForRecipient("missing-fridge", 5))
                .isInstanceOf(jakarta.persistence.EntityNotFoundException.class)
                .hasMessage("Recipient missing-fridge was not found.");
    }


    @Test
    void searchesAllLongitudesWhenRadiusSpansTheGlobe() {
        Donation distantPickup = donation("Remote pickup", 0.0, 179.0, Set.of(), now.plusSeconds(3600));
        when(donations.findCandidatesAllLongitudes(eq(DonationStatus.AVAILABLE), eq(now), anyDouble(),
                anyDouble())).thenReturn(List.of(distantPickup));

        List<MatchResponse> result = service.findMatches(0.0, 0.0, 20_100, Set.of());

        assertThat(result).singleElement()
                .extracting(match -> match.donation().title()).isEqualTo("Remote pickup");
        verify(donations).findCandidatesAllLongitudes(eq(DonationStatus.AVAILABLE), eq(now), anyDouble(),
                anyDouble());
    }


    @Test
    void searchesAllLongitudesNearTheSouthPole() {
        Donation nearbyAcrossLongitudes = donation("Southern polar pickup", -89.99999, -120.0, Set.of(),
                now.plusSeconds(3600));
        when(donations.findCandidatesAllLongitudes(eq(DonationStatus.AVAILABLE), eq(now), anyDouble(),
                anyDouble())).thenReturn(List.of(nearbyAcrossLongitudes));

        List<MatchResponse> result = service.findMatches(-89.99999, 0.0, 50, Set.of());

        assertThat(result).singleElement()
                .extracting(match -> match.donation().title()).isEqualTo("Southern polar pickup");
        verify(donations).findCandidatesAllLongitudes(eq(DonationStatus.AVAILABLE), eq(now), anyDouble(),
                anyDouble());
    }

    private Donation donation(String title, double latitude, double longitude, Set<String> tags, Instant expiry) {
        return new Donation("market-17", title, "Test lot", 4, FoodUnit.BOX, expiry,
                latitude, longitude, tags, now.minusSeconds(60));
    }
}
