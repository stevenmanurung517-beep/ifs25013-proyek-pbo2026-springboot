package org.delcom.ifs25013springbootdeliverycost.domain.entity;

/**
 * Paket yang akan dikirim.
 *
 * @param weightKg      berat aktual (kg)
 * @param lengthCm      panjang kemasan (cm), 0 jika tidak diisi
 * @param widthCm       lebar kemasan (cm), 0 jika tidak diisi
 * @param heightCm      tinggi kemasan (cm), 0 jika tidak diisi
 * @param declaredValue nilai barang (rupiah) untuk perhitungan asuransi
 */
public record Parcel(double weightKg, int lengthCm, int widthCm, int heightCm, long declaredValue) {

    /** Pembagi standar kurir darat untuk berat volumetrik: p x l x t / 6000. */
    public static final int VOLUMETRIC_DIVISOR = 6000;

    /** Berat aktual dibulatkan ke atas ke kilogram penuh. */
    public int actualKg() {
        return (int) Math.ceil(weightKg);
    }

    /** Berat volumetrik (p x l x t / 6000) dibulatkan ke atas; 0 jika dimensi tidak diisi. */
    public int volumetricKg() {
        long volume = (long) lengthCm * widthCm * heightCm;
        return (int) ((volume + VOLUMETRIC_DIVISOR - 1) / VOLUMETRIC_DIVISOR);
    }

    /** Berat yang ditagihkan kurir: yang terbesar antara berat aktual dan volumetrik, minimal 1 kg. */
    public int chargeableKg() {
        return Math.max(1, Math.max(actualKg(), volumetricKg()));
    }
}
