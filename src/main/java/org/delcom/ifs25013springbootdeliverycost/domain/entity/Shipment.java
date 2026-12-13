package org.delcom.ifs25013springbootdeliverycost.domain.entity;

/**
 * Detail sebuah pengiriman yang dihitung: layanan, rute, paket, rincian biaya, dan catatan.
 *
 * @param service layanan yang dipakai
 * @param route   rute asal-tujuan
 * @param parcel  paket
 * @param cost    rincian biaya
 * @param note    catatan pengguna (boleh kosong)
 */
public record Shipment(ServiceRef service, Route route, Parcel parcel, CostBreakdown cost, String note) {

    /** Apakah paket diasuransikan (biaya asuransi lebih dari 0). */
    public boolean insured() {
        return cost.insuranceFee() > 0;
    }
}
