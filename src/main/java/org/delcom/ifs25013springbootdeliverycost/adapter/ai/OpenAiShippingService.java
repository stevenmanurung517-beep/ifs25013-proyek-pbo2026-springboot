package org.delcom.ifs25013springbootdeliverycost.adapter.ai;

import org.delcom.ifs25013springbootdeliverycost.domain.entity.AiShippingSuggestion;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.ShippingService;
import org.delcom.ifs25013springbootdeliverycost.domain.exception.DomainException;
import org.delcom.ifs25013springbootdeliverycost.domain.exception.ValidationException;
import org.delcom.ifs25013springbootdeliverycost.domain.repository.IShippingAiService;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Implementasi IShippingAiService yang memanggil endpoint OpenAI-compatible (Delcom API LLM).
 * Prompt meminta JSON array saja; markdown fence dibuang dan item yang tidak valid dilewati.
 */
public class OpenAiShippingService implements IShippingAiService {

    private static final String SYSTEM_INSTRUCTION = "Anda adalah asisten pemilihan layanan pengiriman paket di Indonesia. "
            + "Pilih 1 sampai 3 layanan TERBAIK dari katalog yang diberikan sesuai kebutuhan pengguna "
            + "(hemat biaya, cepat, atau seimbang). Hanya boleh memakai serviceId yang ada di katalog. "
            + "Kembalikan HANYA JSON array valid tanpa markdown atau teks tambahan. "
            + "Setiap elemen wajib berupa objek dengan key 'serviceId' (angka bulat dari katalog), "
            + "'origin' (kota asal), 'destination' (kota tujuan), 'weightKg' (angka berat paket dalam kg, lebih dari 0), "
            + "dan 'reason' (alasan singkat dalam bahasa Indonesia). "
            + "Contoh: [{\"serviceId\":1,\"origin\":\"Balige\",\"destination\":\"Jakarta\",\"weightKg\":2.5,"
            + "\"reason\":\"Tarif per kg termurah dan estimasi 3 hari\"}]";

    private final String endpoint;
    private final String apiKey;
    private final String model;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public OpenAiShippingService(String endpoint, String apiKey, String model) {
        this(endpoint, apiKey, model, HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build(), new ObjectMapper());
    }

    public OpenAiShippingService(String endpoint, String apiKey, String model, HttpClient httpClient, ObjectMapper objectMapper) {
        this.endpoint = endpoint;
        this.apiKey = apiKey;
        this.model = model;
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
    }

