package org.delcom.ifs25013springbootdeliverycost.domain.entity;

import java.util.Comparator;

/**
 * Kriteria pengurutan estimasi pengiriman. Setiap opsi membawa comparator dan label sendiri
 * sehingga logika pengurutan terpusat di domain.
 */
public enum ShipmentSort {
    NEWEST_FIRST("Terbaru", Comparator
            .comparing(ShipmentEstimate::createdAt, Comparator.nullsLast(Comparator.<java.time.LocalDateTime>naturalOrder()))
            .thenComparing(ShipmentEstimate::id)
            .reversed()),

    OLDEST_FIRST("Terlama", Comparator
            .comparing(ShipmentEstimate::createdAt, Comparator.nullsLast(Comparator.<java.time.LocalDateTime>naturalOrder()))
            .thenComparing(ShipmentEstimate::id)),

    COST_ASC("Biaya termurah", Comparator
            .comparingLong(ShipmentEstimate::totalCost)
            .thenComparing(ShipmentEstimate::id, Comparator.reverseOrder())),

    COST_DESC("Biaya termahal", Comparator
            .comparingLong(ShipmentEstimate::totalCost).reversed()
            .thenComparing(ShipmentEstimate::id, Comparator.reverseOrder())),

    DESTINATION_ASC("Tujuan A-Z", Comparator
            .comparing((ShipmentEstimate item) -> item.shipment().route().destination(), String.CASE_INSENSITIVE_ORDER)
            .thenComparing(ShipmentEstimate::id));

    private final String label;
    private final Comparator<ShipmentEstimate> comparator;

    ShipmentSort(String label, Comparator<ShipmentEstimate> comparator) {
        this.label = label;
        this.comparator = comparator;
    }

    public Comparator<ShipmentEstimate> comparator() {
        return comparator;
    }

    public String label() {
        return label;
    }
}
