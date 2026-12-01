package es.mjsplayground.acda.jdbc.copycenter.view;

import es.mjsplayground.acda.jdbc.copycenter.model.dto.ImpresionResumen;
import es.mjsplayground.acda.jdbc.copycenter.model.entity.Cuenta;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.function.Function;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

/** Construye los formularios y las tablas. No conoce SQL ni reglas del negocio. */
public final class CopyCenterView extends BorderPane {
    public final TableView<Cuenta> cuentas = new TableView<>();
    public final TableView<ImpresionResumen> historial = new TableView<>();
    public final ComboBox<Cuenta> cuentaImpresion = new ComboBox<>();
    public final TextField titular = campo("titular", "Nombre del titular");
    public final TextField saldoInicial = campo("saldoInicial", "Ej.: 2000");
    public final TextField saldoMinimo = campo("saldoMinimo", "Ej.: 500");
    public final TextField recarga = campo("recarga", "Ej.: 500");
    public final TextField paginas = campo("paginas", "Ej.: 25");
    public final Button crear = boton("crear", "Crear cuenta");
    public final Button nueva = boton("nueva", "Nueva cuenta");
    public final Button cancelar = boton("cancelar", "Cancelar");
    public final Button filtrar = boton("filtrar", "Filtrar");
    public final Button actualizar = boton("actualizar", "Actualizar listado");
    public final Button recargar = boton("recargar", "Recargar saldo");
    public final Button registrar = boton("registrar", "Registrar impresión");
    public final Button actualizarHistorial = boton("actualizarHistorial", "Actualizar historial");
    public final Label mensaje = new Label("Selecciona una cuenta para recargar su saldo.");
    public final Label seleccion = new Label("Sin cuenta seleccionada");
    public final Label saldoImpresion = new Label("Selecciona una cuenta");
    public final TabPane pestanas = new TabPane();
    private final VBox formularioAlta;

    public CopyCenterView() {
        getStyleClass().add("aplicacion");
        Label titulo = new Label("CopyCenter");
        titulo.getStyleClass().add("titulo");
        Label subtitulo = new Label("Cuentas prepago · Impresiones");
        VBox cabecera = new VBox(4, titulo, subtitulo);
        cabecera.getStyleClass().add("cabecera");
        setTop(cabecera);

        cuentas.setId("cuentas");
        historial.setId("historial");
        columna(cuentas, "ID", cuenta -> Long.toString(cuenta.id()));
        columna(cuentas, "Titular", Cuenta::titular);
        columna(cuentas, "Saldo disponible (€)", cuenta -> euros(cuenta.saldoCentimos()));
        columna(historial, "ID impresión", trabajo -> Long.toString(trabajo.id()));
        columna(historial, "ID cuenta", trabajo -> Long.toString(trabajo.cuentaId()));
        columna(historial, "Páginas", trabajo -> Integer.toString(trabajo.paginas()));
        columna(historial, "Importe total (€)", trabajo -> euros(trabajo.totalCentimos()));

        formularioAlta = tarjeta("Nueva cuenta", fila(
                grupo("Titular", titular), grupo("Saldo inicial (céntimos)", saldoInicial), crear, cancelar));
        mostrarAlta(false);
        VBox panelCuentas = new VBox(12,
                fila(new Label("Cuentas"), nueva, actualizar),
                tarjeta("Consulta de saldo", fila(grupo("Saldo mínimo (céntimos)", saldoMinimo), filtrar)),
                formularioAlta, cuentas,
                tarjeta("Recargar cuenta seleccionada", seleccion,
                        fila(grupo("Importe (céntimos)", recarga), recargar)));
        VBox.setVgrow(cuentas, Priority.ALWAYS);
        cuentas.setPrefHeight(230);

        cuentaImpresion.setId("cuentaImpresion");
        cuentaImpresion.setMaxWidth(Double.MAX_VALUE);
        cuentaImpresion.setPrefWidth(320);
        cuentaImpresion.setConverter(new StringConverter<Cuenta>() {
            @Override
            public String toString(Cuenta cuenta) {
                if (cuenta == null) {
                    return "";
                }
                return cuenta.id() + " · " + cuenta.titular() + " · " + euros(cuenta.saldoCentimos());
            }

            @Override
            public Cuenta fromString(String texto) {
                return null;
            }
        });
        VBox panelImpresiones = new VBox(12,
                tarjeta("Nuevo trabajo · 0,10 € por página",
                        fila(grupo("Cuenta", cuentaImpresion), grupo("Páginas (1–100)", paginas), registrar),
                        saldoImpresion),
                fila(new Label("Historial de impresiones"), actualizarHistorial), historial);
        VBox.setVgrow(historial, Priority.ALWAYS);
        historial.setPrefHeight(300);
        pestanas.getTabs().addAll(pestana("Cuentas", panelCuentas), pestana("Impresiones", panelImpresiones));
        pestanas.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        setCenter(pestanas);
        mensaje.setId("mensaje");
        mensaje.setWrapText(true);
        mensaje.setMaxWidth(Double.MAX_VALUE);
        mensaje.getStyleClass().add("mensaje");
        setBottom(mensaje);
        recargar.setDisable(true);
        registrar.setDisable(true);
    }

    /** Oculta por completo el formulario y devuelve su espacio al listado. */
    public void mostrarAlta(boolean visible) {
        formularioAlta.setVisible(visible);
        formularioAlta.setManaged(visible);
        if (visible) {
            titular.requestFocus();
        }
    }

    /** Los importes se formatean sin pasar por coma flotante. */
    public static String euros(long centimos) {
        NumberFormat formato = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-ES"));
        return formato.format(BigDecimal.valueOf(centimos, 2));
    }

    private static TextField campo(String id, String ejemplo) {
        TextField campo = new TextField();
        campo.setId(id);
        campo.setPromptText(ejemplo);
        campo.setPrefColumnCount(14);
        return campo;
    }

    private static Button boton(String id, String texto) {
        Button boton = new Button(texto);
        boton.setId(id);
        return boton;
    }

    private static VBox grupo(String texto, javafx.scene.Node control) {
        Label etiqueta = new Label(texto);
        etiqueta.setLabelFor(control);
        return new VBox(5, etiqueta, control);
    }

    private static FlowPane fila(javafx.scene.Node... controles) {
        FlowPane fila = new FlowPane(12, 10, controles);
        fila.setAlignment(javafx.geometry.Pos.BOTTOM_LEFT);
        return fila;
    }

    private static VBox tarjeta(String texto, javafx.scene.Node... contenido) {
        Label titulo = new Label(texto);
        titulo.getStyleClass().add("titulo-tarjeta");
        VBox tarjeta = new VBox(10, titulo);
        tarjeta.getChildren().addAll(contenido);
        tarjeta.getStyleClass().add("tarjeta");
        return tarjeta;
    }

    private static Tab pestana(String titulo, VBox contenido) {
        contenido.getStyleClass().add("contenido");
        ScrollPane scroll = new ScrollPane(contenido);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(true);
        return new Tab(titulo, scroll);
    }

    private static <T> void columna(TableView<T> tabla, String titulo, Function<T, String> valor) {
        TableColumn<T, String> columna = new TableColumn<>(titulo);
        columna.setCellValueFactory(celda -> new ReadOnlyStringWrapper(valor.apply(celda.getValue())));
        tabla.getColumns().add(columna);
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tabla.setPlaceholder(new Label("No hay registros para mostrar."));
    }
}
