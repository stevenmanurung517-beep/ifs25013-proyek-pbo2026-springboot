package org.delcom.ifs25013springbootdeliverycost.domain.repository;

import org.delcom.ifs25013springbootdeliverycost.domain.entity.ShippingService;

import java.util.Optional;

/**
 * Port penyimpanan katalog layanan pengiriman.
 */
public interface IShippingServiceRepository extends IRepository<ShippingService, Integer> {

    /** Mencari layanan berdasarkan kurir dan nama layanan (tidak peka huruf besar/kecil). */
    Optional<ShippingService> findByCourierAndName(String courier, String serviceName);
}
