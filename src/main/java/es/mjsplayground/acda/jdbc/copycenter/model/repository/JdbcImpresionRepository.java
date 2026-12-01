package es.mjsplayground.acda.jdbc.copycenter.model.repository;

import es.mjsplayground.acda.jdbc.copycenter.model.entity.Impresion;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class JdbcImpresionRepository {

    public List<Impresion> listar(Connection conexion) throws SQLException {
        List<Impresion> impresions = new ArrayList<>();
        String sql = "SELECT id, cuenta_id, paginas, total_centimos FROM impresion ORDER BY id";
        try (PreparedStatement sentencia = conexion.prepareStatement(sql);
             ResultSet resultado = sentencia.executeQuery()) {
            while (resultado.next()) {
                impresions.add(mapear(resultado));
            }
        }
        return impresions;
    }

    public long insertar (Connection conexion, long cuentaId, int paginas, long total) throws SQLException {
        String sql = "INSERT INTO impresion (cuenta_id, paginas, total_centimos) VALUES (?, ?, ?)";
        try (PreparedStatement sentencia = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            sentencia.setLong(1,cuentaId);
            sentencia.setInt(2, paginas);
            sentencia.setLong(3, total);
            if (sentencia.executeUpdate() != 1) {
                throw new SQLException("No se inserto la impresion");
            }
            try (ResultSet claves = sentencia.getGeneratedKeys()) {
                if (claves.next()) {
                    return claves.getLong(1);
                }
                throw new SQLException("No se recibió el identificador de cuenta.");
            }
        }
    }

    private Impresion mapear(ResultSet resultado) throws SQLException {
        long id = resultado.getLong("id");
        long cuenta_id = resultado.getLong("cuenta_id");
        int paginas = resultado.getInt("paginas");
        long total_centimos = resultado.getLong("total_centimos");
        return new Impresion(id, cuenta_id, paginas, total_centimos);
    }
}
