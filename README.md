# CopyCenter · Código base

La aplicación permite trabajar con las cuentas y reproducir las tres incidencias del enunciado. El registro y la consulta de impresiones muestran un aviso de funcionalidad pendiente. Completa el backend siguiendo `ENUNCIADO.md`, facilitado junto al ZIP. `ImpresionService` ya está creado con sus dos métodos pendientes, el constructor y el acceso a `Database` y `JdbcCuentaRepository`. Debes incorporar `JdbcImpresionRepository` cuando lo crees y completar esos métodos. No necesitas modificar el frontend.

## Abrir en IntelliJ IDEA

Abre la carpeta que contiene `pom.xml` con **Open**, espera la sincronización Maven y selecciona JDK 25. Ejecuta el `main` de `es.mjsplayground.acda.jdbc.copycenter.app.Launcher` con **Run**. Mantén como **Working directory** la raíz de este proyecto.

La primera ejecución crea `datos/copycenter.db` y las cuentas Ana (2000), Pablo (500), Lucía (0) y Daniel (1000), con saldos en céntimos. La base está fuera de los recursos y conserva los cambios. Para empezar otra prueba, selecciona una ruta nueva en **VM options**, por ejemplo `-Dcopycenter.db=datos/prueba.db`.

Los formularios monetarios reciben céntimos enteros; los listados muestran euros. No se necesita un servidor de bases de datos.

## Recorrido del código

```text
Launcher → CopyCenterApp → vista/controlador
                             ├─ CuentaService → JdbcCuentaRepository → SQLite
                             └─ ImpresionService → repositorios de cuentas e impresiones → SQLite
```

El controlador usa `CuentaService` para las cuentas e `ImpresionService` para las impresiones. Después de registrar un trabajo consulta ambos para actualizar saldo e historial.

- `config.Database`: conexiones e inicialización. Quien abre la conexión debe cerrarla.
- `model.entity`: información del dominio, mediante records.
- `model.repository`: SQL y mapeo de resultados; recibe conexiones prestadas y no confirma transacciones.
- `model.service`: `CuentaService` gestiona cuentas; `ImpresionService` valida y calcula las impresiones y coordina su transacción con una misma conexión.
- `model.dto.ImpresionResumen`: los cuatro campos que recibe la tabla del historial.
- `view` y `controller`: formularios, selección, presentación y mensajes; están terminados.

## Contratos de los servicios

| Servicio | Firma | Resultado |
| --- | --- | --- |
| `CuentaService` | `List<Cuenta> listarCuentas()` | Todas las cuentas, ordenadas por ID |
| `CuentaService` | `List<Cuenta> buscarPorSaldoMinimo(long saldoMinimo)` | Cuentas del filtro |
| `CuentaService` | `long crearCuenta(String titular, long saldoInicial)` | ID generado de la nueva cuenta |
| `CuentaService` | `void recargarSaldo(long cuentaId, long importe)` | Recarga o excepción |
| `ImpresionService` | `long registrarImpresion(long cuentaId, int paginas)` | ID generado de la impresión |
| `ImpresionService` | `List<ImpresionResumen> listarImpresiones()` | Historial completo; vacío si no hay impresiones |

Importes e identificadores: `long`; páginas: `int`. `ImpresionResumen` es un record con `id()`, `cuentaId()`, `paginas()` y `totalCentimos()`.

`CuentaService(Database)` e `ImpresionService(Database)` reciben el mismo proveedor de conexiones. Las operaciones de impresión abren su propia conexión y la prestan a los dos repositorios; no delegan la transacción en `CuentaService`.

Las entradas inválidas se comunican mediante `ReglaNegocioException`. Los fallos técnicos se encapsulan en `PersistenciaException`, conservando su causa. La interfaz los diferencia de `FuncionalidadPendienteException`, que señala una operación aún sin implementar. No se deben simular resultados satisfactorios.

`JdbcCuentaRepository.buscarPorId(Connection, long)` devuelve `Cuenta` o `null`. `descontarSaldo(Connection, long, long)` devuelve un booleano que indica si modificó una fila. No cierra la conexión ni hace `commit` o `rollback`.

## Vía técnica opcional

Maven Wrapper está incluido. Para usarlo desde una terminal, configura `JAVA_HOME` apuntando al JDK 25 y ejecuta los comandos **desde esta carpeta**:

```text
.\mvnw.cmd clean package
.\mvnw.cmd javafx:run
```

En Linux o macOS: `./mvnw clean package` y `./mvnw javafx:run`. La primera ejecución necesita conexión para descargar Maven y dependencias. Los avisos de acceso nativo de Java 25 pueden aparecer con las versiones docentes entregadas; no son errores de compilación.

El logging escribe en la consola mediante SLF4J y Log4j2, con detalles técnicos que la interfaz no expone.

## Tecnologías

Java 25; JavaFX 25.0.2; SQLite JDBC 3.53.4.0; SLF4J 2.0.17; Log4j2 2.25.3. Maven Wrapper 3.3.4 descarga Maven 3.9.9. El POM incluye JUnit 5.11.4 como dependencia de pruebas.

© Mikel Aingeru Jorge Soteras. Icono MJS Playground reutilizado de los proyectos docentes ACDA. Los scripts de Maven Wrapper conservan su cabecera Apache License 2.0.
