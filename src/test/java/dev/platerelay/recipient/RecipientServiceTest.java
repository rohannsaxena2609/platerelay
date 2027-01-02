package dev.platerelay.recipient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.persistence.EntityNotFoundException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RecipientServiceTest {
    private static final Instant NOW = Instant.parse("2026-12-24T12:00:00Z");

    private final RecipientRepository recipients = mock(RecipientRepository.class);
    private final RecipientService service = new RecipientService(recipients, Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void registrationDefaultsMissingDietaryTagsAndUsesInjectedClock() {
        RecipientRequest request = new RecipientRequest("fridge-1", "Community Fridge",
                12.9716, 77.5946, 25, null);
        when(recipients.save(any(Recipient.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RecipientResponse response = service.register(request);

        assertThat(response.id()).isEqualTo("fridge-1");
        assertThat(response.dietaryTags()).isEmpty();
        assertThat(response.createdAt()).isEqualTo(NOW);
        verify(recipients).save(any(Recipient.class));
    }

    @Test
    void listMapsEveryPersistedRecipientToResponse() {
        Recipient recipient = new Recipient("fridge-2", "North Hub", 13.0, 77.0,
                40, Set.of("VEGAN"), NOW);
        when(recipients.findAll()).thenReturn(List.of(recipient));

        List<RecipientResponse> result = service.list();

        assertThat(result).singleElement().satisfies(response -> {
            assertThat(response.id()).isEqualTo("fridge-2");
            assertThat(response.dietaryTags()).containsExactly("VEGAN");
        });
    }

    @Test
    void getReportsMissingRecipientId() {
        when(recipients.findById("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get("missing"))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("Recipient missing was not found.");
    }

    @Test
    void recipientDefensivelyCopiesDietaryTagsAndExposesAnImmutableView() {
        Set<String> inputTags = new HashSet<>(Set.of("VEGAN"));
        Recipient recipient = new Recipient("fridge-3", "South Hub", 12.9, 77.5,
                30, inputTags, NOW);
        inputTags.add("NUT_FREE");

        assertThat(recipient.getDietaryTags()).containsExactly("VEGAN");
        assertThatThrownBy(() -> recipient.getDietaryTags().add("DAIRY_FREE"))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void listReturnsAnEmptyCollectionWhenNoRecipientsAreRegistered() {
        when(recipients.findAll()).thenReturn(List.of());

        List<RecipientResponse> result = service.list();

        assertThat(result).isEmpty();
        verify(recipients).findAll();
    }

}
