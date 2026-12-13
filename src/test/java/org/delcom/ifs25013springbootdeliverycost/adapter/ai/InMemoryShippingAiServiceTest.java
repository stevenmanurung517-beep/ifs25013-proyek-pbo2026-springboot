package org.delcom.ifs25013springbootdeliverycost.adapter.ai;

import org.delcom.ifs25013springbootdeliverycost.domain.entity.AiShippingSuggestion;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.ShippingService;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.Tariff;
import org.delcom.ifs25013springbootdeliverycost.domain.exception.DomainException;
import org.delcom.ifs25013springbootdeliverycost.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryShippingAiServiceTest {

    private static ShippingService service(int id, String name, long perKg) {
        return new ShippingService(id, "JNE", name, new Tariff(0L, perKg, 30, 3), null, LocalDateTime.now());
    }

    @Test
    void suggestsCheapestServiceByDefault() throws Exception {
        InMemoryShippingAiService ai = new InMemoryShippingAiService();

        List<AiShippingSuggestion> result =
                ai.recommend("kirim", List.of(service(1, "REG", 10_000L), service(2, "OKE", 8_000L)));

        assertEquals(1, result.size());
        assertEquals(2, result.get(0).serviceId());
    }

    @Test
    void returnsEmptyListForEmptyCatalog() throws Exception {
        assertTrue(new InMemoryShippingAiService().recommend("kirim", List.of()).isEmpty());
    }

    @Test
    void returnsCannedResponsesWhenConfigured() throws Exception {
        InMemoryShippingAiService ai = new InMemoryShippingAiService();
        ai.addCannedResponse(new AiShippingSuggestion(5, "A", "B", 2, "alasan"));

        List<AiShippingSuggestion> result = ai.recommend("kirim", List.of());

        assertEquals(1, result.size());
        assertEquals(5, result.get(0).serviceId());
    }

    @Test
    void validatesPromptAndSimulatesFailure() {
        InMemoryShippingAiService ai = new InMemoryShippingAiService();
        assertThrows(ValidationException.class, () -> ai.recommend(null, List.of()));
        assertThrows(ValidationException.class, () -> ai.recommend("  ", List.of()));

        ai.setSimulateFailure(true);
        assertThrows(DomainException.class, () -> ai.recommend("kirim", List.of()));
    }
}
