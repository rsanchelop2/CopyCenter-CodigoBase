package es.mjsplayground.acda.jdbc.copycenter.app;

import es.mjsplayground.acda.jdbc.copycenter.config.Database;
import es.mjsplayground.acda.jdbc.copycenter.controller.CopyCenterController;
import es.mjsplayground.acda.jdbc.copycenter.model.service.CuentaService;
import es.mjsplayground.acda.jdbc.copycenter.model.service.ImpresionService;
import es.mjsplayground.acda.jdbc.copycenter.view.CopyCenterView;
import java.nio.file.Files;
import java.nio.file.Path;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.image.Image;
import javafx.stage.Screen;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Prepara el almacenamiento y conecta las capas antes de mostrar la ventana. */
public final class CopyCenterApp extends Application {
    private static final Logger log = LoggerFactory.getLogger(CopyCenterApp.class);

    @Override
    public void start(Stage ventana) {
        try {
            Path archivo = Path.of(System.getProperty("copycenter.db", "datos/copycenter.db")).toAbsolutePath();
            Files.createDirectories(archivo.getParent());
            Database database = new Database("jdbc:sqlite:" + archivo);
            database.preparar();
            CopyCenterView vista = new CopyCenterView();
            CuentaService cuentaService = new CuentaService(database);
            ImpresionService impresionService = new ImpresionService(database);
            new CopyCenterController(cuentaService, impresionService, vista);
            double ancho = Math.min(1080, Screen.getPrimary().getVisualBounds().getWidth() - 40);
            double alto = Math.min(800, Screen.getPrimary().getVisualBounds().getHeight() - 50);
            Scene escena = new Scene(vista, ancho, alto);
            escena.getStylesheets().add(getClass().getResource("/copycenter.css").toExternalForm());
            ventana.setScene(escena);
            ventana.setTitle("CopyCenter · MJS Playground");
            ventana.getIcons().add(new Image(getClass().getResourceAsStream("/branding/mjs-playground.png")));
            ventana.setMinWidth(700);
            ventana.setMinHeight(560);
            ventana.show();
            log.info("CopyCenter iniciado. Base de datos: {}", archivo);
        } catch (Exception fallo) {
            log.error("No se pudo iniciar CopyCenter", fallo);
            Alert alerta = new Alert(Alert.AlertType.ERROR);
            alerta.setTitle("CopyCenter");
            alerta.setHeaderText("No se pudo abrir la aplicación");
            alerta.setContentText("Comprueba la ruta de la base, los permisos y el registro técnico.");
            alerta.showAndWait();
            javafx.application.Platform.exit();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
