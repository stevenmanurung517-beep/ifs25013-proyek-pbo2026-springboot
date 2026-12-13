package org.delcom.ifs25013springbootdeliverycost.domain.entity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AiShippingSuggestionTest {

    @Test
    void trimsTextAndKeepsValues() {
        AiShippingSuggestion suggestion = new AiShippingSuggestion(2, "  Balige ", " Jakarta  ", 2.5, "  murah ");
        assertEquals(2, suggestion.serviceId());
        assertEquals("Balige", suggestion.origin());
        assertEquals("Jakarta", suggestion.destination());
        assertEquals(2.5, suggestion.weightKg(), 0.0001);
        assertEquals("murah", suggestion.reason());
    }

    @Test
    void nullReasonBecomesEmpty() {
        assertEquals("", new AiShippingSuggestion(1, "A", "B", 1, null).reason());
    }

    @Test
    void rejectsInvalidValues() {
        assertThrows(IllegalArgumentException.class, () -> new AiShippingSuggestion(0, "A", "B", 1, "r"));
        assertThrows(IllegalArgumentException.class, () -> new AiShippingSuggestion(1, null, "B", 1, "r"));
        assertThrows(IllegalArgumentException.class, () -> new AiShippingSuggestion(1, "  ", "B", 1, "r"));
        assertThrows(IllegalArgumentException.class, () -> new AiShippingSuggestion(1, "A", null, 1, "r"));
        assertThrows(IllegalArgumentException.class, () -> new AiShippingSuggestion(1, "A", " ", 1, "r"));
        assertThrows(IllegalArgumentException.class, () -> new AiShippingSuggestion(1, "A", "B", 0, "r"));
        assertThrows(IllegalArgumentException.class, () -> new AiShippingSuggestion(1, "A", "B", Double.NaN, "r"));
        assertThrows(IllegalArgumentException.class,
                () -> new AiShippingSuggestion(1, "A", "B", Double.POSITIVE_INFINITY, "r"));
    }
}
