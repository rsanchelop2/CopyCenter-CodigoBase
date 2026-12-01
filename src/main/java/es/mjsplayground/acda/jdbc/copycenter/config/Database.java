package es.mjsplayground.acda.jdbc.copycenter.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/** Proporciona conexiones y prepara el esquema sin sustituir datos existentes. */
public final class Database {
    private final String url;

    /** Recibe una URL JDBC SQLite; la carpeta debe existir antes de abrirla. */
    public Database(String url) {
        this.url = url;
    }

    /** Quien recibe la conexión es responsable de cerrarla. */
    public Connection abrir() throws SQLException {
        Connection conexion = DriverManager.getConnection(url);
        try (Statement sentencia = conexion.createStatement()) {
            // SQLite exige activar la integridad referencial en cada conexión.
            sentencia.execute("PRAGMA foreign_keys = ON");
            sentencia.execute("PRAGMA busy_timeout = 3000");
            return conexion;
        } catch (SQLException fallo) {
            try {
                conexion.close();
            } catch (SQLException cierre) {
                fallo.addSuppressed(cierre);
            }
            throw fallo;
        }
    }

    /** Añade tablas ausentes. Solo una cuenta recién creada recibe datos iniciales. */
    public void preparar() throws SQLException {
        try (Connection conexion = abrir();
                Statement sentencia = conexion.createStatement()) {
            conexion.setAutoCommit(false);
            try {
                boolean nueva;
                try (ResultSet resultado = sentencia.executeQuery(
                        "SELECT COUNT(*) FROM sqlite_master WHERE type = 'table' AND name = 'cuenta'")) {
                    resultado.next();
                    nueva = resultado.getInt(1) == 0;
                }
                sentencia.executeUpdate("""
                        CREATE TABLE IF NOT EXISTS cuenta (
                            id INTEGER PRIMARY KEY,
                            titular TEXT NOT NULL,
                            saldo_centimos INTEGER NOT NULL CHECK (saldo_centimos BETWEEN 0 AND 100000000)
                        )
                        """);
                if (nueva) {
                    sentencia.executeUpdate("""
                            INSERT INTO cuenta (id, titular, saldo_centimos) VALUES
                                (1, 'Ana', 2000), (2, 'Pablo', 500),
                                (3, 'Lucía', 0), (4, 'Daniel', 1000)
                            """);
                }
                // Esquema y datos de arranque quedan preparados juntos.
                try (ResultSet resultado = sentencia.executeQuery("SELECT COUNT(*) FROM sqlite_master WHERE type = 'table' AND name = 'impresion'")) {
                    resultado.next();
                }
                sentencia.executeUpdate("""
                        CREATE TABLE IF NOT EXISTS impresion (
                           id INTEGER PRIMARY KEY,
                           cuenta_id INTEGER NOT NULL REFERENCES cuenta(id),
                           paginas INTEGER NOT NULL CHECK (paginas BETWEEN 1 AND 100),
                           total_centimos INTEGER NOT NULL CHECK (total_centimos = paginas * 10)
                        )
                        """);

                conexion.commit();
            } catch (SQLException | RuntimeException fallo) {
                try {
                    conexion.rollback();
                } catch (SQLException reversion) {
                    fallo.addSuppressed(reversion);
                }
                throw fallo;
            }
        }
    }
}
