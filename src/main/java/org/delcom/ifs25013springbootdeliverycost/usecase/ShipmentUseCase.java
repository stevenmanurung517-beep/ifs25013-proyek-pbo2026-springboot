package org.delcom.ifs25013springbootdeliverycost.usecase;

import org.delcom.ifs25013springbootdeliverycost.domain.entity.CostBreakdown;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.Parcel;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.Route;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.ServiceRef;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.Shipment;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.ShipmentEstimate;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.ShipmentSort;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.ShippingService;
import org.delcom.ifs25013springbootdeliverycost.domain.exception.EntityNotFoundException;
import org.delcom.ifs25013springbootdeliverycost.domain.exception.ValidationException;
import org.delcom.ifs25013springbootdeliverycost.domain.repository.IShipmentEstimateRepository;
import org.delcom.ifs25013springbootdeliverycost.domain.repository.IShippingServiceRepository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Use case inti DeliveryCost: menghitung, membandingkan, dan menyimpan estimasi biaya pengiriman.
 * Tidak melakukan I/O langsung; hanya memproses data dan melempar exception domain.
 */
public class ShipmentUseCase {

    private static final String ENTITY_NAME = "Estimasi";
    private static final int MAX_DIMENSION_CM = 1000;
    private static final int MAX_PLACE_LENGTH = 120;
    private static final int MAX_NOTE_LENGTH = 500;

    /** Hasil hitung satu layanan. */
    public record Quote(ShippingService service, CostBreakdown cost) {
    }

    /** Hasil perbandingan semua layanan: yang bisa dipakai (termurah dulu) dan yang dilewati beserta alasannya. */
    public record Comparison(List<Quote> quotes, List<String> skipped) {

        /** Layanan termurah (urutan pertama), kosong bila tidak ada layanan yang sanggup. */
        public Optional<Quote> cheapest() {
            return quotes.stream().findFirst();
        }

        /** Layanan tercepat; bila sama cepat, dipilih yang lebih murah. */
        public Optional<Quote> fastest() {
            return quotes.stream().min(Comparator
                    .comparingInt((Quote quote) -> quote.service().tariff().estimatedDays())
                    .thenComparingLong(quote -> quote.cost().total()));
        }
    }

    /** Ringkasan estimasi satu pengguna. */
    public record Summary(int count, long totalCost, long averageCost, long lowestCost) {
    }

    /** Distribusi estimasi per kurir: jumlah estimasi dan total biayanya. */
    public record CourierShare(String courier, int count, long totalCost) {
    }

    /**
     * Wawasan penghematan: kurir yang paling sering dipakai, serta potensi hemat bila setiap estimasi
     * memakai layanan termurah yang sanggup membawa paket yang sama.
     */
    public record Insights(String topCourier, int topCourierCount, long potentialSavings, int improvableCount) {
    }

    private record Inputs(Parcel parcel, long extraFee) {
    }

    private final IShippingServiceRepository serviceRepository;
    private final IShipmentEstimateRepository estimateRepository;

    public ShipmentUseCase(
            IShippingServiceRepository serviceRepository,
            IShipmentEstimateRepository estimateRepository
    ) {
        this.serviceRepository = serviceRepository;
        this.estimateRepository = estimateRepository;
    }

    // ------------------------------------------------------------------
    // Hitung & bandingkan
    // ------------------------------------------------------------------

    /** Menghitung biaya untuk satu layanan tanpa menyimpan. */
    public Quote calculate(int serviceId, ShipmentRequest request)
            throws EntityNotFoundException, ValidationException {
        ShippingService service = requireService(serviceId);
        Inputs inputs = parseInputs(request);
        return new Quote(service, service.quote(inputs.parcel(), request.insured(), inputs.extraFee()));
    }

    /** Membandingkan semua layanan di katalog; hasil diurutkan dari biaya termurah. */
    public Comparison compare(ShipmentRequest request) throws ValidationException {
        Inputs inputs = parseInputs(request);
        List<Quote> quotes = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        for (ShippingService service : serviceRepository.findAll()) {
            try {
                quotes.add(new Quote(service, service.quote(inputs.parcel(), request.insured(), inputs.extraFee())));
            } catch (ValidationException ex) {
                skipped.add(service.label() + ": " + ex.getMessage());
            }
        }
        quotes.sort(Comparator.comparingLong((Quote quote) -> quote.cost().total()));
        return new Comparison(List.copyOf(quotes), List.copyOf(skipped));
    }

