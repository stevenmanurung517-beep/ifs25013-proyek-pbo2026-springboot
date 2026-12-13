package org.delcom.ifs25013springbootdeliverycost.usecase;

import org.delcom.ifs25013springbootdeliverycost.adapter.ai.InMemoryShippingAiService;
import org.delcom.ifs25013springbootdeliverycost.adapter.repository.ShipmentEstimateRepository;
import org.delcom.ifs25013springbootdeliverycost.adapter.repository.ShippingServiceRepository;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.AiShippingSuggestion;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.ShipmentEstimate;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.ShippingService;
import org.delcom.ifs25013springbootdeliverycost.domain.exception.DomainException;
import org.delcom.ifs25013springbootdeliverycost.domain.exception.EntityNotFoundException;
import org.delcom.ifs25013springbootdeliverycost.domain.exception.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShippingAiUseCaseTest {

    private ShippingServiceRepository serviceRepository;
    private ShipmentEstimateRepository estimateRepository;
    private InMemoryShippingAiService aiService;
    private ShippingAiUseCase useCase;
    private ShippingService reg;

    @BeforeEach
    void setUp() throws Exception {
        serviceRepository = new ShippingServiceRepository();
        estimateRepository = new ShipmentEstimateRepository();
        aiService = new InMemoryShippingAiService();
        ShipmentUseCase shipmentUseCase = new ShipmentUseCase(serviceRepository, estimateRepository);
        useCase = new ShippingAiUseCase(aiService, serviceRepository, shipmentUseCase);
        ShippingServiceUseCase services = new ShippingServiceUseCase(serviceRepository, estimateRepository);
        reg = services.add(new ServiceForm("JNE", "REG", "2000", "10000", "30", "3"), null);
    }

    @Test
    void recommendRejectsBlankPromptAndEmptyCatalog() throws Exception {
        assertThrows(ValidationException.class, () -> useCase.recommend(null));
        assertThrows(ValidationException.class, () -> useCase.recommend("   "));

        ShippingAiUseCase emptyCatalog = new ShippingAiUseCase(
                aiService, new ShippingServiceRepository(), new ShipmentUseCase(serviceRepository, estimateRepository));
        ValidationException exception = assertThrows(ValidationException.class, () -> emptyCatalog.recommend("kirim"));
        assertEquals("Katalog layanan masih kosong, minta admin menambahkan layanan", exception.getMessage());
    }

    @Test
    void recommendReturnsPreviewWithCost() throws Exception {
        aiService.addCannedResponse(new AiShippingSuggestion(reg.id(), "Balige", "Jakarta", 2.5, "murah"));

        List<ShippingAiUseCase.Preview> previews = useCase.recommend("  kirim laptop ");

        assertEquals(1, previews.size());
        assertEquals("JNE REG", previews.get(0).service().label());
        assertEquals(3, previews.get(0).cost().chargeableKg());
        assertEquals(32_000L, previews.get(0).cost().total());
        assertEquals("murah", previews.get(0).suggestion().reason());
    }

    @Test
    void recommendUsesCheapestServiceWhenAiHasNoCannedAnswer() throws Exception {
        List<ShippingAiUseCase.Preview> previews = useCase.recommend("apa saja");
        assertEquals(1, previews.size());
        assertEquals(reg.id(), previews.get(0).service().id());
    }

    @Test
    void recommendDropsUnknownServicesAndOverweightSuggestions() throws Exception {
        aiService.addCannedResponse(new AiShippingSuggestion(999, "A", "B", 1, "tidak ada di katalog"));
        aiService.addCannedResponse(new AiShippingSuggestion(reg.id(), "A", "B", 31, "terlalu berat"));
        aiService.addCannedResponse(new AiShippingSuggestion(reg.id(), "A", "B", 5, "valid"));

        List<ShippingAiUseCase.Preview> previews = useCase.recommend("kirim");

        assertEquals(1, previews.size());
        assertEquals("valid", previews.get(0).suggestion().reason());
    }

    @Test
    void recommendFailsWhenNothingUsableOrAiFails() {
        aiService.addCannedResponse(new AiShippingSuggestion(999, "A", "B", 1, "x"));
        DomainException noMatch = assertThrows(DomainException.class, () -> useCase.recommend("kirim"));
        assertEquals("AI tidak menghasilkan saran layanan yang cocok dengan katalog", noMatch.getMessage());

        InMemoryShippingAiService failing = new InMemoryShippingAiService();
        failing.setSimulateFailure(true);
        ShippingAiUseCase failingUseCase = new ShippingAiUseCase(
                failing, serviceRepository, new ShipmentUseCase(serviceRepository, estimateRepository));
        assertThrows(DomainException.class, () -> failingUseCase.recommend("kirim"));
    }

    @Test
    void applySavesEstimatesForTheUser() throws Exception {
        List<ShipmentEstimate> saved = useCase.apply(7, List.of(
                new AiShippingSuggestion(reg.id(), "Balige", "Jakarta", 2.5, "murah"),
                new AiShippingSuggestion(reg.id(), "Balige", "Medan", 1, "x".repeat(500))));

        assertEquals(2, saved.size());
        assertEquals(2, estimateRepository.findByUserId(7).size());
        assertEquals(32_000L, saved.get(0).totalCost());
        assertEquals("Saran AI: murah", saved.get(0).shipment().note());
        assertEquals("Saran AI: ".length() + 400, saved.get(1).shipment().note().length());
        assertEquals("Jakarta", saved.get(0).shipment().route().destination());
    }

    @Test
    void applyValidatesBeforeSavingAnything() {
        assertThrows(ValidationException.class, () -> useCase.apply(7, null));
        assertThrows(ValidationException.class, () -> useCase.apply(7, List.of()));
        assertThrows(EntityNotFoundException.class, () -> useCase.apply(7, List.of(
                new AiShippingSuggestion(reg.id(), "A", "B", 1, "ok"),
                new AiShippingSuggestion(999, "A", "B", 1, "tidak ada"))));
        assertThrows(ValidationException.class, () -> useCase.apply(7, List.of(
                new AiShippingSuggestion(reg.id(), "A", "B", 99, "terlalu berat"))));
        assertTrue(estimateRepository.findAll().isEmpty());
    }
}
