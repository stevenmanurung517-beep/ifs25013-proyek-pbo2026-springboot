package org.delcom.ifs25013springbootdeliverycost.adapter.repository;

import org.delcom.ifs25013springbootdeliverycost.domain.entity.CostBreakdown;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.Parcel;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.Route;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.ServiceRef;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.Shipment;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.ShipmentEstimate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShipmentEstimateRepositoryTest {

    private ShipmentEstimateRepository repository;

    @BeforeEach
    void setUp() {
        repository = new ShipmentEstimateRepository();
    }

    private static ShipmentEstimate estimate(int userId, int serviceId) {
        Shipment shipment = new Shipment(new ServiceRef(serviceId, "JNE", "REG"), new Route("A", "B"),
                new Parcel(1, 0, 0, 0, 0), new CostBreakdown(1, 0L, 10_000L, 0L, 0L), "");
        return new ShipmentEstimate(0, userId, shipment, null, LocalDateTime.now());
    }

    @Test
    void saveFindAndCount() {
        ShipmentEstimate first = repository.save(estimate(1, 5));
        repository.save(estimate(1, 6));
        repository.save(estimate(2, 5));

        assertEquals(1, first.id());
        assertEquals(3, repository.findAll().size());
        assertEquals(2, repository.findByUserId(1).size());
        assertTrue(repository.findByUserId(9).isEmpty());
        assertEquals(2, repository.countByServiceId(5));
        assertEquals(0, repository.countByServiceId(99));
    }

    @Test
    void updateReplacesAndDeleteRemoves() {
        ShipmentEstimate saved = repository.save(estimate(1, 5));
        repository.update(new ShipmentEstimate(saved.id(), 1, saved.shipment(), "photos/a.png", saved.createdAt()));

        assertEquals("photos/a.png", repository.findById(saved.id()).orElseThrow().photoPath());
        assertEquals(1, repository.findAll().size());
        assertTrue(repository.deleteById(saved.id()));
        assertTrue(repository.findAll().isEmpty());
    }
}
