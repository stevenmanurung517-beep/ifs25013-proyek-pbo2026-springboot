package org.delcom.ifs25013springbootdeliverycost.usecase;

import org.delcom.ifs25013springbootdeliverycost.adapter.repository.ShipmentEstimateRepository;
import org.delcom.ifs25013springbootdeliverycost.adapter.repository.ShippingServiceRepository;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.CostBreakdown;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.Parcel;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.Route;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.ServiceRef;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.ServiceSort;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.Shipment;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.ShipmentEstimate;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.ShippingService;
import org.delcom.ifs25013springbootdeliverycost.domain.exception.EntityNotFoundException;
import org.delcom.ifs25013springbootdeliverycost.domain.exception.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShippingServiceUseCaseTest {

    private ShippingServiceRepository serviceRepository;
    private ShipmentEstimateRepository estimateRepository;
    private ShippingServiceUseCase useCase;

    @BeforeEach
    void setUp() {
        serviceRepository = new ShippingServiceRepository();
        estimateRepository = new ShipmentEstimateRepository();
        useCase = new ShippingServiceUseCase(serviceRepository, estimateRepository);
    }

    private static ServiceForm form(String courier, String name) {
        return new ServiceForm(courier, name, "2000", "10.000", "30", "3");
    }

    @Test
    void addStoresTrimmedValidService() throws Exception {
        ShippingService saved = useCase.add(new ServiceForm(" JNE ", " REG ", "2.000", "10000", "30", "3"), "services/a.png");

        assertEquals(1, saved.id());
        assertEquals("JNE", saved.courier());
        assertEquals("REG", saved.serviceName());
        assertEquals(2_000L, saved.tariff().baseFee());
        assertEquals(10_000L, saved.tariff().pricePerKg());
        assertEquals(30, saved.tariff().maxWeightKg());
        assertEquals(3, saved.tariff().estimatedDays());
        assertEquals("services/a.png", saved.imagePath());
        assertEquals(1, useCase.get(1).id());
    }

    @Test
    void addRejectsDuplicateAndInvalidInput() throws Exception {
        useCase.add(form("JNE", "REG"), null);

        ValidationException duplicate =
                assertThrows(ValidationException.class, () -> useCase.add(form("jne", "reg"), null));
        assertEquals("Layanan jne reg sudah ada di katalog", duplicate.getMessage());

        assertThrows(ValidationException.class, () -> useCase.add(form(" ", "REG"), null));
        assertThrows(ValidationException.class, () -> useCase.add(form("JNE", null), null));
        assertThrows(ValidationException.class,
                () -> useCase.add(new ServiceForm("A", "B", "x", "10000", "30", "3"), null));
        assertThrows(ValidationException.class,
                () -> useCase.add(new ServiceForm("A", "B", "0", "0", "30", "3"), null));
        assertThrows(ValidationException.class,
                () -> useCase.add(new ServiceForm("A", "B", "0", "abc", "30", "3"), null));
        assertThrows(ValidationException.class,
                () -> useCase.add(new ServiceForm("A", "B", "0", "9000", "0", "3"), null));
        assertThrows(ValidationException.class,
                () -> useCase.add(new ServiceForm("A", "B", "0", "9000", "20000", "3"), null));
        assertThrows(ValidationException.class,
                () -> useCase.add(new ServiceForm("A", "B", "0", "9000", "30", "0"), null));
        assertThrows(ValidationException.class,
                () -> useCase.add(new ServiceForm("A", "B", "0", "9000", "30", "400"), null));
        assertEquals(1, serviceRepository.findAll().size());
    }

    @Test
    void updateChangesTariffAndKeepsOrReplacesImage() throws Exception {
        ShippingService saved = useCase.add(form("JNE", "REG"), "services/a.png");

        ShippingService kept = useCase.update(saved.id(),
                new ServiceForm("JNE", "REG", "3000", "12000", "40", "2"), null);
        assertEquals("services/a.png", kept.imagePath());
        assertEquals(12_000L, useCase.get(saved.id()).tariff().pricePerKg());

        ShippingService replaced = useCase.update(saved.id(),
                new ServiceForm("JNE", "REG", "3000", "12000", "40", "2"), "services/b.png");
        assertEquals("services/b.png", replaced.imagePath());
        assertEquals("services/b.png", useCase.get(saved.id()).imagePath());
    }

    @Test
    void updateChecksDuplicatesAndExistence() throws Exception {
        ShippingService reg = useCase.add(form("JNE", "REG"), null);
        useCase.add(form("JNE", "YES"), null);

        ValidationException duplicate = assertThrows(ValidationException.class,
                () -> useCase.update(reg.id(), form("JNE", "YES"), null));
        assertEquals("Layanan JNE YES sudah ada di katalog", duplicate.getMessage());

        // nama sendiri tidak dianggap duplikat; nama baru yang belum dipakai juga boleh
        useCase.update(reg.id(), form("jne", "reg"), null);
        useCase.update(reg.id(), form("JNE", "OKE"), null);
        assertEquals("OKE", useCase.get(reg.id()).serviceName());

        assertThrows(EntityNotFoundException.class, () -> useCase.update(99, form("A", "B"), null));
        assertThrows(ValidationException.class, () -> useCase.update(reg.id(), form(" ", "B"), null));
    }

    @Test
    void removeDeletesUnusedServiceOnly() throws Exception {
        ShippingService unused = useCase.add(form("JNE", "REG"), null);
        ShippingService used = useCase.add(form("JNE", "YES"), null);
        estimateRepository.save(new ShipmentEstimate(0, 1, new Shipment(
                new ServiceRef(used.id(), "JNE", "YES"), new Route("A", "B"), new Parcel(1, 0, 0, 0, 0),
                new CostBreakdown(1, 0L, 1L, 0L, 0L), ""), null, LocalDateTime.now()));

        ValidationException inUse = assertThrows(ValidationException.class, () -> useCase.remove(used.id()));
        assertEquals("Layanan masih dipakai 1 estimasi dan tidak dapat dihapus", inUse.getMessage());
        assertEquals(2, serviceRepository.findAll().size());

        useCase.remove(unused.id());
        assertEquals(1, serviceRepository.findAll().size());
        assertThrows(EntityNotFoundException.class, () -> useCase.remove(unused.id()));
    }

    @Test
    void listSearchesAndSorts() throws Exception {
        useCase.add(new ServiceForm("JNE", "REG", "0", "10000", "30", "3"), null);
        useCase.add(new ServiceForm("SiCepat", "BEST", "0", "15000", "30", "1"), null);
        useCase.add(new ServiceForm("AnterAja", "Reguler", "0", "9000", "30", "4"), null);

        assertEquals(List.of("AnterAja Reguler", "JNE REG", "SiCepat BEST"),
                useCase.list(null, null).stream().map(ShippingService::label).toList());
        assertEquals(List.of("AnterAja Reguler", "JNE REG", "SiCepat BEST"),
                useCase.list("  ", ServiceSort.PRICE_ASC).stream().map(ShippingService::label).toList());
        assertEquals(List.of("SiCepat BEST"),
                useCase.list(" sicepat ", ServiceSort.FASTEST).stream().map(ShippingService::label).toList());
        assertTrue(useCase.list("tidak ada", null).isEmpty());
    }

    @Test
    void couriersAndSummary() throws Exception {
        assertEquals(0, useCase.summary().totalServices());
        useCase.add(form("SiCepat", "REG"), null);
        useCase.add(form("JNE", "REG"), null);
        useCase.add(form("JNE", "YES"), null);

        assertEquals(List.of("JNE", "SiCepat"), useCase.listCouriers());
        ShippingServiceUseCase.Summary summary = useCase.summary();
        assertEquals(3, summary.totalServices());
        assertEquals(2, summary.totalCouriers());
    }

    @Test
    void getThrowsWhenMissing() {
        EntityNotFoundException exception = assertThrows(EntityNotFoundException.class, () -> useCase.get(5));
        assertEquals(5, exception.getId());
    }

    @Test
    void seedDefaultsOnlyWhenCatalogIsEmpty() throws Exception {
        assertEquals(8, useCase.seedDefaultsIfEmpty());
        assertEquals(8, serviceRepository.findAll().size());
        assertNull(serviceRepository.findAll().get(0).imagePath());

        assertEquals(0, useCase.seedDefaultsIfEmpty());
        assertEquals(8, serviceRepository.findAll().size());
    }
}
