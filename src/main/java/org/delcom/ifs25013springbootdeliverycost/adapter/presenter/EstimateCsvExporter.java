package org.delcom.ifs25013springbootdeliverycost.adapter.presenter;

import org.delcom.ifs25013springbootdeliverycost.domain.entity.CostBreakdown;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.Parcel;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.Shipment;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.ShipmentEstimate;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.StringJoiner;

/**
 * Mengubah daftar estimasi menjadi teks CSV (pemisah titik koma agar langsung terbuka rapi di Excel
 * dengan pengaturan regional Indonesia). Sel yang diawali rumus dinetralkan untuk mencegah CSV injection.
 */
public class EstimateCsvExporter {

    private static final String SEPARATOR = ";";
    private static final String LINE_BREAK = "\r\n";
    private static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final String HEADER = String.join(SEPARATOR,
            "ID", "Dibuat", "Kurir", "Layanan", "Asal", "Tujuan", "Berat Aktual (kg)", "Berat Volumetrik (kg)",
            "Berat Tagih (kg)", "Tarif Dasar (Rp)", "Biaya Berat (Rp)", "Asuransi (Rp)", "Biaya Tambahan (Rp)",
            "Total (Rp)", "Catatan");

    /** Menghasilkan CSV lengkap dengan baris judul; satu baris per estimasi. */
    public String export(List<ShipmentEstimate> estimates) {
        StringBuilder csv = new StringBuilder(HEADER).append(LINE_BREAK);
        for (ShipmentEstimate estimate : estimates) {
            csv.append(row(estimate)).append(LINE_BREAK);
        }
        return csv.toString();
    }

    private static String row(ShipmentEstimate estimate) {
        Shipment shipment = estimate.shipment();
        Parcel parcel = shipment.parcel();
        CostBreakdown cost = shipment.cost();
        StringJoiner joiner = new StringJoiner(SEPARATOR);
        joiner.add(String.valueOf(estimate.id()));
        joiner.add(estimate.createdAt().format(TIMESTAMP));
        joiner.add(cell(shipment.service().courier()));
        joiner.add(cell(shipment.service().serviceName()));
        joiner.add(cell(shipment.route().origin()));
        joiner.add(cell(shipment.route().destination()));
        joiner.add(String.valueOf(parcel.actualKg()));
        joiner.add(String.valueOf(parcel.volumetricKg()));
        joiner.add(String.valueOf(cost.chargeableKg()));
        joiner.add(String.valueOf(cost.baseFee()));
        joiner.add(String.valueOf(cost.weightFee()));
        joiner.add(String.valueOf(cost.insuranceFee()));
        joiner.add(String.valueOf(cost.extraFee()));
        joiner.add(String.valueOf(cost.total()));
        joiner.add(cell(shipment.note()));
        return joiner.toString();
    }

    /** Membersihkan satu sel teks: netralkan rumus, lalu beri tanda kutip bila memuat pemisah/kutip/baris baru. */
    static String cell(String raw) {
        if (raw == null || raw.isEmpty()) {
            return "";
        }
        String safe = startsWithFormula(raw) ? "'" + raw : raw;
        boolean needsQuotes = safe.contains(SEPARATOR) || safe.contains("\"")
                || safe.contains("\n") || safe.contains("\r");
        return needsQuotes ? "\"" + safe.replace("\"", "\"\"") + "\"" : safe;
    }

    private static boolean startsWithFormula(String text) {
        char first = text.charAt(0);
        return first == '=' || first == '+' || first == '-' || first == '@';
    }
}
