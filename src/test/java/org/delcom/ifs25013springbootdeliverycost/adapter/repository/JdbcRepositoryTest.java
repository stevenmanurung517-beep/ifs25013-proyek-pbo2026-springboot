package org.delcom.ifs25013springbootdeliverycost.adapter.repository;

import org.delcom.ifs25013springbootdeliverycost.domain.entity.CostBreakdown;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.Parcel;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.Role;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.Route;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.ServiceRef;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.Shipment;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.ShipmentEstimate;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.ShippingService;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.Tariff;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.User;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JdbcRepositoryTest {

    private JdbcUserRepository userRepository;
    private JdbcShippingServiceRepository serviceRepository;
    private JdbcShipmentEstimateRepository estimateRepository;

    @BeforeEach
    void setUp() {
        DataSource dataSource = createDataSource();
        SchemaInitializer.initialize(dataSource);
        SchemaInitializer.initialize(dataSource); // idempoten: aman dijalankan berulang
        userRepository = new JdbcUserRepository(dataSource);
        serviceRepository = new JdbcShippingServiceRepository(dataSource);
        estimateRepository = new JdbcShipmentEstimateRepository(dataSource);
    }

    private DataSource createDataSource() {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:jdbc_repo_" + System.nanoTime() + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE");
        dataSource.setUser("sa");
        dataSource.setPassword("");
        return dataSource;
    }

    private static ShippingService newService(String courier, String name, long perKg) {
        return new ShippingService(0, courier, name, new Tariff(2_000L, perKg, 30, 3), null,
                LocalDateTime.of(2026, 12, 1, 8, 0));
    }

    private static ShipmentEstimate newEstimate(int userId, ShippingService service, String destination,
                                                LocalDateTime createdAt) {
        Shipment shipment = new Shipment(
                new ServiceRef(service.id(), service.courier(), service.serviceName()),
                new Route("Balige", destination),
                new Parcel(2.5, 30, 20, 10, 1_500_000L),
                new CostBreakdown(3, 2_000L, 30_000L, 3_000L, 5_000L),
                "hati-hati");
        return new ShipmentEstimate(0, userId, shipment, null, createdAt);
    }

    @Test
    void userCrudAndFinders() {
        User saved = userRepository.saveNew("andi", "hash", "Andi", Role.USER);
        assertTrue(saved.getId() > 0);

        assertTrue(userRepository.findByUsername("ANDI").isPresent());
        assertEquals(1, userRepository.findAll().size());
        assertTrue(userRepository.findById(saved.getId()).isPresent());
        assertEquals(1, userRepository.findBy(user -> user.getUsername().equals("andi")).size());

        saved.changeFullName("Andi Baru");
        saved.changePasswordHash("hash2");
        saved.changePhotoPath("profiles/a.png");
        userRepository.update(saved);
        User reloaded = userRepository.findById(saved.getId()).orElseThrow();
        assertEquals("Andi Baru", reloaded.getFullName());
        assertEquals("hash2", reloaded.getPasswordHash());
        assertEquals("profiles/a.png", reloaded.getPhotoPath());
        assertEquals(Role.USER, reloaded.getRole());

        User viaSave = userRepository.save(new User(0, "budi", "h", "Budi", Role.ADMIN, null));
        assertTrue(viaSave.getId() > 0);
        assertEquals(Role.ADMIN, viaSave.getRole());

        assertTrue(userRepository.deleteById(viaSave.getId()));
        assertFalse(userRepository.deleteById(viaSave.getId()));
        assertTrue(userRepository.findByUsername("tidakada").isEmpty());
        assertTrue(userRepository.findById(999).isEmpty());
    }

    @Test
    void shippingServiceCrudAndFinders() {
        ShippingService reg = serviceRepository.save(newService("JNE", "REG", 10_000L));
        ShippingService best = serviceRepository.save(newService("SiCepat", "BEST", 15_000L));
        assertTrue(reg.id() > 0);
        assertTrue(best.id() > reg.id());

        List<ShippingService> all = serviceRepository.findAll();
        assertEquals(2, all.size());
        assertEquals("JNE", all.get(0).courier());

        ShippingService found = serviceRepository.findById(reg.id()).orElseThrow();
        assertEquals("REG", found.serviceName());
        assertEquals(2_000L, found.tariff().baseFee());
        assertEquals(10_000L, found.tariff().pricePerKg());
        assertEquals(30, found.tariff().maxWeightKg());
        assertEquals(3, found.tariff().estimatedDays());
        assertNull(found.imagePath());
        assertEquals(LocalDateTime.of(2026, 12, 1, 8, 0), found.updatedAt());

        assertTrue(serviceRepository.findByCourierAndName("jne", "reg").isPresent());
        assertTrue(serviceRepository.findByCourierAndName("jne", "yes").isEmpty());
        assertTrue(serviceRepository.findByCourierAndName("anteraja", "reg").isEmpty());
        assertTrue(serviceRepository.findById(999).isEmpty());
        assertEquals(1, serviceRepository.findBy(item -> item.courier().equals("SiCepat")).size());

        serviceRepository.update(new ShippingService(reg.id(), "JNE", "OKE", new Tariff(1_000L, 8_000L, 20, 5),
                "services/jne.png", LocalDateTime.of(2026, 12, 2, 9, 30)));
        ShippingService updated = serviceRepository.findById(reg.id()).orElseThrow();
        assertEquals("OKE", updated.serviceName());
        assertEquals(8_000L, updated.tariff().pricePerKg());
        assertEquals(20, updated.tariff().maxWeightKg());
        assertEquals(5, updated.tariff().estimatedDays());
        assertEquals("services/jne.png", updated.imagePath());

        assertTrue(serviceRepository.deleteById(reg.id()));
        assertFalse(serviceRepository.deleteById(reg.id()));
        assertEquals(1, serviceRepository.findAll().size());
    }

    @Test
    void shipmentEstimateCrudAndFinders() {
        User owner = userRepository.saveNew("owner", "hash", "Owner", Role.USER);
        User other = userRepository.saveNew("other", "hash", "Other", Role.USER);
        ShippingService reg = serviceRepository.save(newService("JNE", "REG", 10_000L));
        ShippingService best = serviceRepository.save(newService("SiCepat", "BEST", 15_000L));
        LocalDateTime base = LocalDateTime.of(2026, 12, 3, 10, 0);

        ShipmentEstimate first = estimateRepository.save(newEstimate(owner.getId(), reg, "Jakarta", base));
        ShipmentEstimate second = estimateRepository.save(newEstimate(owner.getId(), best, "Medan", base.plusHours(1)));
        estimateRepository.save(newEstimate(other.getId(), reg, "Bandung", base.plusHours(2)));
        assertTrue(first.id() > 0);

        assertEquals(3, estimateRepository.findAll().size());
        assertEquals("Bandung", estimateRepository.findAll().get(0).shipment().route().destination());
        List<ShipmentEstimate> mine = estimateRepository.findByUserId(owner.getId());
        assertEquals(2, mine.size());
        assertEquals(second.id(), mine.get(0).id());
        assertTrue(estimateRepository.findByUserId(999).isEmpty());
        assertEquals(2, estimateRepository.countByServiceId(reg.id()));
        assertEquals(1, estimateRepository.countByServiceId(best.id()));
        assertEquals(0, estimateRepository.countByServiceId(999));
        assertEquals(1, estimateRepository.findBy(item -> item.shipment().route().destination().equals("Medan")).size());

        ShipmentEstimate found = estimateRepository.findById(first.id()).orElseThrow();
        assertEquals(owner.getId(), found.userId());
        assertEquals("JNE REG", found.shipment().service().label());
        assertEquals(reg.id(), found.shipment().service().serviceId());
        assertEquals("Balige", found.shipment().route().origin());
        assertEquals(2.5, found.shipment().parcel().weightKg(), 0.0001);
        assertEquals(30, found.shipment().parcel().lengthCm());
        assertEquals(20, found.shipment().parcel().widthCm());
        assertEquals(10, found.shipment().parcel().heightCm());
        assertEquals(1_500_000L, found.shipment().parcel().declaredValue());
        assertEquals(3, found.shipment().cost().chargeableKg());
        assertEquals(40_000L, found.totalCost());
        assertTrue(found.shipment().insured());
        assertEquals("hati-hati", found.shipment().note());
        assertNull(found.photoPath());
        assertEquals(base, found.createdAt());
        assertTrue(estimateRepository.findById(999).isEmpty());

        estimateRepository.update(new ShipmentEstimate(first.id(), owner.getId(),
                newEstimate(owner.getId(), best, "Surabaya", base).shipment(), "photos/a.png", base));
        ShipmentEstimate updated = estimateRepository.findById(first.id()).orElseThrow();
        assertEquals("Surabaya", updated.shipment().route().destination());
        assertEquals("SiCepat BEST", updated.shipment().service().label());
        assertEquals("photos/a.png", updated.photoPath());

        assertTrue(estimateRepository.deleteById(first.id()));
        assertFalse(estimateRepository.deleteById(first.id()));
        assertEquals(2, estimateRepository.findAll().size());
    }
}
