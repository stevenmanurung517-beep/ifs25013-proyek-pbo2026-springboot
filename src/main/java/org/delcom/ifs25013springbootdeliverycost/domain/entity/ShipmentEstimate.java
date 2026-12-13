package org.delcom.ifs25013springbootdeliverycost.domain.entity;

import java.time.LocalDateTime;

/**
 * Hasil simulasi biaya pengiriman milik seorang pengguna.
 *
 * @param id        ID unik (0 jika belum disimpan)
 * @param userId    pemilik estimasi
 * @param shipment  detail pengiriman
 * @param photoPath path relatif foto barang (opsional)
 * @param createdAt waktu estimasi dibuat
 */
public record ShipmentEstimate(int id, int userId, Shipment shipment, String photoPath, LocalDateTime createdAt) {

    /** Total biaya estimasi (rupiah). */
    public long totalCost() {
        return shipment.cost().total();
    }

    /** Salinan dengan ID baru (dipakai repository setelah menyimpan). */
    public ShipmentEstimate withId(int newId) {
        return new ShipmentEstimate(newId, userId, shipment, photoPath, createdAt);
    }
}
