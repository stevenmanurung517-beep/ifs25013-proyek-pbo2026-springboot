package org.delcom.ifs25013springbootdeliverycost.domain.entity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CostBreakdownTest {

    @Test
    void totalAddsAllComponents() {
        CostBreakdown cost = new CostBreakdown(3, 2_000L, 30_000L, 1_000L, 5_000L);
        assertEquals(38_000L, cost.total());
        assertEquals(3, cost.chargeableKg());
    }
}
