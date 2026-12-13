package org.delcom.ifs25013springbootdeliverycost.adapter.presenter;

import org.delcom.ifs25013springbootdeliverycost.domain.entity.CostBreakdown;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.Parcel;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.Route;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.ServiceRef;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.Shipment;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.ShipmentEstimate;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EstimateCsvExporterTest {

    private final EstimateCsvExporter exporter = new EstimateCsvExporter();

    private static ShipmentEstimate estimate(int id, String origin, String note) {
        Shipment shipment = new Shipment(new ServiceRef(1, "J&T Express", "EZ"), new Route(origin, "Jakarta"),
                new Parcel(2.5, 50, 40, 30, 1_000_000L), new CostBreakdown(10, 2_000L, 95_000L, 2_000L, 5_000L), note);
        return new ShipmentEstimate(id, 1, shipment, null, LocalDateTime.of(2026, 12, 12, 9, 5));
    }

    @Test
    void exportsHeaderOnlyWhenThereAreNoEstimates() {
        String csv = exporter.export(List.of());

        assertTrue(csv.startsWith("ID;Dibuat;Kurir;Layanan;Asal;Tujuan;"));
        assertTrue(csv.endsWith("Catatan\r\n"));
        assertEquals(1, csv.split("\r\n").length);
    }

    @Test
    void exportsOneRowPerEstimateWithAllCostColumns() {
        String csv = exporter.export(List.of(estimate(7, "Balige", "hati-hati")));

        String[] lines = csv.split("\r\n");
        assertEquals(2, lines.length);
        assertEquals("7;2026-12-12 09:05;J&T Express;EZ;Balige;Jakarta;3;10;10;2000;95000;2000;5000;104000;hati-hati",
                lines[1]);
    }

    @Test
    void quotesCellsThatContainSeparatorQuoteOrLineBreak() {
        assertEquals("\"a;b\"", EstimateCsvExporter.cell("a;b"));
        assertEquals("\"dia bilang \"\"ya\"\"\"", EstimateCsvExporter.cell("dia bilang \"ya\""));
        assertEquals("\"baris1\nbaris2\"", EstimateCsvExporter.cell("baris1\nbaris2"));
        assertEquals("\"baris1\rbaris2\"", EstimateCsvExporter.cell("baris1\rbaris2"));
        assertEquals("biasa", EstimateCsvExporter.cell("biasa"));
    }

    @Test
    void neutralizesCellsThatLookLikeFormulas() {
        assertEquals("'=1+1", EstimateCsvExporter.cell("=1+1"));
        assertEquals("'+62812", EstimateCsvExporter.cell("+62812"));
        assertEquals("'-5", EstimateCsvExporter.cell("-5"));
        assertEquals("'@sum", EstimateCsvExporter.cell("@sum"));
        assertEquals("\"'=a;b\"", EstimateCsvExporter.cell("=a;b"));
    }

    @Test
    void treatsNullAndEmptyCellsAsBlank() {
        assertEquals("", EstimateCsvExporter.cell(null));
        assertEquals("", EstimateCsvExporter.cell(""));
    }
}
