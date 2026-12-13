package org.delcom.ifs25013springbootdeliverycost.domain.entity;

/**
 * Saran layanan pengiriman hasil AI sebelum disimpan sebagai estimasi.
 *
 * @param serviceId   ID layanan dari katalog yang disarankan AI
 * @param origin      kota asal
 * @param destination kota tujuan
 * @param weightKg    berat paket (kg)
 * @param reason      alasan AI memilih layanan tersebut
 */
public record AiShippingSuggestion(int serviceId, String origin, String destination, double weightKg, String reason) {

    public AiShippingSuggestion {
        if (serviceId <= 0) {
            throw new IllegalArgumentException("ID layanan tidak valid");
        }
        if (origin == null || origin.isBlank()) {
            throw new IllegalArgumentException("Kota asal tidak boleh kosong");
        }
        if (destination == null || destination.isBlank()) {
            throw new IllegalArgumentException("Kota tujuan tidak boleh kosong");
        }
        if (!Double.isFinite(weightKg) || weightKg <= 0) {
            throw new IllegalArgumentException("Berat harus lebih dari 0");
        }
        origin = origin.trim();
        destination = destination.trim();
        reason = reason == null ? "" : reason.trim();
    }
}
