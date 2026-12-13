package org.delcom.ifs25013springbootdeliverycost.usecase;

import org.delcom.ifs25013springbootdeliverycost.domain.entity.AiShippingSuggestion;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.CostBreakdown;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.Parcel;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.ShipmentEstimate;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.ShippingService;
import org.delcom.ifs25013springbootdeliverycost.domain.exception.DomainException;
import org.delcom.ifs25013springbootdeliverycost.domain.exception.ValidationException;
import org.delcom.ifs25013springbootdeliverycost.domain.repository.IShippingAiService;
import org.delcom.ifs25013springbootdeliverycost.domain.repository.IShippingServiceRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Use case saran layanan pengiriman berbasis AI: prompt, preview, lalu terapkan menjadi estimasi.
 */
public class ShippingAiUseCase {

    private static final int MAX_REASON_LENGTH = 400;

    /** Saran AI yang sudah dihitung biayanya untuk ditampilkan sebagai preview. */
    public record Preview(AiShippingSuggestion suggestion, ShippingService service, CostBreakdown cost) {
    }

    private final IShippingAiService aiService;
    private final IShippingServiceRepository serviceRepository;
    private final ShipmentUseCase shipmentUseCase;

    public ShippingAiUseCase(
            IShippingAiService aiService,
            IShippingServiceRepository serviceRepository,
            ShipmentUseCase shipmentUseCase
    ) {
        this.aiService = aiService;
        this.serviceRepository = serviceRepository;
        this.shipmentUseCase = shipmentUseCase;
    }

    /**
     * Meminta AI menyarankan layanan dan menghitung biayanya. Saran dengan layanan yang tidak ada
     * di katalog atau melebihi batas berat dibuang.
     */
    public List<Preview> recommend(String prompt) throws DomainException {
        if (prompt == null || prompt.isBlank()) {
            throw new ValidationException("Kebutuhan pengiriman tidak boleh kosong");
        }
        List<ShippingService> catalog = serviceRepository.findAll();
        if (catalog.isEmpty()) {
            throw new ValidationException("Katalog layanan masih kosong, minta admin menambahkan layanan");
        }
        Map<Integer, ShippingService> byId = catalog.stream()
                .collect(Collectors.toMap(ShippingService::id, Function.identity()));

        List<Preview> previews = new ArrayList<>();
        for (AiShippingSuggestion suggestion : aiService.recommend(prompt.trim(), catalog)) {
            ShippingService service = byId.get(suggestion.serviceId());
            if (service != null) {
                addIfWithinLimit(previews, suggestion, service);
            }
        }
        if (previews.isEmpty()) {
            throw new DomainException("AI tidak menghasilkan saran layanan yang cocok dengan katalog");
        }
        return previews;
    }

    /** Menyimpan saran yang sudah di-preview sebagai estimasi milik pengguna. */
    public List<ShipmentEstimate> apply(int userId, List<AiShippingSuggestion> items)
            throws DomainException {
        if (items == null || items.isEmpty()) {
            throw new ValidationException("Daftar saran tidak boleh kosong");
        }
        List<ShipmentRequest> requests = new ArrayList<>();
        for (AiShippingSuggestion item : items) {
            ShipmentRequest request = toRequest(item);
            shipmentUseCase.calculate(item.serviceId(), request);
            requests.add(request);
        }
        List<ShipmentEstimate> saved = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) {
            saved.add(shipmentUseCase.save(userId, items.get(i).serviceId(), requests.get(i), null));
        }
        return saved;
    }

    private void addIfWithinLimit(List<Preview> previews, AiShippingSuggestion suggestion, ShippingService service) {
        try {
            CostBreakdown cost = service.quote(
                    new Parcel(suggestion.weightKg(), 0, 0, 0, 0L), false, 0L);
            previews.add(new Preview(suggestion, service, cost));
        } catch (ValidationException ignored) {
            // Saran melebihi batas berat layanan: dibuang dari preview.
        }
    }

    private static ShipmentRequest toRequest(AiShippingSuggestion item) {
        String reason = item.reason();
        if (reason.length() > MAX_REASON_LENGTH) {
            reason = reason.substring(0, MAX_REASON_LENGTH);
        }
        return ShipmentRequest.ofWeight(
                item.origin(), item.destination(), String.format(Locale.US, "%.3f", item.weightKg()), "Saran AI: " + reason);
    }
}
