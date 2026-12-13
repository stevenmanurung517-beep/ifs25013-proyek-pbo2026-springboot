package org.delcom.ifs25013springbootdeliverycost.usecase;

import org.delcom.ifs25013springbootdeliverycost.adapter.repository.ShipmentEstimateRepository;
import org.delcom.ifs25013springbootdeliverycost.adapter.repository.ShippingServiceRepository;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.ShipmentEstimate;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.ShipmentSort;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.ShippingService;
import org.delcom.ifs25013springbootdeliverycost.domain.exception.EntityNotFoundException;
import org.delcom.ifs25013springbootdeliverycost.domain.exception.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShipmentUseCaseTest {

    private static final int USER = 1;

    private ShippingServiceRepository serviceRepository;
    private ShipmentEstimateRepository estimateRepository;
    private ShipmentUseCase useCase;
    private ShippingService reg;
    private ShippingService yes;
    private ShippingService heavy;

    @BeforeEach
    void setUp() throws Exception {
        serviceRepository = new ShippingServiceRepository();
        estimateRepository = new ShipmentEstimateRepository();
        useCase = new ShipmentUseCase(serviceRepository, estimateRepository);
        ShippingServiceUseCase services = new ShippingServiceUseCase(serviceRepository, estimateRepository);
        reg = services.add(new ServiceForm("JNE", "REG", "2000", "10000", "30", "3"), null);
        yes = services.add(new ServiceForm("JNE", "YES", "5000", "22000", "20", "1"), null);
        heavy = services.add(new ServiceForm("Lion Parcel", "REGPACK", "2500", "8500", "100", "4"), null);
    }

    private static ShipmentRequest request(String weight) {
        return ShipmentRequest.ofWeight("Balige", "Jakarta", weight, "");
    }

    @Test
    void calculateReturnsBreakdownForOneService() throws Exception {
        ShipmentUseCase.Quote quote = useCase.calculate(reg.id(), request("2,5"));

        assertEquals("JNE REG", quote.service().label());
        assertEquals(3, quote.cost().chargeableKg());
        assertEquals(32_000L, quote.cost().total());
    }

    @Test
    void calculateUsesDimensionsInsuranceAndExtraFee() throws Exception {
        ShipmentRequest request = new ShipmentRequest(
                "Balige", "Jakarta", "1", "50", "40", "30", "5.000.000", true, "15.000", "");

        ShipmentUseCase.Quote quote = useCase.calculate(reg.id(), request);

        assertEquals(10, quote.cost().chargeableKg());
        assertEquals(10_000L, quote.cost().insuranceFee());
        assertEquals(15_000L, quote.cost().extraFee());
        assertEquals(2_000L + 100_000L + 10_000L + 15_000L, quote.cost().total());
    }

    @Test
    void calculateValidatesInputs() {
        assertThrows(EntityNotFoundException.class, () -> useCase.calculate(99, request("1")));
        assertThrows(ValidationException.class, () -> useCase.calculate(reg.id(), request("")));
        assertThrows(ValidationException.class, () -> useCase.calculate(reg.id(), request("31")));
        assertThrows(ValidationException.class, () -> useCase.calculate(reg.id(),
                new ShipmentRequest("A", "B", "1", "x", "", "", "", false, "", "")));
        assertThrows(ValidationException.class, () -> useCase.calculate(reg.id(),
                new ShipmentRequest("A", "B", "1", "", "", "", "", false, "abc", "")));
        ValidationException noValue = assertThrows(ValidationException.class, () -> useCase.calculate(reg.id(),
                new ShipmentRequest("A", "B", "1", "", "", "", "", true, "", "")));
        assertEquals("Nilai barang wajib diisi untuk asuransi", noValue.getMessage());
        assertThrows(ValidationException.class, () -> useCase.calculate(reg.id(),
                new ShipmentRequest("A", "B", "1", "", "", "", "0", true, "", "")));
    }

    @Test
    void compareSortsCheapestFirstAndSkipsOverweightServices() throws Exception {
        ShipmentUseCase.Comparison result = useCase.compare(request("25"));

        assertEquals(List.of("Lion Parcel REGPACK", "JNE REG"),
                result.quotes().stream().map(quote -> quote.service().label()).toList());
        assertEquals(1, result.skipped().size());
        assertEquals("JNE YES: Berat melebihi batas layanan (maks 20 kg)", result.skipped().get(0));
        assertEquals(heavy.id(), result.quotes().get(0).service().id());
    }

    @Test
    void compareFailsFastOnInvalidInput() {
        assertThrows(ValidationException.class, () -> useCase.compare(request("abc")));
    }

    @Test
    void saveStoresSnapshotOfServiceAndRoute() throws Exception {
        ShipmentEstimate saved = useCase.save(USER, reg.id(),
                new ShipmentRequest(" Balige ", " Jakarta ", "2", "", "", "", "", false, "", " hati-hati "),
                "photos/a.png");

        assertEquals(1, saved.id());
        assertEquals(USER, saved.userId());
        assertEquals("JNE REG", saved.shipment().service().label());
        assertEquals("Balige", saved.shipment().route().origin());
        assertEquals("Jakarta", saved.shipment().route().destination());
        assertEquals("hati-hati", saved.shipment().note());
        assertEquals(22_000L, saved.totalCost());
        assertEquals("photos/a.png", saved.photoPath());
        assertFalse(saved.shipment().insured());
        assertEquals(1, estimateRepository.findByUserId(USER).size());
    }

    @Test
    void saveValidatesRouteNoteAndService() {
        assertThrows(ValidationException.class, () -> useCase.save(USER, reg.id(),
                ShipmentRequest.ofWeight("", "Jakarta", "1", ""), null));
        assertThrows(ValidationException.class, () -> useCase.save(USER, reg.id(),
                ShipmentRequest.ofWeight("Balige", " ", "1", ""), null));
        assertThrows(ValidationException.class, () -> useCase.save(USER, reg.id(),
                ShipmentRequest.ofWeight("Balige", "Jakarta", "1", "x".repeat(501)), null));
        assertThrows(EntityNotFoundException.class, () -> useCase.save(USER, 99, request("1"), null));
        assertThrows(ValidationException.class, () -> useCase.save(USER, reg.id(), request("99"), null));
        assertTrue(estimateRepository.findAll().isEmpty());
    }

    @Test
    void updateRecalculatesAndKeepsOrReplacesPhoto() throws Exception {
        ShipmentEstimate saved = useCase.save(USER, reg.id(), request("1"), "photos/a.png");

        ShipmentEstimate kept = useCase.update(USER, saved.id(), yes.id(), request("2"), null);
        assertEquals("JNE YES", kept.shipment().service().label());
        assertEquals(5_000L + 44_000L, kept.totalCost());
        assertEquals("photos/a.png", kept.photoPath());
        assertEquals(saved.createdAt(), kept.createdAt());
        assertEquals(1, estimateRepository.findAll().size());

        ShipmentEstimate replaced = useCase.update(USER, saved.id(), yes.id(), request("2"), "photos/b.png");
        assertEquals("photos/b.png", replaced.photoPath());
        assertEquals("photos/b.png", estimateRepository.findById(saved.id()).orElseThrow().photoPath());
    }

    @Test
    void updateAndRemoveRequireOwnership() throws Exception {
        ShipmentEstimate saved = useCase.save(USER, reg.id(), request("1"), null);

        assertThrows(ValidationException.class, () -> useCase.update(USER, 0, reg.id(), request("1"), null));
        assertThrows(EntityNotFoundException.class, () -> useCase.update(USER, 99, reg.id(), request("1"), null));
        ValidationException foreign = assertThrows(ValidationException.class,
                () -> useCase.update(2, saved.id(), reg.id(), request("1"), null));
        assertEquals("Estimasi tidak milik pengguna ini", foreign.getMessage());
        assertThrows(ValidationException.class, () -> useCase.update(USER, saved.id(), reg.id(), request("99"), null));

        assertThrows(ValidationException.class, () -> useCase.remove(2, saved.id()));
        assertThrows(EntityNotFoundException.class, () -> useCase.remove(USER, 99));
        useCase.remove(USER, saved.id());
        assertTrue(estimateRepository.findAll().isEmpty());
    }

    @Test
    void listFiltersSearchesAndSorts() throws Exception {
        useCase.save(USER, reg.id(), ShipmentRequest.ofWeight("Balige", "Jakarta", "1", "dokumen"), null);
        useCase.save(USER, yes.id(), ShipmentRequest.ofWeight("Balige", "Medan", "2", ""), null);
        useCase.save(USER, heavy.id(), ShipmentRequest.ofWeight("Medan", "Bandung", "3", "laptop"), null);
        useCase.save(2, reg.id(), ShipmentRequest.ofWeight("X", "Y", "1", ""), null);

        assertEquals(3, useCase.list(USER, null, null, null).size());
        assertEquals(3, useCase.list(USER, "  ", "  ", ShipmentSort.OLDEST_FIRST).size());
        assertEquals(List.of("Medan", "Jakarta"), useCase.list(USER, "balige", "jne", ShipmentSort.COST_DESC).stream()
                .map(item -> item.shipment().route().destination()).toList());
        assertEquals(1, useCase.list(USER, "LAPTOP", null, null).size());
        assertEquals(1, useCase.list(USER, "lion parcel", "Lion Parcel", null).size());
        assertEquals(0, useCase.list(USER, "laptop", "JNE", null).size());
        assertEquals(0, useCase.list(99, null, null, null).size());
        assertEquals("Bandung", useCase.list(USER, null, null, ShipmentSort.DESTINATION_ASC)
                .get(0).shipment().route().destination());
    }

    @Test
    void listAllReturnsEveryUsersEstimatesNewestFirst() throws Exception {
        ShipmentEstimate first = useCase.save(USER, reg.id(), request("1"), null);
        ShipmentEstimate second = useCase.save(2, reg.id(), request("1"), null);

        List<ShipmentEstimate> all = useCase.listAll();
        assertEquals(2, all.size());
        assertTrue(all.stream().map(ShipmentEstimate::id).toList().containsAll(List.of(first.id(), second.id())));
    }

    @Test
    void summaryCountsTotalsAverageAndLowest() throws Exception {
        ShipmentUseCase.Summary empty = useCase.summary(USER);
        assertEquals(0, empty.count());
        assertEquals(0L, empty.averageCost());
        assertEquals(0L, empty.lowestCost());

        useCase.save(USER, reg.id(), request("1"), null);
        useCase.save(USER, reg.id(), request("3"), null);
        useCase.save(2, yes.id(), request("5"), null);

        ShipmentUseCase.Summary summary = useCase.summary(USER);
        assertEquals(2, summary.count());
        assertEquals(12_000L + 32_000L, summary.totalCost());
        assertEquals(22_000L, summary.averageCost());
        assertEquals(12_000L, summary.lowestCost());
    }

    @Test
    void comparisonExposesCheapestAndFastest() throws Exception {
        ShipmentUseCase.Comparison result = useCase.compare(request("2"));

        assertEquals("Lion Parcel REGPACK", result.cheapest().orElseThrow().service().label());
        assertEquals("JNE YES", result.fastest().orElseThrow().service().label());

        ShippingServiceUseCase services = new ShippingServiceUseCase(serviceRepository, estimateRepository);
        services.add(new ServiceForm("SiCepat", "BEST", "3000", "15000", "30", "1"), null);
        ShipmentUseCase.Comparison tie = useCase.compare(request("2"));
        assertEquals("SiCepat BEST", tie.fastest().orElseThrow().service().label());

        ShipmentUseCase.Comparison none = useCase.compare(request("500"));
        assertTrue(none.cheapest().isEmpty());
        assertTrue(none.fastest().isEmpty());
    }

    @Test
    void courierBreakdownGroupsByCourierAndSortsByTotalThenName() throws Exception {
        assertTrue(useCase.courierBreakdown(USER).isEmpty());

        ShippingServiceUseCase services = new ShippingServiceUseCase(serviceRepository, estimateRepository);
        ShippingService alpha = services.add(new ServiceForm("AAA", "X", "1000", "10000", "10", "2"), null);
        useCase.save(USER, reg.id(), request("1"), null);
        useCase.save(USER, reg.id(), request("3"), null);
        useCase.save(USER, yes.id(), request("1"), null);
        useCase.save(USER, heavy.id(), request("1"), null);
        useCase.save(USER, alpha.id(), request("1"), null);
        useCase.save(2, reg.id(), request("1"), null);

        List<ShipmentUseCase.CourierShare> shares = useCase.courierBreakdown(USER);

        assertEquals(List.of("JNE", "AAA", "Lion Parcel"), shares.stream().map(ShipmentUseCase.CourierShare::courier).toList());
        assertEquals(3, shares.get(0).count());
        assertEquals(12_000L + 32_000L + 27_000L, shares.get(0).totalCost());
        assertEquals(1, shares.get(1).count());
        assertEquals(11_000L, shares.get(1).totalCost());
        assertEquals(11_000L, shares.get(2).totalCost());
    }

    @Test
    void cheaperAlternativePicksLowestCostOfServicesThatCanCarryTheParcel() throws Exception {
        ShippingServiceUseCase services = new ShippingServiceUseCase(serviceRepository, estimateRepository);
        services.add(new ServiceForm("Mid", "Reguler", "0", "20000", "50", "2"), null);
        ShipmentEstimate expensive = useCase.save(USER, yes.id(), request("1"), null);

        ShipmentUseCase.Quote alternative = useCase.cheaperAlternative(expensive, serviceRepository.findAll()).orElseThrow();

        assertEquals("Lion Parcel REGPACK", alternative.service().label());
        assertEquals(11_000L, alternative.cost().total());

        ShipmentEstimate cheapest = useCase.save(USER, heavy.id(), request("1"), null);
        assertTrue(useCase.cheaperAlternative(cheapest, serviceRepository.findAll()).isEmpty());
    }

    @Test
    void cheaperAlternativeKeepsInsuranceExtraFeeAndSkipsServicesThatCannotCarryIt() throws Exception {
        ShipmentEstimate insured = useCase.save(USER, reg.id(),
                new ShipmentRequest("Balige", "Jakarta", "2", "", "", "", "1.000.000", true, "5.000", ""), null);
        assertEquals(29_000L, insured.totalCost());

        ShipmentUseCase.Quote alternative = useCase.cheaperAlternative(insured, serviceRepository.findAll()).orElseThrow();
        assertEquals("Lion Parcel REGPACK", alternative.service().label());
        assertEquals(2_000L, alternative.cost().insuranceFee());
        assertEquals(5_000L, alternative.cost().extraFee());
        assertEquals(26_500L, alternative.cost().total());

        ShipmentEstimate heavyParcel = useCase.save(USER, reg.id(), request("25"), null);
        assertEquals("Lion Parcel REGPACK", useCase.cheaperAlternative(heavyParcel, serviceRepository.findAll()).orElseThrow().service().label());
    }

    @Test
    void insightsSumPotentialSavingsAndFindTopCourier() throws Exception {
        ShipmentUseCase.Insights empty = useCase.insights(USER);
        assertEquals("", empty.topCourier());
        assertEquals(0, empty.topCourierCount());
        assertEquals(0L, empty.potentialSavings());
        assertEquals(0, empty.improvableCount());

        useCase.save(USER, yes.id(), request("1"), null);
        useCase.save(USER, reg.id(), request("1"), null);
        useCase.save(USER, heavy.id(), request("1"), null);
        useCase.save(2, yes.id(), request("1"), null);

        ShipmentUseCase.Insights insights = useCase.insights(USER);
        assertEquals("JNE", insights.topCourier());
        assertEquals(2, insights.topCourierCount());
        assertEquals(16_000L + 1_000L, insights.potentialSavings());
        assertEquals(2, insights.improvableCount());
    }

    @Test
    void insightsPreferHigherSpendingCourierWhenCountsTie() throws Exception {
        useCase.save(USER, heavy.id(), request("1"), null);
        useCase.save(USER, yes.id(), request("1"), null);

        assertEquals("JNE", useCase.insights(USER).topCourier());
    }
}
