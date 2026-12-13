package org.delcom.ifs25013springbootdeliverycost.domain.entity;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShipmentEstimateTest {

    static Shipment shipment(long insuranceFee) {
        return new Shipment(
                new ServiceRef(1, "JNE", "REG"),
                new Route("Balige", "Jakarta"),
                new Parcel(2.5, 0, 0, 0, 0),
                new CostBreakdown(3, 2_000L, 30_000L, insuranceFee, 0L),
                "catatan");
    }

    @Test
    void shipmentInsuredFlagFollowsInsuranceFee() {
        assertTrue(shipment(1_000L).insured());
        assertFalse(shipment(0L).insured());
    }

    @Test
    void estimateTotalAndWithId() {
        LocalDateTime now = LocalDateTime.now();
        ShipmentEstimate estimate = new ShipmentEstimate(0, 5, shipment(0L), "photos/a.png", now);

        assertEquals(32_000L, estimate.totalCost());
        ShipmentEstimate saved = estimate.withId(9);
        assertEquals(9, saved.id());
        assertEquals(5, saved.userId());
        assertEquals("photos/a.png", saved.photoPath());
        assertEquals(now, saved.createdAt());
        assertEquals(0, estimate.id());
    }

    @Test
    void serviceRefLabel() {
        assertEquals("JNE REG", new ServiceRef(1, "JNE", "REG").label());
    }
}
