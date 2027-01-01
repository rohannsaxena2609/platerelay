package dev.platerelay.events;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;

class OutboxStoreTest {
    private static final Instant NOW = Instant.parse("2026-12-24T12:00:00Z");

    private final OutboxEventRepository repository = mock(OutboxEventRepository.class);
    private final OutboxStore store = new OutboxStore(repository, Clock.fixed(NOW, ZoneOffset.UTC),
            new ObjectMapper());

    @Test
    void leasesDispatchableEventsAndDeserializesTheirPayload() {
        UUID eventId = UUID.randomUUID();
        OutboxEvent event = new OutboxEvent(eventId, "donation.published", "donation-1",
                "{\"title\":\"Fresh vegetables\"}", NOW);
        when(repository.findDispatchable(eq(NOW), any(Pageable.class))).thenReturn(List.of(event));

        List<DomainEventEnvelope> leased = store.leaseBatch(25, java.time.Duration.ofSeconds(30));

        assertThat(leased).singleElement().satisfies(envelope -> {
            assertThat(envelope.id()).isEqualTo(eventId);
            assertThat(envelope.eventType()).isEqualTo("donation.published");
            assertThat(envelope.aggregateId()).isEqualTo("donation-1");
            assertThat(envelope.payload().path("title").asText()).isEqualTo("Fresh vegetables");
        });
        verify(repository).findDispatchable(eq(NOW), any(Pageable.class));
    }

    @Test
    void malformedStoredPayloadFailsClearlyInsteadOfPublishingCorruptJson() {
        OutboxEvent event = new OutboxEvent(UUID.randomUUID(), "donation.published", "donation-2",
                "not-json", NOW);
        when(repository.findDispatchable(eq(NOW), any(Pageable.class))).thenReturn(List.of(event));

        assertThatThrownBy(() -> store.leaseBatch(10, java.time.Duration.ofSeconds(30)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Outbox payload is not valid JSON");
    }

    @Test
    void failedPublicationIncrementsAttemptCountAndPersistsRetryState() {
        UUID eventId = UUID.randomUUID();
        OutboxEvent event = new OutboxEvent(eventId, "claim.completed", "claim-1", "{}", NOW);
        when(repository.findById(eventId)).thenReturn(Optional.of(event));

        store.failed(eventId, "broker unavailable");

        assertThat(event.getAttempts()).isEqualTo(1);
        verify(repository).findById(eventId);
    }

    @Test
    void successfulPublicationRecordsTimestampAndClearsRetryError() {
        UUID eventId = UUID.randomUUID();
        OutboxEvent event = new OutboxEvent(eventId, "claim.completed", "claim-1", "{}", NOW);
        event.markFailed("temporary broker failure", NOW.plusSeconds(10));
        when(repository.findById(eventId)).thenReturn(Optional.of(event));

        store.published(eventId);

        assertThat(event.getPublishedAt()).isEqualTo(NOW);
        assertThat(event.getAttempts()).isEqualTo(1);
        verify(repository).findById(eventId);
    }
}
