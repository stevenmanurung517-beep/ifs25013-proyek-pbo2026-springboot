package org.delcom.ifs25013springbootdeliverycost.domain.entity;

import java.util.Comparator;

/**
 * Kriteria pengurutan katalog layanan pengiriman.
 */
public enum ServiceSort {
    NAME_ASC("Kurir A-Z", Comparator
            .comparing(ShippingService::label, String.CASE_INSENSITIVE_ORDER)),

    PRICE_ASC("Tarif per kg termurah", Comparator
            .comparingLong((ShippingService item) -> item.tariff().pricePerKg())
            .thenComparing(ShippingService::label, String.CASE_INSENSITIVE_ORDER)),

    PRICE_DESC("Tarif per kg termahal", Comparator
            .comparingLong((ShippingService item) -> item.tariff().pricePerKg()).reversed()
            .thenComparing(ShippingService::label, String.CASE_INSENSITIVE_ORDER)),

    FASTEST("Paling cepat", Comparator
            .comparingInt((ShippingService item) -> item.tariff().estimatedDays())
            .thenComparing(ShippingService::label, String.CASE_INSENSITIVE_ORDER));

    private final String label;
    private final Comparator<ShippingService> comparator;

    ServiceSort(String label, Comparator<ShippingService> comparator) {
        this.label = label;
        this.comparator = comparator;
    }

    public Comparator<ShippingService> comparator() {
        return comparator;
    }

    public String label() {
        return label;
    }
}
