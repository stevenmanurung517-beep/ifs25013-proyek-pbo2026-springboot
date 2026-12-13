package org.delcom.ifs25013springbootdeliverycost.adapter.repository;

import org.delcom.ifs25013springbootdeliverycost.domain.entity.CostBreakdown;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.Parcel;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.Route;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.ServiceRef;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.Shipment;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.ShipmentEstimate;
import org.delcom.ifs25013springbootdeliverycost.domain.repository.IShipmentEstimateRepository;

import javax.sql.DataSource;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Repository estimasi pengiriman berbasis JDBC (PostgreSQL).
 */
public class JdbcShipmentEstimateRepository implements IShipmentEstimateRepository {
    private static final String COLUMNS = "id, user_id, service_id, courier, service_name, origin, destination, "
            + "weight_kg, length_cm, width_cm, height_cm, declared_value, chargeable_kg, base_fee, weight_fee, "
            + "insurance_fee, extra_fee, note, photo_path, created_at";

    private final JdbcSupport jdbc;

    public JdbcShipmentEstimateRepository(DataSource dataSource) {
        this.jdbc = new JdbcSupport(dataSource);
    }

    @Override
    public List<ShipmentEstimate> findAll() {
        return jdbc.query("SELECT " + COLUMNS + " FROM shipment_estimates ORDER BY created_at DESC, id DESC",
                statement -> { }, JdbcShipmentEstimateRepository::mapRow, "Gagal membaca daftar estimasi");
    }

    @Override
    public List<ShipmentEstimate> findByUserId(int userId) {
        return jdbc.query(
                "SELECT " + COLUMNS + " FROM shipment_estimates WHERE user_id = ? ORDER BY created_at DESC, id DESC",
                statement -> statement.setInt(1, userId),
                JdbcShipmentEstimateRepository::mapRow,
                "Gagal membaca estimasi pengguna");
    }

    @Override
    public int countByServiceId(int serviceId) {
        return jdbc.query("SELECT COUNT(*) AS total FROM shipment_estimates WHERE service_id = ?",
                statement -> statement.setInt(1, serviceId),
                rs -> rs.getInt("total"),
                "Gagal menghitung estimasi layanan").get(0);
    }

    @Override
    public Optional<ShipmentEstimate> findById(Integer id) {
        return jdbc.queryOne("SELECT " + COLUMNS + " FROM shipment_estimates WHERE id = ?",
                statement -> statement.setInt(1, id), JdbcShipmentEstimateRepository::mapRow, "Gagal membaca estimasi");
    }

    @Override
    public ShipmentEstimate save(ShipmentEstimate entity) {
        int id = jdbc.insert(
                "INSERT INTO shipment_estimates (user_id, service_id, courier, service_name, origin, destination, "
                        + "weight_kg, length_cm, width_cm, height_cm, declared_value, chargeable_kg, base_fee, "
                        + "weight_fee, insurance_fee, extra_fee, note, photo_path, created_at) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                statement -> bind(statement, entity),
                "Gagal menyimpan estimasi");
        return entity.withId(id);
    }

    @Override
    public boolean deleteById(Integer id) {
        return jdbc.update("DELETE FROM shipment_estimates WHERE id = ?",
                statement -> statement.setInt(1, id), "Gagal menghapus estimasi") > 0;
    }

    @Override
    public void update(ShipmentEstimate entity) {
        jdbc.update(
                "UPDATE shipment_estimates SET user_id = ?, service_id = ?, courier = ?, service_name = ?, "
                        + "origin = ?, destination = ?, weight_kg = ?, length_cm = ?, width_cm = ?, height_cm = ?, "
                        + "declared_value = ?, chargeable_kg = ?, base_fee = ?, weight_fee = ?, insurance_fee = ?, "
                        + "extra_fee = ?, note = ?, photo_path = ?, created_at = ? WHERE id = ?",
                statement -> {
                    bind(statement, entity);
                    statement.setInt(20, entity.id());
                },
                "Gagal mengubah estimasi");
    }

    @Override
    public List<ShipmentEstimate> findBy(Predicate<ShipmentEstimate> predicate) {
        return findAll().stream().filter(predicate).toList();
    }

    private static void bind(PreparedStatement statement, ShipmentEstimate entity) throws SQLException {
        Shipment shipment = entity.shipment();
        Parcel parcel = shipment.parcel();
        CostBreakdown cost = shipment.cost();
        statement.setInt(1, entity.userId());
        statement.setInt(2, shipment.service().serviceId());
        statement.setString(3, shipment.service().courier());
        statement.setString(4, shipment.service().serviceName());
        statement.setString(5, shipment.route().origin());
        statement.setString(6, shipment.route().destination());
        statement.setDouble(7, parcel.weightKg());
        statement.setInt(8, parcel.lengthCm());
        statement.setInt(9, parcel.widthCm());
        statement.setInt(10, parcel.heightCm());
        statement.setLong(11, parcel.declaredValue());
        statement.setInt(12, cost.chargeableKg());
        statement.setLong(13, cost.baseFee());
        statement.setLong(14, cost.weightFee());
        statement.setLong(15, cost.insuranceFee());
        statement.setLong(16, cost.extraFee());
        statement.setString(17, shipment.note());
        statement.setString(18, entity.photoPath());
        statement.setTimestamp(19, Timestamp.valueOf(entity.createdAt()));
    }

    private static ShipmentEstimate mapRow(ResultSet rs) throws SQLException {
        Shipment shipment = new Shipment(
                new ServiceRef(rs.getInt("service_id"), rs.getString("courier"), rs.getString("service_name")),
                new Route(rs.getString("origin"), rs.getString("destination")),
                new Parcel(
                        rs.getDouble("weight_kg"),
                        rs.getInt("length_cm"),
                        rs.getInt("width_cm"),
                        rs.getInt("height_cm"),
                        rs.getLong("declared_value")),
                new CostBreakdown(
                        rs.getInt("chargeable_kg"),
                        rs.getLong("base_fee"),
                        rs.getLong("weight_fee"),
                        rs.getLong("insurance_fee"),
                        rs.getLong("extra_fee")),
                rs.getString("note")
        );
        return new ShipmentEstimate(
                rs.getInt("id"),
                rs.getInt("user_id"),
                shipment,
                rs.getString("photo_path"),
                rs.getTimestamp("created_at").toLocalDateTime()
        );
    }
}
