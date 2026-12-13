package org.delcom.ifs25013springbootdeliverycost.domain.entity;

import org.delcom.ifs25013springbootdeliverycost.domain.exception.ValidationException;

import java.time.LocalDateTime;

/**
 * Layanan pengiriman milik sebuah kurir (mis. JNE REG, J&amp;T EZ) beserta tarifnya.
 * Aturan perhitungan biaya berada di sini agar mudah diuji tanpa framework apa pun.
 *
 * @param id          ID unik layanan (0 untuk layanan yang belum disimpan)
 * @param courier     nama kurir
 * @param serviceName nama layanan
 * @param tariff      tarif layanan
 * @param imagePath   path relatif logo/gambar layanan (opsional)
 * @param updatedAt   waktu terakhir diubah
 */
public record ShippingService(
        int id,
        String courier,
        String serviceName,
        Tariff tariff,
        String imagePath,
        LocalDateTime updatedAt
) {

    /** Biaya minimum asuransi (rupiah). */
    public static final long MIN_INSURANCE_FEE = 1_000L;

    /** Tarif asuransi: 2 per mil (0,2%) dari nilai barang. */
    public static final long INSURANCE_PER_MILLE = 2L;

    /** Label ringkas untuk UI, contoh: {@code JNE REG}. */
    public String label() {
        return courier + " " + serviceName;
    }

    /** Salinan dengan ID baru (dipakai repository setelah menyimpan). */
    public ShippingService withId(int newId) {
        return new ShippingService(newId, courier, serviceName, tariff, imagePath, updatedAt);
    }

    /**
     * Menghitung biaya pengiriman paket untuk layanan ini.
     *
     * @param parcel   paket yang dikirim
     * @param insured  apakah paket diasuransikan
     * @param extraFee biaya tambahan (rupiah)
     * @return rincian biaya
     * @throws ValidationException jika berat tagih melebihi batas layanan
     */
    public CostBreakdown quote(Parcel parcel, boolean insured, long extraFee) throws ValidationException {
        int kg = parcel.chargeableKg();
        if (kg > tariff.maxWeightKg()) {
            throw new ValidationException("Berat melebihi batas layanan (maks " + tariff.maxWeightKg() + " kg)");
        }
        long insuranceFee = insured ? insuranceFor(parcel.declaredValue()) : 0L;
        return new CostBreakdown(kg, tariff.baseFee(), tariff.pricePerKg() * kg, insuranceFee, extraFee);
    }

    /** Biaya asuransi untuk nilai barang tertentu: 0,2% dibulatkan ke atas, minimal Rp 1.000. */
    static long insuranceFor(long declaredValue) {
        long percentage = (declaredValue * INSURANCE_PER_MILLE + 999L) / 1000L;
        return Math.max(MIN_INSURANCE_FEE, percentage);
    }
}
