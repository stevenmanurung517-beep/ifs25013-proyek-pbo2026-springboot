package org.delcom.ifs25013springbootdeliverycost.usecase;

/**
 * Data mentah (teks) dari form layanan pengiriman.
 *
 * @param courier       nama kurir
 * @param serviceName   nama layanan
 * @param baseFee       tarif dasar (Rp)
 * @param pricePerKg    tarif per kg (Rp)
 * @param maxWeightKg   batas berat (kg)
 * @param estimatedDays perkiraan lama pengiriman (hari)
 */
public record ServiceForm(
        String courier,
        String serviceName,
        String baseFee,
        String pricePerKg,
        String maxWeightKg,
        String estimatedDays
) {
}