    // ------------------------------------------------------------------
    // CRUD estimasi
    // ------------------------------------------------------------------

    /** Menghitung dan menyimpan estimasi baru milik pengguna. */
    public ShipmentEstimate save(int userId, int serviceId, ShipmentRequest request, String photoPath)
            throws EntityNotFoundException, ValidationException {
        Shipment shipment = buildShipment(serviceId, request);
        return estimateRepository.save(new ShipmentEstimate(0, userId, shipment, photoPath, LocalDateTime.now()));
    }

    /** Menghitung ulang dan mengubah estimasi milik pengguna; {@code photoPath == null} mempertahankan foto lama. */
    public ShipmentEstimate update(int userId, int id, int serviceId, ShipmentRequest request, String photoPath)
            throws EntityNotFoundException, ValidationException {
        ShipmentEstimate existing = requireOwned(userId, id);
        Shipment shipment = buildShipment(serviceId, request);
        ShipmentEstimate updated = new ShipmentEstimate(
                existing.id(),
                userId,
                shipment,
                photoPath == null ? existing.photoPath() : photoPath,
                existing.createdAt());
        estimateRepository.update(updated);
        return updated;
    }

    /** Menghapus estimasi milik pengguna. */
    public void remove(int userId, int id) throws EntityNotFoundException, ValidationException {
        ShipmentEstimate existing = requireOwned(userId, id);
        estimateRepository.deleteById(existing.id());
    }

    /**
     * Daftar estimasi milik pengguna dengan pencarian (rute, kurir, layanan, catatan),
     * filter kurir, dan urutan. Keyword/kurir kosong diabaikan; sort null memakai Terbaru.
     */
    public List<ShipmentEstimate> list(int userId, String keyword, String courier, ShipmentSort sort) {
        ShipmentSort order = sort == null ? ShipmentSort.NEWEST_FIRST : sort;
        String lowerKeyword = keyword == null ? "" : keyword.trim().toLowerCase();
        boolean anyCourier = courier == null || courier.isBlank();
        return estimateRepository.findByUserId(userId).stream()
                .filter(item -> anyCourier || item.shipment().service().courier().equalsIgnoreCase(courier.trim()))
                .filter(item -> searchableText(item).contains(lowerKeyword))
                .sorted(order.comparator())
                .toList();
    }

    /** Semua estimasi dari semua pengguna (khusus admin), terbaru di atas. */
    public List<ShipmentEstimate> listAll() {
        return estimateRepository.findAll().stream()
                .sorted(ShipmentSort.NEWEST_FIRST.comparator())
                .toList();
    }

    /** Ringkasan estimasi milik pengguna. */
    public Summary summary(int userId) {
        List<ShipmentEstimate> items = estimateRepository.findByUserId(userId);
        long total = items.stream().mapToLong(ShipmentEstimate::totalCost).sum();
        long average = items.isEmpty() ? 0L : total / items.size();
        long lowest = items.stream().mapToLong(ShipmentEstimate::totalCost).min().orElse(0L);
        return new Summary(items.size(), total, average, lowest);
    }

