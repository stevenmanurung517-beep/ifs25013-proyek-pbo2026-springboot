package org.delcom.ifs25013springbootdeliverycost.adapter.repository;

import org.delcom.ifs25013springbootdeliverycost.domain.entity.ShipmentEstimate;
import org.delcom.ifs25013springbootdeliverycost.domain.repository.IShipmentEstimateRepository;

import java.util.List;

/**
 * Implementasi in-memory estimasi pengiriman (dipakai pada unit test); produksi memakai
 * {@link JdbcShipmentEstimateRepository}.
 */
public class ShipmentEstimateRepository extends InMemoryRepository<ShipmentEstimate, Integer>
        implements IShipmentEstimateRepository {
    private int idCounter = 0;

    public ShipmentEstimateRepository() {
        super(ShipmentEstimate::id);
    }

    @Override
    public ShipmentEstimate save(ShipmentEstimate entity) {
        return super.save(entity.withId(++idCounter));
    }

    @Override
    public void update(ShipmentEstimate entity) {
        deleteById(entity.id());
        data.add(entity);
    }

    @Override
    public List<ShipmentEstimate> findByUserId(int userId) {
        return findBy(item -> item.userId() == userId);
    }

    @Override
    public int countByServiceId(int serviceId) {
        return findBy(item -> item.shipment().service().serviceId() == serviceId).size();
    }
}