    @Override
    public List<AiShippingSuggestion> recommend(String prompt, List<ShippingService> catalog) throws DomainException {
        if (prompt == null || prompt.isBlank()) {
            throw new ValidationException("Kebutuhan pengiriman tidak boleh kosong");
        }
        if (endpoint == null || endpoint.isBlank()) {
            throw new ValidationException("Konfigurasi OPENAI_ENDPOINT belum diatur");
        }
        if (apiKey == null || apiKey.isBlank()) {
            throw new ValidationException("Konfigurasi OPENAI_KEY belum diatur");
        }

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(normalizeEndpoint(endpoint.trim())))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey.trim())
                .timeout(Duration.ofSeconds(60))
                .POST(HttpRequest.BodyPublishers.ofString(buildRequestBody(prompt.trim(), catalog)))
                .build();

        HttpResponse<String> response;
        try {
            response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new DomainException("Pemanggilan API AI terinterupsi: " + e.getMessage());
        } catch (IOException e) {
            throw new DomainException("Gagal menghubungi server AI: " + e.getMessage());
        }

        if (response.statusCode() != 200) {
            throw new DomainException("Layanan AI mengembalikan error (" + response.statusCode() + "): " + response.body());
        }
        return parseAiResponse(response.body());
    }

    private String normalizeEndpoint(String ep) {
        String base = ep.endsWith("/") ? ep.substring(0, ep.length() - 1) : ep;
        if (base.endsWith("/chat/completions")) {
            return base;
        }
        return base + "/chat/completions";
    }

    /** Menyusun deskripsi katalog agar AI hanya memilih layanan yang tersedia. */
    static String describeCatalog(List<ShippingService> catalog) {
        StringBuilder builder = new StringBuilder("Katalog layanan:\n");
        for (ShippingService service : catalog) {
            builder.append("- serviceId=").append(service.id())
                    .append(" | ").append(service.label())
                    .append(" | tarif dasar Rp").append(service.tariff().baseFee())
                    .append(" + Rp").append(service.tariff().pricePerKg()).append("/kg")
                    .append(" | maks ").append(service.tariff().maxWeightKg()).append(" kg")
                    .append(" | estimasi ").append(service.tariff().estimatedDays()).append(" hari\n");
        }
        return builder.toString();
    }

    private String buildRequestBody(String prompt, List<ShippingService> catalog) throws DomainException {
        try {
            String selectedModel = (model == null || model.isBlank()) ? "gpt-4o-mini" : model.trim();
            Map<String, Object> payload = Map.of(
                    "model", selectedModel,
                    "messages", List.of(
                            Map.of("role", "system", "content", SYSTEM_INSTRUCTION),
                            Map.of("role", "user", "content", describeCatalog(catalog) + "\nKebutuhan pengguna: " + prompt)
                    ),
                    "temperature", 0.3
            );
            return objectMapper.writeValueAsString(payload);
        } catch (Exception e) {
            throw new DomainException("Gagal menyusun request AI: " + e.getMessage());
        }
    }

    private List<AiShippingSuggestion> parseAiResponse(String responseBody) throws DomainException {
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            JsonNode choices = root.get("choices");
            if (choices == null || choices.isEmpty()) {
                throw new DomainException("Respon AI tidak memiliki pilihan (choices)");
            }
            JsonNode message = choices.get(0).get("message");
            if (message == null || message.get("content") == null) {
                throw new DomainException("Konten respon AI kosong");
            }

            String content = stripMarkdownCodeFence(message.get("content").asText().trim());
            JsonNode arrayNode = objectMapper.readTree(content);
            if (!arrayNode.isArray()) {
                throw new DomainException("Format konten respon AI bukan merupakan JSON array");
            }

            List<AiShippingSuggestion> result = new ArrayList<>();
            for (JsonNode item : arrayNode) {
                toSuggestion(item, result);
            }
            if (result.isEmpty()) {
                throw new DomainException("AI tidak menghasilkan saran layanan yang valid");
            }
            return result;
        } catch (DomainException e) {
            throw e;
        } catch (Exception e) {
            throw new DomainException("Gagal memproses respon dari AI: " + e.getMessage());
        }
    }

    /** Mengubah satu elemen JSON menjadi saran; elemen yang tidak valid dilewati. */
    private void toSuggestion(JsonNode item, List<AiShippingSuggestion> target) {
        JsonNode idNode = item.get("serviceId");
        JsonNode originNode = item.get("origin");
        JsonNode destinationNode = item.get("destination");
        JsonNode weightNode = item.get("weightKg");
        if (idNode == null || originNode == null || destinationNode == null || weightNode == null) {
            return;
        }
        JsonNode reasonNode = item.get("reason");
        try {
            target.add(new AiShippingSuggestion(
                    Integer.parseInt(idNode.asText().trim()),
                    originNode.asText(),
                    destinationNode.asText(),
                    Double.parseDouble(weightNode.asText().trim().replace(',', '.')),
                    reasonNode == null ? null : reasonNode.asText()));
        } catch (IllegalArgumentException ignored) {
            // Angka tidak valid atau field kosong: item dilewati.
        }
    }

    private String stripMarkdownCodeFence(String text) {
        String trimmed = text.trim();
        if (trimmed.startsWith("```")) {
            int firstNewline = trimmed.indexOf('\n');
            trimmed = (firstNewline != -1) ? trimmed.substring(firstNewline + 1) : trimmed.substring(3);
            if (trimmed.endsWith("```")) {
                trimmed = trimmed.substring(0, trimmed.length() - 3);
            }
        }
        return trimmed.trim();
    }
}
