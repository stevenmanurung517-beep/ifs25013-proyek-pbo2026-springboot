package org.delcom.ifs25013springbootdeliverycost.adapter.repository;

import org.delcom.ifs25013springbootdeliverycost.domain.entity.ShippingService;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.Tariff;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShippingServiceRepositoryTest {

    private ShippingServiceRepository repository;

    @BeforeEach
    void setUp() {
        repository = new ShippingServiceRepository();
    }

    private static ShippingService service(String courier, String name) {
        return new ShippingService(0, courier, name, new Tariff(0L, 1_000L, 10, 2), null, LocalDateTime.now());
    }

    @Test
    void saveAssignsIncrementingIdsAndFinds() {
        ShippingService first = repository.save(service("JNE", "REG"));
        ShippingService second = repository.save(service("JNE", "YES"));

        assertEquals(1, first.id());
        assertEquals(2, second.id());
        assertEquals(2, repository.findAll().size());
        assertTrue(repository.findById(2).isPresent());
        assertTrue(repository.findByCourierAndName("jne", "reg").isPresent());
        assertTrue(repository.findByCourierAndName("jne", "oke").isEmpty());
        assertTrue(repository.findByCourierAndName("sicepat", "reg").isEmpty());
    }

    @Test
    void updateReplacesAndDeleteRemoves() {
        ShippingService saved = repository.save(service("JNE", "REG"));
        repository.update(new ShippingService(saved.id(), "JNE", "OKE", saved.tariff(), "a.png", saved.updatedAt()));

        assertEquals("OKE", repository.findById(saved.id()).orElseThrow().serviceName());
        assertEquals(1, repository.findAll().size());
        assertTrue(repository.deleteById(saved.id()));
        assertTrue(repository.findAll().isEmpty());
    }
}
