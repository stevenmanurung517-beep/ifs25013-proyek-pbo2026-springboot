package org.delcom.ifs25013springbootdeliverycost.domain.entity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ParcelTest {

    @Test
    void actualWeightIsRoundedUp() {
        assertEquals(2, new Parcel(2.0, 0, 0, 0, 0).actualKg());
        assertEquals(3, new Parcel(2.1, 0, 0, 0, 0).actualKg());
        assertEquals(1, new Parcel(0.2, 0, 0, 0, 0).actualKg());
    }

    @Test
    void volumetricWeightUsesDivisor6000() {
        assertEquals(0, new Parcel(1, 0, 0, 0, 0).volumetricKg());
        assertEquals(1, new Parcel(1, 30, 20, 10, 0).volumetricKg());
        assertEquals(2, new Parcel(1, 31, 20, 10, 0).volumetricKg());
        assertEquals(10, new Parcel(1, 50, 40, 30, 0).volumetricKg());
    }

    @Test
    void chargeableWeightIsTheLargerOfActualAndVolumetricWithMinimumOneKg() {
        assertEquals(1, new Parcel(0.2, 0, 0, 0, 0).chargeableKg());
        assertEquals(10, new Parcel(1, 50, 40, 30, 0).chargeableKg());
        assertEquals(8, new Parcel(8, 30, 20, 10, 0).chargeableKg());
        assertEquals(3, new Parcel(2.5, 0, 0, 0, 0).chargeableKg());
    }
}
