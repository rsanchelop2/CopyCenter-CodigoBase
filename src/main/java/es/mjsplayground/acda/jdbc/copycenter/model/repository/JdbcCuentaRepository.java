package es.mjsplayground.acda.jdbc.copycenter.model.repository;

import es.mjsplayground.acda.jdbc.copycenter.model.entity.Cuenta;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** SQL de cuentas. Cierra sentencias y resultados, nunca la conexión prestada. */
public class JdbcCuentaRepository {
    /** Recupera todas las cuentas en orden de identificador. */
    public List<Cuenta> listar(Connection conexion) throws SQLException {
        List<Cuenta> cuentas = new ArrayList<>();
        String sql = "SELECT id, titular, saldo_centimos FROM cuenta ORDER BY id";
        try (PreparedStatement sentencia = conexion.prepareStatement(sql);
                ResultSet resultado = sentencia.executeQuery()) {
            while (resultado.next()) {
                cuentas.add(mapear(resultado));
            }
        }
        return cuentas;
    }

    /** Consulta parametrizada: el mínimo se recibe en céntimos. */
    public List<Cuenta> buscarPorSaldoMinimo(Connection conexion, long minimo) throws SQLException {
        List<Cuenta> cuentas = new ArrayList<>();
        String sql = "SELECT id, titular, saldo_centimos FROM cuenta WHERE saldo_centimos >= ? ORDER BY id";
        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setLong(1, minimo);
            try (ResultSet resultado = sentencia.executeQuery()) {
                while (resultado.next()) {
                    cuentas.add(mapear(resultado));
                }
            }
        }
        return cuentas;
    }

    /** Devuelve null si el identificador no corresponde a ninguna cuenta. */
    public Cuenta buscarPorId(Connection conexion, long cuentaId) throws SQLException {
        String sql = "SELECT id, titular, saldo_centimos FROM cuenta WHERE id = ?";
        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setLong(1, cuentaId);
            try (ResultSet resultado = sentencia.executeQuery()) {
                if (resultado.next()) {
                    return mapear(resultado);
                }
                return null;
            }
        }
    }

    /** Inserta los datos recibidos y recupera la clave generada por SQLite. */
    public long insertar(Connection conexion, String titular, long saldoInicial) throws SQLException {
        String sql = "INSERT INTO cuenta (titular, saldo_centimos) VALUES (?, ?)";
        try (PreparedStatement sentencia = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            sentencia.setString(1, titular);
            sentencia.setLong(2, saldoInicial);
            if (sentencia.executeUpdate() != 1) {
                throw new SQLException("No se insertó la cuenta.");
            }
            try (ResultSet claves = sentencia.getGeneratedKeys()) {
                if (claves.next()) {
                    return claves.getLong(1);
                }
                throw new SQLException("No se recibió el identificador de cuenta.");
            }
        }
    }

    /** La suma y sus límites se validan en el servicio antes de esta escritura. */
    public void actualizarSaldo(Connection conexion, long cuentaId, long saldo) throws SQLException {
        String sql = "UPDATE cuenta SET saldo_centimos = ? WHERE id = ?";
        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setLong(1, saldo);
            sentencia.setLong(2, cuentaId);
            if (sentencia.executeUpdate() != 1) {
                throw new SQLException("No se pudo actualizar la cuenta.");
            }
        }
    }

    /**
     * Descuenta un importe validado por el servicio. Devuelve si afectó una fila.
     * No confirma ni revierte: puede participar en una transacción más amplia.
     */
    public boolean descontarSaldo(Connection conexion, long cuentaId, long importe) throws SQLException {
        String sql = "UPDATE cuenta SET saldo_centimos = saldo_centimos - ?"
                + " WHERE id = ? AND saldo_centimos >= ?";
        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setLong(1, importe);
            sentencia.setLong(2, cuentaId);
            sentencia.setLong(3, importe);
            return sentencia.executeUpdate() == 1;
        }
    }

    /** Convierte la fila actual; el recorrido del cursor corresponde al llamante. */
    private Cuenta mapear(ResultSet resultado) throws SQLException {
        long id = resultado.getLong("id");
        String titular = resultado.getString("titular");
        long saldo = resultado.getLong("saldo_centimos");
        return new Cuenta(id, titular, saldo);
    }
}
