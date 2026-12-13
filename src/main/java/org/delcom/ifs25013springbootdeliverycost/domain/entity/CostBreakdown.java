package org.delcom.ifs25013springbootdeliverycost.domain.entity;

/**
 * Rincian biaya pengiriman (rupiah).
 *
 * @param chargeableKg berat yang ditagihkan (kg)
 * @param baseFee      tarif dasar layanan
 * @param weightFee    biaya berat = tarif per kg x berat tagih
 * @param insuranceFee biaya asuransi (0 jika tidak diasuransikan)
 * @param extraFee     biaya tambahan (packing kayu, jemput, dsb.)
 */
public record CostBreakdown(int chargeableKg, long baseFee, long weightFee, long insuranceFee, long extraFee) {

    /** Total biaya yang harus dibayar. */
    public long total() {
        return baseFee + weightFee + insuranceFee + extraFee;
    }
}
