package org.delcom.ifs25013springbootdeliverycost.adapter.ai;

import com.sun.net.httpserver.HttpServer;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.AiShippingSuggestion;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.ShippingService;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.Tariff;
import org.delcom.ifs25013springbootdeliverycost.domain.exception.DomainException;
import org.delcom.ifs25013springbootdeliverycost.domain.exception.ValidationException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OpenAiShippingServiceTest {

    private static final List<ShippingService> CATALOG = List.of(
            new ShippingService(1, "JNE", "REG", new Tariff(2_000L, 10_000L, 30, 3), null, LocalDateTime.now()),
            new ShippingService(2, "SiCepat", "BEST", new Tariff(3_000L, 15_000L, 20, 1), null, LocalDateTime.now()));

    private HttpServer server;
    private String serverUrl;
    private volatile String mockResponseBody;
    private volatile int mockResponseCode;
    private volatile String lastRequestBody;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/chat/completions", exchange -> {
            lastRequestBody = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            byte[] bytes = mockResponseBody != null ? mockResponseBody.getBytes(StandardCharsets.UTF_8) : new byte[0];
            exchange.sendResponseHeaders(mockResponseCode, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        });
        server.start();
        serverUrl = "http://localhost:" + server.getAddress().getPort();
        mockResponseCode = 200;
    }

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }

    /** Membungkus teks konten menjadi respon chat-completions yang valid. */
    private static String wrap(String content) {
        return new ObjectMapper().writeValueAsString(
                Map.of("choices", List.of(Map.of("message", Map.of("content", content)))));
    }

    private OpenAiShippingService service() {
        return new OpenAiShippingService(serverUrl, "valid-key", "test-model");
    }

    @Test
    void recommendsServicesSuccessfullyAndSendsCatalog() throws Exception {
        mockResponseBody = wrap("[{\"serviceId\": 1, \"origin\": \"Balige\", \"destination\": \"Jakarta\","
                + " \"weightKg\": 2.5, \"reason\": \"Paling murah\"},"
                + "{\"serviceId\": \"2\", \"origin\": \" Balige \", \"destination\": \"Medan\","
                + " \"weightKg\": \"1,5\"}]");

        List<AiShippingSuggestion> result = service().recommend("Kirim laptop 2,5 kg", CATALOG);

        assertEquals(2, result.size());
        assertEquals(1, result.get(0).serviceId());
        assertEquals("Jakarta", result.get(0).destination());
        assertEquals(2.5, result.get(0).weightKg(), 0.0001);
        assertEquals("Paling murah", result.get(0).reason());
        assertEquals(2, result.get(1).serviceId());
        assertEquals("Balige", result.get(1).origin());
        assertEquals(1.5, result.get(1).weightKg(), 0.0001);
        assertEquals("", result.get(1).reason());

        assertTrue(lastRequestBody.contains("serviceId=1"));
        assertTrue(lastRequestBody.contains("JNE REG"));
        assertTrue(lastRequestBody.contains("test-model"));
        assertTrue(lastRequestBody.contains("Kirim laptop 2,5 kg"));
    }

    @Test
    void skipsInvalidItems() throws Exception {
        mockResponseBody = wrap("[{\"serviceId\": 1, \"origin\": \"A\", \"destination\": \"B\", \"weightKg\": 1},"
                + "{},"
                + "{\"serviceId\": 1},"
                + "{\"serviceId\": 1, \"origin\": \"A\"},"
                + "{\"serviceId\": 1, \"origin\": \"A\", \"destination\": \"B\"},"
                + "{\"serviceId\": \"abc\", \"origin\": \"A\", \"destination\": \"B\", \"weightKg\": 1},"
                + "{\"serviceId\": 0, \"origin\": \"A\", \"destination\": \"B\", \"weightKg\": 1},"
                + "{\"serviceId\": 1, \"origin\": \"  \", \"destination\": \"B\", \"weightKg\": 1},"
                + "{\"serviceId\": 1, \"origin\": \"A\", \"destination\": \"  \", \"weightKg\": 1},"
                + "{\"serviceId\": 1, \"origin\": \"A\", \"destination\": \"B\", \"weightKg\": 0},"
                + "{\"serviceId\": 1, \"origin\": \"A\", \"destination\": \"B\", \"weightKg\": \"berat\"},"
                + "{\"serviceId\": 1, \"origin\": \"A\", \"destination\": \"B\", \"weightKg\": \"NaN\"}]");

        List<AiShippingSuggestion> result = service().recommend("x", CATALOG);

        assertEquals(1, result.size());
        assertEquals("A", result.get(0).origin());
    }

    @Test
    void handlesMarkdownCodeFencesAndFallbackModel() throws Exception {
        String item = "[{\"serviceId\": 1, \"origin\": \"A\", \"destination\": \"B\", \"weightKg\": 1}]";
        mockResponseBody = wrap("```json\n" + item + "\n```");

        OpenAiShippingService service = new OpenAiShippingService(serverUrl + "/", "valid-key", "   ");
        assertEquals(1, service.recommend("x", CATALOG).size());
        assertTrue(lastRequestBody.contains("gpt-4o-mini"));
    }

    @Test
    void handlesCodeFenceWithoutNewlineAndWithOrWithoutClosingFence() throws Exception {
        String item = "[{\"serviceId\": 1, \"origin\": \"A\", \"destination\": \"B\", \"weightKg\": 1}]";
        mockResponseBody = wrap("```" + item);
        assertEquals(1, service().recommend("x", CATALOG).size());

        mockResponseBody = wrap("```" + item + "```");
        assertEquals(1, service().recommend("x", CATALOG).size());
    }

    @Test
    void handlesEndpointAlreadyEndingWithChatCompletionsAndNullModel() throws Exception {
        mockResponseBody = wrap("[{\"serviceId\": 1, \"origin\": \"A\", \"destination\": \"B\", \"weightKg\": 1}]");

        OpenAiShippingService service = new OpenAiShippingService(serverUrl + "/chat/completions", "valid-key", null);

        assertEquals(1, service.recommend("x", CATALOG).size());
    }

    @Test
    void rejectsInvalidInputs() {
        OpenAiShippingService service = new OpenAiShippingService("http://localhost", "valid-key", "model");
        assertThrows(ValidationException.class, () -> service.recommend(null, CATALOG));
        assertThrows(ValidationException.class, () -> service.recommend("   ", CATALOG));

        OpenAiShippingService nullEndpoint = new OpenAiShippingService(null, "valid-key", "model");
        assertThrows(ValidationException.class, () -> nullEndpoint.recommend("Prompt", CATALOG));

        OpenAiShippingService blankEndpoint = new OpenAiShippingService("   ", "valid-key", "model");
        assertThrows(ValidationException.class, () -> blankEndpoint.recommend("Prompt", CATALOG));

        OpenAiShippingService nullKey = new OpenAiShippingService("http://localhost", null, "model");
        assertThrows(ValidationException.class, () -> nullKey.recommend("Prompt", CATALOG));

        OpenAiShippingService blankKey = new OpenAiShippingService("http://localhost", "   ", "model");
        assertThrows(ValidationException.class, () -> blankKey.recommend("Prompt", CATALOG));
    }

    @Test
    void throwsOnHttpError() {
        mockResponseCode = 500;
        mockResponseBody = "Internal Server Error";

        DomainException ex = assertThrows(DomainException.class, () -> service().recommend("x", CATALOG));

        assertNotNull(ex.getMessage());
        assertTrue(ex.getMessage().contains("500"));
    }

    @Test
    void throwsOnMissingChoicesOrEmptyContent() {
        OpenAiShippingService service = service();

        mockResponseBody = "{}";
        assertThrows(DomainException.class, () -> service.recommend("x", CATALOG));

        mockResponseBody = "{\"choices\": []}";
        assertThrows(DomainException.class, () -> service.recommend("x", CATALOG));

        mockResponseBody = "{\"choices\": [{}]}";
        assertThrows(DomainException.class, () -> service.recommend("x", CATALOG));

        mockResponseBody = "{\"choices\": [{\"message\": {}}]}";
        assertThrows(DomainException.class, () -> service.recommend("x", CATALOG));
    }

    @Test
    void throwsWhenContentIsNotJsonArrayOrHasNoValidItems() {
        OpenAiShippingService service = service();

        mockResponseBody = wrap("{\"single\": 1}");
        assertThrows(DomainException.class, () -> service.recommend("x", CATALOG));

        mockResponseBody = wrap("[{\"serviceId\": 1, \"origin\": \"\", \"destination\": \"B\", \"weightKg\": 1}]");
        assertThrows(DomainException.class, () -> service.recommend("x", CATALOG));

        mockResponseBody = wrap("invalid json syntax");
        assertThrows(DomainException.class, () -> service.recommend("x", CATALOG));
    }

    @Test
    void handlesHttpClientExceptions() throws Exception {
        HttpClient mockClient = mock(HttpClient.class);
        when(mockClient.send(any(HttpRequest.class), any()))
                .thenThrow(new IOException("Connection refused"));

        OpenAiShippingService service =
                new OpenAiShippingService("http://localhost:1234", "key", "model", mockClient, new ObjectMapper());
        assertThrows(DomainException.class, () -> service.recommend("Prompt", CATALOG));

        when(mockClient.send(any(HttpRequest.class), any()))
                .thenThrow(new InterruptedException("Interrupted"));
        assertThrows(DomainException.class, () -> service.recommend("Prompt", CATALOG));
        Thread.interrupted();
    }

    @Test
    void handlesSerializationError() {
        ObjectMapper mockMapper = mock(ObjectMapper.class);
        when(mockMapper.writeValueAsString(any())).thenThrow(new RuntimeException("Serialization failure"));

        OpenAiShippingService service = new OpenAiShippingService(
                "http://localhost:1234", "key", "model", HttpClient.newHttpClient(), mockMapper);

        assertThrows(DomainException.class, () -> service.recommend("Prompt", CATALOG));
    }

    @Test
    void describesCatalogForThePrompt() {
        String text = OpenAiShippingService.describeCatalog(CATALOG);

        assertTrue(text.startsWith("Katalog layanan:"));
        assertTrue(text.contains("serviceId=1 | JNE REG | tarif dasar Rp2000 + Rp10000/kg | maks 30 kg | estimasi 3 hari"));
        assertTrue(text.contains("serviceId=2 | SiCepat BEST"));
    }
}
