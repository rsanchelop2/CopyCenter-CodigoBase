package es.mjsplayground.acda.jdbc.copycenter.model.service;

import es.mjsplayground.acda.jdbc.copycenter.config.Database;
import es.mjsplayground.acda.jdbc.copycenter.model.entity.Cuenta;
import es.mjsplayground.acda.jdbc.copycenter.model.repository.JdbcCuentaRepository;
import es.mjsplayground.acda.jdbc.copycenter.model.repository.PersistenciaException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Gestión de cuentas: consultas, altas, recargas y sus validaciones. */
public class CuentaService {
    private static final Logger log = LoggerFactory.getLogger(CuentaService.class);
    private static final long SALDO_MAXIMO = 100_000_000L;
    private final Database database;
    private final JdbcCuentaRepository cuentas = new JdbcCuentaRepository();

    public CuentaService(Database database) {
        this.database = database;
    }

    /** Abre y cierra la conexión propia de esta consulta. */
    public List<Cuenta> listarCuentas() {
        try (Connection conexion = database.abrir()) {
            return cuentas.listar(conexion);
        } catch (SQLException fallo) {
            throw falloPersistencia(fallo);
        }
    }

    /** Devuelve cuentas con saldo igual o superior al mínimo no negativo. */
    public List<Cuenta> buscarPorSaldoMinimo(long saldoMinimo) {
        if (saldoMinimo < 0) {
            throw new ReglaNegocioException("El saldo mínimo no puede ser negativo.");
        }
        try (Connection conexion = database.abrir()) {
            return cuentas.buscarPorSaldoMinimo(conexion, saldoMinimo);
        } catch (SQLException fallo) {
            throw falloPersistencia(fallo);
        }
    }

    /** Valida, elimina espacios exteriores y devuelve la clave de la nueva cuenta. */
    public long crearCuenta(String titular, long saldoInicial) {
        if (titular == null || titular.strip().isEmpty() || titular.strip().length() > 80) {
            throw new ReglaNegocioException("El titular debe tener entre 1 y 80 caracteres.");
        }
        if (saldoInicial < 0 || saldoInicial > SALDO_MAXIMO) {
            throw new ReglaNegocioException("El saldo inicial debe estar entre 0 y 100.000.000 céntimos.");
        }
        try (Connection conexion = database.abrir()) {
            return cuentas.insertar(conexion, titular.strip(), saldoInicial);
        } catch (SQLException fallo) {
            throw falloPersistencia(fallo);
        }
    }

    /** Recarga una cuenta existente. Una entrada inválida no llega a la escritura. */
    public void recargarSaldo(long cuentaId, long importe) {
        try (Connection conexion = database.abrir()) {
            Cuenta cuenta = cuentas.buscarPorId(conexion, cuentaId);
            if (cuenta == null) {
                throw new ReglaNegocioException("Selecciona una cuenta existente.");
            }
            if (importe <= 0) {
                throw new ReglaNegocioException("El importe no puede ser igual o menor que 0");
            }
            long nuevoSaldo;
            try {
                // La suma exacta impide que un desbordamiento se convierta en saldo válido.
                nuevoSaldo = Math.addExact(cuenta.saldoCentimos(), importe);
            } catch (ArithmeticException fallo) {
                throw new ReglaNegocioException("El importe de la recarga es demasiado grande.");
            }
            if (nuevoSaldo < 0 || nuevoSaldo > SALDO_MAXIMO) {
                throw new ReglaNegocioException("El saldo resultante debe estar entre 0 y 100.000.000 céntimos.");
            }
            cuentas.actualizarSaldo(conexion, cuentaId, nuevoSaldo);
        } catch (SQLException fallo) {
            throw falloPersistencia(fallo);
        }
    }

    /** El detalle técnico se registra; la interfaz recibe un mensaje y conserva la causa. */
    private PersistenciaException falloPersistencia(SQLException fallo) {
        log.error("Fallo de persistencia en CopyCenter", fallo);
        return new PersistenciaException(
                "No se pudo completar la operación. Comprueba el acceso a la base y el registro técnico.",
                fallo);
    }
}
