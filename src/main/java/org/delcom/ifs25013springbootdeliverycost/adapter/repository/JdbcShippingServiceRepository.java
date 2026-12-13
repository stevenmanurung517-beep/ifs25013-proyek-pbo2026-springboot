package org.delcom.ifs25013springbootdeliverycost.adapter.repository;

import org.delcom.ifs25013springbootdeliverycost.domain.entity.ShippingService;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.Tariff;
import org.delcom.ifs25013springbootdeliverycost.domain.repository.IShippingServiceRepository;

import javax.sql.DataSource;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Repository katalog layanan pengiriman berbasis JDBC (PostgreSQL).
 */
public class JdbcShippingServiceRepository implements IShippingServiceRepository {
    private static final String COLUMNS =
            "id, courier, service_name, base_fee, price_per_kg, max_weight_kg, estimated_days, image_path, updated_at";

    private final JdbcSupport jdbc;

    public JdbcShippingServiceRepository(DataSource dataSource) {
        this.jdbc = new JdbcSupport(dataSource);
    }

    @Override
    public List<ShippingService> findAll() {
        return jdbc.query("SELECT " + COLUMNS + " FROM shipping_services ORDER BY courier, service_name",
                statement -> { }, JdbcShippingServiceRepository::mapRow, "Gagal membaca daftar layanan");
    }

    @Override
    public Optional<ShippingService> findById(Integer id) {
        return jdbc.queryOne("SELECT " + COLUMNS + " FROM shipping_services WHERE id = ?",
                statement -> statement.setInt(1, id), JdbcShippingServiceRepository::mapRow, "Gagal membaca layanan");
    }

    @Override
    public Optional<ShippingService> findByCourierAndName(String courier, String serviceName) {
        return jdbc.queryOne(
                "SELECT " + COLUMNS + " FROM shipping_services WHERE LOWER(courier) = LOWER(?) AND LOWER(service_name) = LOWER(?)",
                statement -> {
                    statement.setString(1, courier);
                    statement.setString(2, serviceName);
                },
                JdbcShippingServiceRepository::mapRow,
                "Gagal mencari layanan");
    }

    @Override
    public ShippingService save(ShippingService entity) {
        int id = jdbc.insert(
                "INSERT INTO shipping_services (courier, service_name, base_fee, price_per_kg, max_weight_kg, "
                        + "estimated_days, image_path, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                statement -> bind(statement, entity),
                "Gagal menyimpan layanan");
        return entity.withId(id);
    }

    @Override
    public boolean deleteById(Integer id) {
        return jdbc.update("DELETE FROM shipping_services WHERE id = ?",
                statement -> statement.setInt(1, id), "Gagal menghapus layanan") > 0;
    }

    @Override
    public void update(ShippingService entity) {
        jdbc.update(
                "UPDATE shipping_services SET courier = ?, service_name = ?, base_fee = ?, price_per_kg = ?, "
                        + "max_weight_kg = ?, estimated_days = ?, image_path = ?, updated_at = ? WHERE id = ?",
                statement -> {
                    bind(statement, entity);
                    statement.setInt(9, entity.id());
                },
                "Gagal mengubah layanan");
    }

    @Override
    public List<ShippingService> findBy(Predicate<ShippingService> predicate) {
        return findAll().stream().filter(predicate).toList();
    }

    private static void bind(java.sql.PreparedStatement statement, ShippingService entity) throws SQLException {
        statement.setString(1, entity.courier());
        statement.setString(2, entity.serviceName());
        statement.setLong(3, entity.tariff().baseFee());
        statement.setLong(4, entity.tariff().pricePerKg());
        statement.setInt(5, entity.tariff().maxWeightKg());
        statement.setInt(6, entity.tariff().estimatedDays());
        statement.setString(7, entity.imagePath());
        statement.setTimestamp(8, Timestamp.valueOf(entity.updatedAt()));
    }

    private static ShippingService mapRow(ResultSet rs) throws SQLException {
        return new ShippingService(
                rs.getInt("id"),
                rs.getString("courier"),
                rs.getString("service_name"),
                new Tariff(
                        rs.getLong("base_fee"),
                        rs.getLong("price_per_kg"),
                        rs.getInt("max_weight_kg"),
                        rs.getInt("estimated_days")),
                rs.getString("image_path"),
                rs.getTimestamp("updated_at").toLocalDateTime()
        );
    }
}
