package org.delcom.ifs25013springbootdeliverycost.adapter.repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Pembantu JDBC murni (PreparedStatement) agar setiap repository tidak mengulang
 * boilerplate koneksi, binding parameter, mapping baris, dan penanganan SQLException.
 */
final class JdbcSupport {

    /** Mengisi parameter PreparedStatement. */
    @FunctionalInterface
    interface Binder {
        void bind(PreparedStatement statement) throws SQLException;
    }

    /** Mengubah satu baris ResultSet menjadi objek. */
    @FunctionalInterface
    interface RowMapper<T> {
        T map(ResultSet resultSet) throws SQLException;
    }

    private final DataSource dataSource;

    JdbcSupport(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    <T> List<T> query(String sql, Binder binder, RowMapper<T> mapper, String errorMessage) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            binder.bind(statement);
            try (ResultSet resultSet = statement.executeQuery()) {
                List<T> rows = new ArrayList<>();
                while (resultSet.next()) {
                    rows.add(mapper.map(resultSet));
                }
                return rows;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException(errorMessage, ex);
        }
    }

    <T> Optional<T> queryOne(String sql, Binder binder, RowMapper<T> mapper, String errorMessage) {
        return query(sql, binder, mapper, errorMessage).stream().findFirst();
    }

    int update(String sql, Binder binder, String errorMessage) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            binder.bind(statement);
            return statement.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException(errorMessage, ex);
        }
    }

    /** Menjalankan INSERT dan mengembalikan ID yang dibuat database. */
    int insert(String sql, Binder binder, String errorMessage) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            binder.bind(statement);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new IllegalStateException("Gagal mendapatkan ID baru: " + errorMessage);
                }
                return keys.getInt(1);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException(errorMessage, ex);
        }
    }
}
