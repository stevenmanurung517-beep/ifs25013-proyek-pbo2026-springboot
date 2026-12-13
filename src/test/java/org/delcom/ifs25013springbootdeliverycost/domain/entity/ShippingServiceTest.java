package org.delcom.ifs25013springbootdeliverycost.domain.entity;

import org.delcom.ifs25013springbootdeliverycost.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ShippingServiceTest {

    private static ShippingService jneReg() {
        return new ShippingService(0, "JNE", "REG", new Tariff(2_000L, 10_000L, 30, 3), null, LocalDateTime.now());
    }

    @Test
    void labelAndWithId() {
        ShippingService service = jneReg();
        assertEquals("JNE REG", service.label());

        ShippingService saved = service.withId(7);
        assertEquals(7, saved.id());
        assertEquals("JNE", saved.courier());
        assertEquals("REG", saved.serviceName());
        assertNull(saved.imagePath());
        assertEquals(3, saved.tariff().estimatedDays());
        assertEquals(0, service.id());
    }

    @Test
    void quoteWithoutInsurance() throws Exception {
        CostBreakdown cost = jneReg().quote(new Parcel(2.5, 0, 0, 0, 0), false, 5_000L);

        assertEquals(3, cost.chargeableKg());
        assertEquals(2_000L, cost.baseFee());
        assertEquals(30_000L, cost.weightFee());
        assertEquals(0L, cost.insuranceFee());
        assertEquals(5_000L, cost.extraFee());
        assertEquals(37_000L, cost.total());
    }

    @Test
    void quoteUsesVolumetricWeightWhenLarger() throws Exception {
        CostBreakdown cost = jneReg().quote(new Parcel(1, 50, 40, 30, 0), false, 0L);
        assertEquals(10, cost.chargeableKg());
        assertEquals(100_000L, cost.weightFee());
    }

    @Test
    void quoteWithInsuranceUsesMinimumAndPercentage() throws Exception {
        CostBreakdown small = jneReg().quote(new Parcel(1, 0, 0, 0, 100_000L), true, 0L);
        assertEquals(ShippingService.MIN_INSURANCE_FEE, small.insuranceFee());

        CostBreakdown large = jneReg().quote(new Parcel(1, 0, 0, 0, 5_000_000L), true, 0L);
        assertEquals(10_000L, large.insuranceFee());
    }

    @Test
    void insuranceRoundsUp() {
        assertEquals(2_000L, ShippingService.insuranceFor(1_000_000L));
        assertEquals(2_001L, ShippingService.insuranceFor(1_000_001L));
        assertEquals(1_000L, ShippingService.insuranceFor(0L));
    }

    @Test
    void quoteRejectsOverweightParcel() {
        ValidationException exception = assertThrows(ValidationException.class,
                () -> jneReg().quote(new Parcel(31, 0, 0, 0, 0), false, 0L));
        assertEquals("Berat melebihi batas layanan (maks 30 kg)", exception.getMessage());
    }

    @Test
    void quoteAcceptsWeightExactlyAtLimit() throws Exception {
        assertEquals(30, jneReg().quote(new Parcel(30, 0, 0, 0, 0), false, 0L).chargeableKg());
    }
}
