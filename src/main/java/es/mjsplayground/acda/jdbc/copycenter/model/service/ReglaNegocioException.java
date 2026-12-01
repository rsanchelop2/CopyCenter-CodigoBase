package es.mjsplayground.acda.jdbc.copycenter.model.service;

/** Comunica una entrada o una operación contraria a las reglas del negocio. */
public class ReglaNegocioException extends RuntimeException {
    public ReglaNegocioException(String mensaje) {
        super(mensaje);
    }
}
