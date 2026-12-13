package org.delcom.ifs25013springbootdeliverycost.domain.repository;

import org.delcom.ifs25013springbootdeliverycost.domain.entity.ShipmentEstimate;

import java.util.List;

/**
 * Port penyimpanan estimasi pengiriman.
 */
public interface IShipmentEstimateRepository extends IRepository<ShipmentEstimate, Integer> {

    /** Mengambil semua estimasi milik satu pengguna. */
    List<ShipmentEstimate> findByUserId(int userId);

    /** Menghitung jumlah estimasi yang memakai layanan tertentu. */
    int countByServiceId(int serviceId);
}
