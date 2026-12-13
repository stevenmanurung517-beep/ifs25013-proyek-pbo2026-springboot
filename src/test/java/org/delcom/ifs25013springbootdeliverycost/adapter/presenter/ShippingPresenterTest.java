package org.delcom.ifs25013springbootdeliverycost.adapter.presenter;

import org.delcom.ifs25013springbootdeliverycost.domain.entity.CostBreakdown;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.Parcel;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.Route;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.ServiceRef;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.Shipment;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.ShipmentEstimate;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.ShippingService;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.Tariff;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ShippingPresenterTest {

    private final ShippingPresenter presenter = new ShippingPresenter();

    @Test
    void formatsMoneyWithDotThousandsSeparator() {
        assertEquals("Rp 0", presenter.formatMoney(0));
        assertEquals("Rp 950", presenter.formatMoney(950));
        assertEquals("Rp 32.000", presenter.formatMoney(32_000));
        assertEquals("Rp 1.250.000", presenter.formatMoney(1_250_000));
    }

    @Test
    void formatsWeightDaysAndPricePerKg() {
        ShippingService service = new ShippingService(
                1, "JNE", "REG", new Tariff(2_000L, 10_000L, 30, 3), null, LocalDateTime.now());

        assertEquals("3 kg", presenter.formatKg(3));
        assertEquals("1 hari", presenter.formatDays(1));
        assertEquals("Rp 10.000 / kg", presenter.formatPricePerKg(service));
    }

    @Test
    void formatsRouteDateAndBreakdown() {
        Shipment shipment = new Shipment(new ServiceRef(1, "JNE", "REG"), new Route("Balige", "Jakarta"),
                new Parcel(2.5, 0, 0, 0, 0), new CostBreakdown(3, 2_000L, 30_000L, 1_000L, 5_000L), "");
        ShipmentEstimate estimate = new ShipmentEstimate(
                1, 1, shipment, null, LocalDateTime.of(2026, 12, 8, 14, 5));

        assertEquals("Balige → Jakarta", presenter.formatRoute(estimate));
        assertEquals("08/12/2026 14:05", presenter.formatCreatedAt(estimate));
        assertEquals("3 kg: Rp 30.000 + dasar Rp 2.000 + asuransi Rp 1.000 + tambahan Rp 5.000 = Rp 38.000",
                presenter.formatBreakdownLine(shipment.cost()));
    }

    @Test
    void buildsInitialsFromFirstTwoLettersOrDigits() {
        assertEquals("JT", presenter.initials("J&T Express"));
        assertEquals("JN", presenter.initials("JNE"));
        assertEquals("A1", presenter.initials(" a 1 "));
        assertEquals("X", presenter.initials("x"));
        assertEquals("?", presenter.initials("&&&"));
    }

    @Test
    void formatsDatesInIndonesianWithoutRelyingOnJdkLocaleData() {
        assertEquals("Sel, 15 Des 2026", presenter.formatDate(LocalDate.of(2026, 12, 15)));
        assertEquals("Min, 3 Mei 2026", presenter.formatDate(LocalDate.of(2026, 5, 3)));
        assertEquals("Sen, 4 Jan 2027", presenter.formatArrival(LocalDate.of(2026, 12, 31), 4));
    }

    @Test
    void buildsShareTextWithArrivalDate() {
        Shipment shipment = new Shipment(new ServiceRef(1, "JNE", "REG"), new Route("Balige", "Jakarta"),
                new Parcel(2.5, 0, 0, 0, 0), new CostBreakdown(3, 2_000L, 30_000L, 0L, 0L), "");
        ShipmentEstimate estimate = new ShipmentEstimate(
                1, 1, shipment, null, LocalDateTime.of(2026, 12, 12, 9, 0));

        assertEquals("Estimasi ongkir JNE REG Balige → Jakarta: Rp 32.000 (3 kg, 3 hari, perkiraan tiba Sel, 15 Des 2026)",
                presenter.formatShareText(estimate, 3));
    }
}
