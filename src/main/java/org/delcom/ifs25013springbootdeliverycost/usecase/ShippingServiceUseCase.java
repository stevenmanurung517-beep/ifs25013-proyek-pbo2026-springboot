package org.delcom.ifs25013springbootdeliverycost.usecase;

import org.delcom.ifs25013springbootdeliverycost.domain.entity.ServiceSort;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.ShippingService;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.Tariff;
import org.delcom.ifs25013springbootdeliverycost.domain.exception.EntityNotFoundException;
import org.delcom.ifs25013springbootdeliverycost.domain.exception.ValidationException;
import org.delcom.ifs25013springbootdeliverycost.domain.repository.IShipmentEstimateRepository;
import org.delcom.ifs25013springbootdeliverycost.domain.repository.IShippingServiceRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Use case pengelolaan katalog layanan pengiriman (kurir, tarif, batas berat, lama kirim).
 */
public class ShippingServiceUseCase {

    private static final String ENTITY_NAME = "Layanan";

    /** Tarif contoh (ilustrasi) yang dimuat saat katalog masih kosong. */
    private static final List<ServiceForm> DEFAULT_SERVICES = List.of(
            new ServiceForm("JNE", "REG", "2000", "10000", "30", "3"),
            new ServiceForm("JNE", "YES", "5000", "22000", "20", "1"),
            new ServiceForm("J&T Express", "EZ", "2000", "9500", "50", "3"),
            new ServiceForm("SiCepat", "REG", "1500", "9000", "40", "3"),
            new ServiceForm("SiCepat", "BEST", "3000", "15000", "30", "1"),
            new ServiceForm("AnterAja", "Reguler", "2000", "9000", "50", "4"),
            new ServiceForm("POS Indonesia", "Pos Reguler", "3000", "8000", "30", "5"),
            new ServiceForm("Lion Parcel", "REGPACK", "2500", "8500", "100", "4")
    );

    /** Ringkasan katalog untuk kartu dashboard. */
    public record Summary(int totalServices, int totalCouriers) {
    }

    private final IShippingServiceRepository serviceRepository;
    private final IShipmentEstimateRepository estimateRepository;

    public ShippingServiceUseCase(
            IShippingServiceRepository serviceRepository,
            IShipmentEstimateRepository estimateRepository
    ) {
        this.serviceRepository = serviceRepository;
        this.estimateRepository = estimateRepository;
    }

    /** Daftar layanan dengan pencarian (kurir/layanan) dan urutan; sort null memakai Kurir A-Z. */
    public List<ShippingService> list(String keyword, ServiceSort sort) {
        ServiceSort order = sort == null ? ServiceSort.NAME_ASC : sort;
        String lowerKeyword = keyword == null ? "" : keyword.trim().toLowerCase();
        return serviceRepository.findAll().stream()
                .filter(item -> item.label().toLowerCase().contains(lowerKeyword))
                .sorted(order.comparator())
                .toList();
    }

    /** Nama kurir unik, urut A-Z. */
    public List<String> listCouriers() {
        return serviceRepository.findAll().stream()
                .map(ShippingService::courier)
                .distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
    }

    public ShippingService get(int id) throws EntityNotFoundException {
        return serviceRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(ENTITY_NAME, id));
    }

    public Summary summary() {
        List<ShippingService> items = serviceRepository.findAll();
        long couriers = items.stream().map(ShippingService::courier).distinct().count();
        return new Summary(items.size(), (int) couriers);
    }

    /** Menambah layanan baru; kombinasi kurir + nama layanan harus unik. */
    public ShippingService add(ServiceForm form, String imagePath) throws ValidationException {
        ShippingService candidate = build(0, form, imagePath);
        if (serviceRepository.findByCourierAndName(candidate.courier(), candidate.serviceName()).isPresent()) {
            throw new ValidationException("Layanan " + candidate.label() + " sudah ada di katalog");
        }
        return serviceRepository.save(candidate);
    }

    /** Mengubah layanan; {@code imagePath == null} berarti gambar lama dipertahankan. */
    public ShippingService update(int id, ServiceForm form, String imagePath)
            throws EntityNotFoundException, ValidationException {
        ShippingService existing = get(id);
        ShippingService candidate = build(id, form, imagePath == null ? existing.imagePath() : imagePath);
        Optional<ShippingService> duplicate =
                serviceRepository.findByCourierAndName(candidate.courier(), candidate.serviceName());
        if (duplicate.isPresent() && duplicate.get().id() != id) {
            throw new ValidationException("Layanan " + candidate.label() + " sudah ada di katalog");
        }
        serviceRepository.update(candidate);
        return candidate;
    }

    /** Menghapus layanan; ditolak bila masih dipakai estimasi. */
    public void remove(int id) throws EntityNotFoundException, ValidationException {
        get(id);
        int used = estimateRepository.countByServiceId(id);
        if (used > 0) {
            throw new ValidationException("Layanan masih dipakai " + used + " estimasi dan tidak dapat dihapus");
        }
        serviceRepository.deleteById(id);
    }

    /** Memuat tarif contoh bila katalog kosong. Mengembalikan jumlah layanan yang ditambahkan. */
    public int seedDefaultsIfEmpty() throws ValidationException {
        if (!serviceRepository.findAll().isEmpty()) {
            return 0;
        }
        for (ServiceForm form : DEFAULT_SERVICES) {
            serviceRepository.save(build(0, form, null));
        }
        return DEFAULT_SERVICES.size();
    }

    private ShippingService build(int id, ServiceForm form, String imagePath) throws ValidationException {
        String courier = InputParser.requireText(form.courier(), "Nama kurir", 100);
        String serviceName = InputParser.requireText(form.serviceName(), "Nama layanan", 100);
        long baseFee = InputParser.parseMoney(form.baseFee(), "Tarif dasar");
        long pricePerKg = InputParser.parseMoney(form.pricePerKg(), "Tarif per kg");
        if (pricePerKg <= 0) {
            throw new ValidationException("Tarif per kg harus lebih dari 0");
        }
        int maxWeight = InputParser.parseWholeNumber(form.maxWeightKg(), "Batas berat", 10_000);
        if (maxWeight <= 0) {
            throw new ValidationException("Batas berat harus lebih dari 0");
        }
        int days = InputParser.parseWholeNumber(form.estimatedDays(), "Lama pengiriman", 365);
        if (days <= 0) {
            throw new ValidationException("Lama pengiriman harus lebih dari 0 hari");
        }
        return new ShippingService(
                id, courier, serviceName, new Tariff(baseFee, pricePerKg, maxWeight, days),
                imagePath, LocalDateTime.now());
    }
}
