package org.delcom.ifs25013springbootdeliverycost.domain.entity;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ShipmentSortTest {

    private static ShipmentEstimate estimate(int id, String destination, long weightFee, LocalDateTime createdAt) {
        Shipment shipment = new Shipment(
                new ServiceRef(1, "JNE", "REG"),
                new Route("Balige", destination),
                new Parcel(1, 0, 0, 0, 0),
                new CostBreakdown(1, 0L, weightFee, 0L, 0L),
                "");
        return new ShipmentEstimate(id, 1, shipment, null, createdAt);
    }

    private static List<Integer> ids(ShipmentSort sort, List<ShipmentEstimate> items) {
        List<ShipmentEstimate> copy = new ArrayList<>(items);
        copy.sort(sort.comparator());
        return copy.stream().map(ShipmentEstimate::id).toList();
    }

    private final LocalDateTime base = LocalDateTime.of(2026, 12, 1, 10, 0);

    private List<ShipmentEstimate> sample() {
        return List.of(
                estimate(1, "medan", 30_000L, base),
                estimate(2, "Bandung", 10_000L, base.plusHours(2)),
                estimate(3, "Jakarta", 10_000L, base.plusHours(1)),
                estimate(4, "Aceh", 50_000L, base.plusHours(1)),
                estimate(5, "Padang", 20_000L, null));
    }

    @Test
    void newestFirst() {
        assertEquals(List.of(5, 2, 4, 3, 1), ids(ShipmentSort.NEWEST_FIRST, sample()));
    }

    @Test
    void oldestFirst() {
        assertEquals(List.of(1, 3, 4, 2, 5), ids(ShipmentSort.OLDEST_FIRST, sample()));
    }

    @Test
    void costAscendingBreaksTiesWithNewestId() {
        assertEquals(List.of(3, 2, 5, 1, 4), ids(ShipmentSort.COST_ASC, sample()));
    }

    @Test
    void costDescendingBreaksTiesWithNewestId() {
        assertEquals(List.of(4, 1, 5, 3, 2), ids(ShipmentSort.COST_DESC, sample()));
    }

    @Test
    void destinationAscendingIgnoresCase() {
        assertEquals(List.of(4, 2, 3, 1, 5), ids(ShipmentSort.DESTINATION_ASC, sample()));
    }

    @Test
    void labels() {
        assertEquals("Terbaru", ShipmentSort.NEWEST_FIRST.label());
        assertEquals("Terlama", ShipmentSort.OLDEST_FIRST.label());
        assertEquals("Biaya termurah", ShipmentSort.COST_ASC.label());
        assertEquals("Biaya termahal", ShipmentSort.COST_DESC.label());
        assertEquals("Tujuan A-Z", ShipmentSort.DESTINATION_ASC.label());
    }
}
