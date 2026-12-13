package org.delcom.ifs25013springbootdeliverycost.domain.entity;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ServiceSortTest {

    private static ShippingService service(int id, String courier, String name, long perKg, int days) {
        return new ShippingService(id, courier, name, new Tariff(0L, perKg, 30, days), null, LocalDateTime.now());
    }

    private static List<Integer> ids(ServiceSort sort) {
        List<ShippingService> items = new ArrayList<>(List.of(
                service(1, "JNE", "YES", 22_000L, 1),
                service(2, "jne", "REG", 10_000L, 3),
                service(3, "SiCepat", "REG", 10_000L, 3),
                service(4, "AnterAja", "Reguler", 9_000L, 4)));
        items.sort(sort.comparator());
        return items.stream().map(ShippingService::id).toList();
    }

    @Test
    void nameAscending() {
        assertEquals(List.of(4, 2, 1, 3), ids(ServiceSort.NAME_ASC));
    }

    @Test
    void priceAscendingBreaksTiesByLabel() {
        assertEquals(List.of(4, 2, 3, 1), ids(ServiceSort.PRICE_ASC));
    }

    @Test
    void priceDescendingBreaksTiesByLabel() {
        assertEquals(List.of(1, 2, 3, 4), ids(ServiceSort.PRICE_DESC));
    }

    @Test
    void fastestBreaksTiesByLabel() {
        assertEquals(List.of(1, 2, 3, 4), ids(ServiceSort.FASTEST));
    }

    @Test
    void labels() {
        assertEquals("Kurir A-Z", ServiceSort.NAME_ASC.label());
        assertEquals("Tarif per kg termurah", ServiceSort.PRICE_ASC.label());
        assertEquals("Tarif per kg termahal", ServiceSort.PRICE_DESC.label());
        assertEquals("Paling cepat", ServiceSort.FASTEST.label());
    }
}
