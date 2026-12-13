package org.delcom.ifs25013springbootdeliverycost.adapter.ai;

import org.delcom.ifs25013springbootdeliverycost.domain.entity.AiShippingSuggestion;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.ShippingService;
import org.delcom.ifs25013springbootdeliverycost.domain.exception.DomainException;
import org.delcom.ifs25013springbootdeliverycost.domain.exception.ValidationException;
import org.delcom.ifs25013springbootdeliverycost.domain.repository.IShippingAiService;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Implementasi in-memory IShippingAiService untuk pengujian deterministik tanpa jaringan.
 * Tanpa jawaban yang disiapkan, ia menyarankan layanan dengan tarif per kg termurah.
 */
public class InMemoryShippingAiService implements IShippingAiService {

    private final List<AiShippingSuggestion> cannedResponses = new ArrayList<>();
    private boolean simulateFailure = false;

    public void setSimulateFailure(boolean simulateFailure) {
        this.simulateFailure = simulateFailure;
    }

    public void addCannedResponse(AiShippingSuggestion suggestion) {
        cannedResponses.add(suggestion);
    }

    @Override
    public List<AiShippingSuggestion> recommend(String prompt, List<ShippingService> catalog)
            throws DomainException {
        if (prompt == null || prompt.isBlank()) {
            throw new ValidationException("Kebutuhan pengiriman tidak boleh kosong");
        }
        if (simulateFailure) {
            throw new DomainException("Simulasi kegagalan layanan AI");
        }
        if (!cannedResponses.isEmpty()) {
            return new ArrayList<>(cannedResponses);
        }
        return catalog.stream()
                .min(Comparator.comparingLong((ShippingService item) -> item.tariff().pricePerKg()))
                .map(item -> List.of(new AiShippingSuggestion(
                        item.id(), "Kota Asal", "Kota Tujuan", 1.0,
                        "Tarif per kg termurah: " + item.label())))
                .orElseGet(List::of);
    }
}
