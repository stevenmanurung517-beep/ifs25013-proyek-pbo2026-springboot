package org.delcom.ifs25013springbootdeliverycost.domain.entity;

/**
 * Tarif sebuah layanan pengiriman.
 *
 * @param baseFee       tarif dasar per paket (rupiah)
 * @param pricePerKg    tarif per kilogram (rupiah)
 * @param maxWeightKg   batas berat tagih layanan (kg)
 * @param estimatedDays perkiraan lama pengiriman (hari)
 */
public record Tariff(long baseFee, long pricePerKg, int maxWeightKg, int estimatedDays) {
}
