package org.delcom.ifs25013springbootdeliverycost.adapter.repository;

import org.delcom.ifs25013springbootdeliverycost.domain.entity.ShippingService;
import org.delcom.ifs25013springbootdeliverycost.domain.repository.IShippingServiceRepository;

import java.util.Optional;

/**
 * Implementasi in-memory katalog layanan (dipakai pada unit test); produksi memakai
 * {@link JdbcShippingServiceRepository}.
 */
public class ShippingServiceRepository extends InMemoryRepository<ShippingService, Integer>
        implements IShippingServiceRepository {
    private int idCounter = 0;

    public ShippingServiceRepository() {
        super(ShippingService::id);
    }

    @Override
    public ShippingService save(ShippingService entity) {
        return super.save(entity.withId(++idCounter));
    }

    @Override
    public void update(ShippingService entity) {
        deleteById(entity.id());
        data.add(entity);
    }

    @Override
    public Optional<ShippingService> findByCourierAndName(String courier, String serviceName) {
        return findBy(item -> item.courier().equalsIgnoreCase(courier)
                && item.serviceName().equalsIgnoreCase(serviceName)).stream().findFirst();
    }
}
