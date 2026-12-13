package org.delcom.ifs25013springbootdeliverycost.adapter.presenter;

import org.delcom.ifs25013springbootdeliverycost.domain.entity.CostBreakdown;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.ShipmentEstimate;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.ShippingService;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Presenter yang memformat data domain menjadi teks siap tampil (rupiah, berat, hari, tanggal).
 * Format output bisa diubah tanpa menyentuh domain maupun use case.
 */
public class ShippingPresenter {

    private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    /** Nama hari dan bulan ditulis sendiri agar tidak bergantung pada data locale JDK di server. */
    private static final String[] DAY_NAMES = {"Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min"};
    private static final String[] MONTH_NAMES =
            {"Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des"};

    /** Memformat rupiah dengan pemisah ribuan titik, contoh: {@code Rp 1.250.000}. */
    public String formatMoney(long amount) {
        return "Rp " + String.format(Locale.US, "%,d", amount).replace(',', '.');
    }

    /** Memformat berat tagih, contoh: {@code 3 kg}. */
    public String formatKg(int kg) {
        return kg + " kg";
    }

    /** Memformat lama pengiriman, contoh: {@code 1 hari}. */
    public String formatDays(int days) {
        return days + " hari";
    }

    /** Memformat tarif layanan, contoh: {@code Rp 10.000 / kg}. */
    public String formatPricePerKg(ShippingService service) {
        return formatMoney(service.tariff().pricePerKg()) + " / kg";
    }

    /** Memformat rute, contoh: {@code Balige → Jakarta}. */
    public String formatRoute(ShipmentEstimate estimate) {
        return estimate.shipment().route().origin() + " → " + estimate.shipment().route().destination();
    }

    /** Memformat tanggal pencatatan estimasi. */
    public String formatCreatedAt(ShipmentEstimate estimate) {
        return estimate.createdAt().format(DATE_TIME_FORMAT);
    }

    /** Ringkasan satu baris rincian biaya (berat, dasar, asuransi, tambahan, total). */
    public String formatBreakdownLine(CostBreakdown cost) {
        return cost.chargeableKg() + " kg: " + formatMoney(cost.weightFee()) + " + dasar " + formatMoney(cost.baseFee())
                + " + asuransi " + formatMoney(cost.insuranceFee()) + " + tambahan " + formatMoney(cost.extraFee())
                + " = " + formatMoney(cost.total());
    }

    /** Dua karakter awal untuk avatar/badge, contoh: {@code J&T Express} menjadi {@code JT}; {@code ?} bila kosong. */
    public String initials(String text) {
        String cleaned = text.replaceAll("[^\\p{L}\\p{N}]", "");
        if (cleaned.isEmpty()) {
            return "?";
        }
        return cleaned.substring(0, Math.min(2, cleaned.length())).toUpperCase(Locale.ROOT);
    }

    /** Memformat tanggal singkat, contoh: {@code Sel, 15 Des 2026}. */
    public String formatDate(LocalDate date) {
        return DAY_NAMES[date.getDayOfWeek().getValue() - 1] + ", " + date.getDayOfMonth() + " "
                + MONTH_NAMES[date.getMonthValue() - 1] + " " + date.getYear();
    }

    /** Perkiraan tanggal tiba bila paket dikirim pada {@code from} dan butuh {@code days} hari. */
    public String formatArrival(LocalDate from, int days) {
        return formatDate(from.plusDays(days));
    }

    /** Ringkasan satu baris yang siap disalin untuk dibagikan, contoh: "JNE REG Balige → Jakarta: Rp 32.000 ...". */
    public String formatShareText(ShipmentEstimate estimate, int days) {
        CostBreakdown cost = estimate.shipment().cost();
        return "Estimasi ongkir " + estimate.shipment().service().label() + " " + formatRoute(estimate)
                + ": " + formatMoney(cost.total()) + " (" + formatKg(cost.chargeableKg()) + ", " + formatDays(days)
                + ", perkiraan tiba " + formatArrival(estimate.createdAt().toLocalDate(), days) + ")";
    }
}
