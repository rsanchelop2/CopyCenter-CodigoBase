package es.mjsplayground.acda.jdbc.copycenter.controller;

import es.mjsplayground.acda.jdbc.copycenter.model.entity.Cuenta;
import es.mjsplayground.acda.jdbc.copycenter.model.repository.PersistenciaException;
import es.mjsplayground.acda.jdbc.copycenter.model.service.CuentaService;
import es.mjsplayground.acda.jdbc.copycenter.model.service.ImpresionService;
import es.mjsplayground.acda.jdbc.copycenter.model.service.FuncionalidadPendienteException;
import es.mjsplayground.acda.jdbc.copycenter.model.service.ReglaNegocioException;
import es.mjsplayground.acda.jdbc.copycenter.view.CopyCenterView;
import java.util.List;
import javafx.scene.control.TextField;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Recoge entradas, invoca los servicios y presenta sus resultados y errores. */
public final class CopyCenterController {
    private static final Logger log = LoggerFactory.getLogger(CopyCenterController.class);
    private final CuentaService cuentaService;
    private final ImpresionService impresionService;
    private final CopyCenterView vista;

    public CopyCenterController(CuentaService cuentaService, ImpresionService impresionService,
            CopyCenterView vista) {
        this.cuentaService = cuentaService;
        this.impresionService = impresionService;
        this.vista = vista;
        conectarEventos();
        ejecutar(() -> actualizarCuentas());
    }

    private void conectarEventos() {
        vista.nueva.setOnAction(evento -> vista.mostrarAlta(true));
        vista.cancelar.setOnAction(evento -> limpiarAlta());
        vista.actualizar.setOnAction(evento -> ejecutar(() -> {
            actualizarCuentas();
            informar("Listado actualizado.", false);
        }));
        vista.filtrar.setOnAction(evento -> ejecutar(() -> {
            long minimo = entero(vista.saldoMinimo);
            vista.cuentas.getItems().setAll(cuentaService.buscarPorSaldoMinimo(minimo));
            informar("Filtro aplicado: " + vista.cuentas.getItems().size() + " cuentas.", false);
        }));
        vista.crear.setOnAction(evento -> ejecutar(() -> {
            String titular = vista.titular.getText();
            long saldoInicial = entero(vista.saldoInicial);
            long id = cuentaService.crearCuenta(titular, saldoInicial);
            actualizarCuentas();
            limpiarAlta();
            informar("Cuenta " + id + " creada.", false);
        }));
        vista.cuentas.getSelectionModel().selectedItemProperty().addListener((observable, anterior, cuenta) -> {
            vista.recargar.setDisable(cuenta == null);
            if (cuenta == null) {
                vista.seleccion.setText("Sin cuenta seleccionada");
            } else {
                vista.seleccion.setText(cuenta.id() + " · " + cuenta.titular()
                        + " · Saldo: " + CopyCenterView.euros(cuenta.saldoCentimos()));
            }
        });
        vista.recargar.setOnAction(evento -> ejecutar(() -> {
            Cuenta cuenta = vista.cuentas.getSelectionModel().getSelectedItem();
            // Solo se valida el formato: el signo corresponde al cuentaService.
            cuentaService.recargarSaldo(cuenta.id(), entero(vista.recarga));
            actualizarCuentas();
            vista.recarga.clear();
            informar("Recarga realizada.", false);
        }));
        vista.cuentaImpresion.valueProperty().addListener((observable, anterior, cuenta) -> {
            vista.registrar.setDisable(cuenta == null);
            if (cuenta == null) {
                vista.saldoImpresion.setText("Selecciona una cuenta");
            } else {
                vista.saldoImpresion.setText("Saldo disponible: " + CopyCenterView.euros(cuenta.saldoCentimos()));
            }
        });
        vista.registrar.setOnAction(evento -> ejecutar(() -> {
            Cuenta cuenta = vista.cuentaImpresion.getValue();
            int paginas = Math.toIntExact(entero(vista.paginas));
            long id = impresionService.registrarImpresion(cuenta.id(), paginas);
            actualizarCuentas();
            actualizarHistorial();
            vista.paginas.clear();
            informar("Impresión " + id + " registrada. Saldo e historial actualizados.", false);
        }));
        vista.actualizarHistorial.setOnAction(evento -> ejecutar(() -> {
            actualizarHistorial();
            informar("Historial actualizado.", false);
        }));
        vista.pestanas.getSelectionModel().selectedIndexProperty().addListener((observable, anterior, indice) -> {
            if (indice.intValue() == 1) {
                ejecutar(() -> {
                    actualizarCuentas();
                    actualizarHistorial();
                    informar("Historial actualizado.", false);
                });
            }
        });
    }

    /** Conserva la selección por clave aunque los objetos se vuelvan a consultar. */
    private void actualizarCuentas() {
        Cuenta seleccionada = vista.cuentas.getSelectionModel().getSelectedItem();
        Cuenta impresion = vista.cuentaImpresion.getValue();
        List<Cuenta> cuentas = cuentaService.listarCuentas();
        vista.cuentas.getItems().setAll(cuentas);
        vista.cuentaImpresion.getItems().setAll(cuentas);
        for (Cuenta cuenta : cuentas) {
            if (seleccionada != null && cuenta.id() == seleccionada.id()) {
                vista.cuentas.getSelectionModel().select(cuenta);
            }
            if (impresion != null && cuenta.id() == impresion.id()) {
                vista.cuentaImpresion.setValue(cuenta);
            }
        }
    }

    private void actualizarHistorial() {
        vista.historial.getItems().setAll(impresionService.listarImpresiones());
    }

    private void limpiarAlta() {
        vista.titular.clear();
        vista.saldoInicial.clear();
        vista.mostrarAlta(false);
    }

    private long entero(TextField campo) {
        return Long.parseLong(campo.getText().strip());
    }

    /** Gestiona errores sin presentar detalles SQL ni anunciar éxitos inexistentes. */
    private void ejecutar(Runnable operacion) {
        try {
            operacion.run();
        } catch (NumberFormatException | ArithmeticException fallo) {
            informar("Introduce números enteros dentro del rango permitido, sin decimales.", true);
        } catch (ReglaNegocioException | FuncionalidadPendienteException fallo) {
            informar(fallo.getMessage(), true);
        } catch (PersistenciaException fallo) {
            informar(fallo.getMessage(), true);
        } catch (RuntimeException fallo) {
            log.error("Fallo inesperado de interfaz", fallo);
            informar("No se pudo completar la operación. Consulta el registro técnico.", true);
        }
    }

    private void informar(String texto, boolean error) {
        vista.mensaje.setText(texto);
        vista.mensaje.getStyleClass().remove("error");
        if (error) {
            vista.mensaje.getStyleClass().add("error");
        }
    }
}
