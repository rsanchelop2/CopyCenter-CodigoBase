package es.mjsplayground.acda.jdbc.copycenter.model.service;

/** Comunica que la operación solicitada todavía debe implementarse. */
public class FuncionalidadPendienteException extends RuntimeException {
    public FuncionalidadPendienteException(String mensaje) {
        super(mensaje);
    }
}
