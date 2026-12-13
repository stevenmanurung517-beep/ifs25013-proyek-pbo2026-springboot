package org.delcom.ifs25013springbootdeliverycost.usecase;

/**
 * Data mentah (teks) dari form kalkulator. Parsing dan validasi dilakukan oleh use case.
 *
 * @param origin        kota asal
 * @param destination   kota tujuan
 * @param weight        berat (kg)
 * @param length        panjang kemasan (cm), opsional
 * @param width         lebar kemasan (cm), opsional
 * @param height        tinggi kemasan (cm), opsional
 * @param declaredValue nilai barang (Rp), wajib bila diasuransikan
 * @param insured       apakah paket diasuransikan
 * @param extraFee      biaya tambahan (Rp), opsional
 * @param note          catatan, opsional
 */
public record ShipmentRequest(
        String origin,
        String destination,
        String weight,
        String length,
        String width,
        String height,
        String declaredValue,
        boolean insured,
        String extraFee,
        String note
) {

    /** Request minimal (hanya berat) untuk perbandingan cepat. */
    public static ShipmentRequest ofWeight(String origin, String destination, String weight, String note) {
        return new ShipmentRequest(origin, destination, weight, "", "", "", "", false, "", note);
    }
}