    /** Distribusi estimasi per kurir, diurutkan dari total biaya terbesar. */
    public List<CourierShare> courierBreakdown(int userId) {
        Map<String, long[]> grouped = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (ShipmentEstimate item : estimateRepository.findByUserId(userId)) {
            long[] slot = grouped.computeIfAbsent(item.shipment().service().courier(), key -> new long[2]);
            slot[0]++;
            slot[1] += item.totalCost();
        }
        return grouped.entrySet().stream()
                .map(entry -> new CourierShare(entry.getKey(), (int) entry.getValue()[0], entry.getValue()[1]))
                .sorted(Comparator.comparingLong(CourierShare::totalCost).reversed()
                        .thenComparing(CourierShare::courier, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    /**
     * Mencari layanan di {@code catalog} yang lebih murah untuk paket yang sama (berat, ukuran, asuransi, dan
     * biaya tambahan identik). Kosong bila estimasi ini sudah yang termurah. Katalog dikirim dari luar agar
     * pemanggil yang memeriksa banyak estimasi cukup membaca katalog sekali.
     */
    public Optional<Quote> cheaperAlternative(ShipmentEstimate estimate, List<ShippingService> catalog) {
        Shipment shipment = estimate.shipment();
        Quote best = null;
        for (ShippingService service : catalog) {
            try {
                CostBreakdown cost = service.quote(shipment.parcel(), shipment.insured(), shipment.cost().extraFee());
                boolean cheaperThanCurrent = cost.total() < estimate.totalCost();
                boolean cheaperThanBest = best == null || cost.total() < best.cost().total();
                if (cheaperThanCurrent && cheaperThanBest) {
                    best = new Quote(service, cost);
                }
            } catch (ValidationException ex) {
                // Layanan ini tidak sanggup membawa paket tersebut (melebihi batas berat): dilewati.
            }
        }
        return Optional.ofNullable(best);
    }

    /** Wawasan penghematan untuk seluruh estimasi milik pengguna. */
    public Insights insights(int userId) {
        Optional<CourierShare> top = courierBreakdown(userId).stream()
                .max(Comparator.comparingInt(CourierShare::count));
        List<ShippingService> catalog = serviceRepository.findAll();
        long savings = 0L;
        int improvable = 0;
        for (ShipmentEstimate item : estimateRepository.findByUserId(userId)) {
            Optional<Quote> alternative = cheaperAlternative(item, catalog);
            if (alternative.isPresent()) {
                savings += item.totalCost() - alternative.get().cost().total();
                improvable++;
            }
        }
        return new Insights(
                top.map(CourierShare::courier).orElse(""),
                top.map(CourierShare::count).orElse(0),
                savings,
                improvable);
    }

    // ------------------------------------------------------------------
    // Internal
    // ------------------------------------------------------------------

    private static String searchableText(ShipmentEstimate item) {
        Shipment shipment = item.shipment();
        return (shipment.route().origin() + " " + shipment.route().destination() + " "
                + shipment.service().label() + " " + shipment.note()).toLowerCase();
    }

    private ShippingService requireService(int serviceId) throws EntityNotFoundException {
        Optional<ShippingService> found = serviceRepository.findById(serviceId);
        if (found.isEmpty()) {
            throw new EntityNotFoundException("Layanan", serviceId);
        }
        return found.get();
    }

    private ShipmentEstimate requireOwned(int userId, int id) throws EntityNotFoundException, ValidationException {
        if (id <= 0) {
            throw new ValidationException("ID estimasi tidak valid");
        }
        Optional<ShipmentEstimate> found = estimateRepository.findById(id);
        if (found.isEmpty()) {
            throw new EntityNotFoundException(ENTITY_NAME, id);
        }
        if (found.get().userId() != userId) {
            throw new ValidationException("Estimasi tidak milik pengguna ini");
        }
        return found.get();
    }

    private Shipment buildShipment(int serviceId, ShipmentRequest request)
            throws EntityNotFoundException, ValidationException {
        String origin = InputParser.requireText(request.origin(), "Kota asal", MAX_PLACE_LENGTH);
        String destination = InputParser.requireText(request.destination(), "Kota tujuan", MAX_PLACE_LENGTH);
        String note = InputParser.optionalText(request.note(), "Catatan", MAX_NOTE_LENGTH);
        ShippingService service = requireService(serviceId);
        Inputs inputs = parseInputs(request);
        CostBreakdown cost = service.quote(inputs.parcel(), request.insured(), inputs.extraFee());
        return new Shipment(
                new ServiceRef(service.id(), service.courier(), service.serviceName()),
                new Route(origin, destination),
                inputs.parcel(),
                cost,
                note);
    }

    private Inputs parseInputs(ShipmentRequest request) throws ValidationException {
        double weight = InputParser.parseWeight(request.weight());
        int length = InputParser.parseOptionalWholeNumber(request.length(), "Panjang", MAX_DIMENSION_CM);
        int width = InputParser.parseOptionalWholeNumber(request.width(), "Lebar", MAX_DIMENSION_CM);
        int height = InputParser.parseOptionalWholeNumber(request.height(), "Tinggi", MAX_DIMENSION_CM);
        long declaredValue = InputParser.parseOptionalMoney(request.declaredValue(), "Nilai barang");
        if (request.insured() && declaredValue <= 0) {
            throw new ValidationException("Nilai barang wajib diisi untuk asuransi");
        }
        long extraFee = InputParser.parseOptionalMoney(request.extraFee(), "Biaya tambahan");
        return new Inputs(new Parcel(weight, length, width, height, declaredValue), extraFee);
    }
}
