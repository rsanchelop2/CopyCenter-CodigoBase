package es.mjsplayground.acda.jdbc.copycenter.model.service;

import es.mjsplayground.acda.jdbc.copycenter.config.Database;
import es.mjsplayground.acda.jdbc.copycenter.model.dto.ImpresionResumen;
import es.mjsplayground.acda.jdbc.copycenter.model.entity.Cuenta;
import es.mjsplayground.acda.jdbc.copycenter.model.entity.Impresion;
import es.mjsplayground.acda.jdbc.copycenter.model.repository.JdbcCuentaRepository;
import es.mjsplayground.acda.jdbc.copycenter.model.repository.JdbcImpresionRepository;
import es.mjsplayground.acda.jdbc.copycenter.model.repository.PersistenciaException;

import java.net.ConnectException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Servicio de impresiones preparado para completar el registro y la consulta del historial. */
public class ImpresionService {
    private static final Logger log = LoggerFactory.getLogger(ImpresionService.class);
    private final Database database;
    private final JdbcImpresionRepository impresiones = new JdbcImpresionRepository();
    private final JdbcCuentaRepository cuentas = new JdbcCuentaRepository();


    /** Recibe el proveedor de conexiones; los casos de uso son responsables de cerrarlas. */
    public ImpresionService(Database database) {
        this.database = database;
    }

    /** FUN-01: registra una impresión y devuelve su identificador generado. */
    public long registrarImpresion(long cuentaId, int paginas) {
        // TODO: completar la funcionalidad descrita en el enunciado.
        try (Connection conexion = database.abrir()) {
            conexion.setAutoCommit(false);

            if (paginas < 1 || paginas > 100) {
                throw new ReglaNegocioException("Numero de paginas incorrecto.");
            }
            long total = paginas * 10;

            try {
                Cuenta cuenta = cuentas.buscarPorId(conexion, cuentaId);
                if (cuenta == null) {
                    throw new ReglaNegocioException("Cuenta nula");
                }
                if (cuenta.saldoCentimos() < total) {
                    throw new ReglaNegocioException("Saldo insuficiente");
                }
                if (!cuentas.descontarSaldo(conexion, cuentaId, total)) {
                    throw new ReglaNegocioException("No se pudo descontar el saldo");
                }
                long id = impresiones.insertar(conexion, cuentaId, paginas, total);
                conexion.commit();
                return id;
            } catch (SQLException | RuntimeException fallo) {
                try {
                    conexion.rollback();
                } catch (SQLException rollback) {
                    fallo.addSuppressed(rollback);
                }
                if (fallo instanceof SQLException sql) {
                    throw falloPersistencia(sql);
                }
                throw fallo;
            }


        } catch (SQLException fallo) {
            throw falloPersistencia(fallo);
        }

    }

    /** FUN-01: devuelve el historial completo mediante el contrato de presentación. */
    public List<ImpresionResumen> listarImpresiones() {
        // TODO: completar la consulta del historial descrita en el enunciado.
        try (Connection conexion = database.abrir()) {
            return impresiones.listar(conexion).stream()
                    .map(impresion -> new ImpresionResumen(
                            impresion.id(),
                            impresion.cuenta_id(),
                            impresion.paginas(),
                            impresion.total_centimos()))
                    .toList();
        } catch (SQLException fallo) {
            throw  falloPersistencia(fallo);
        }

    }

    /** El detalle técnico se registra; la interfaz recibe un mensaje y conserva la causa. */
    private PersistenciaException falloPersistencia(SQLException fallo) {
        log.error("Fallo de persistencia en impresiones", fallo);
        return new PersistenciaException(
                "No se pudo completar la operación. Comprueba el acceso a la base y el registro técnico.",
                fallo);
    }
}
