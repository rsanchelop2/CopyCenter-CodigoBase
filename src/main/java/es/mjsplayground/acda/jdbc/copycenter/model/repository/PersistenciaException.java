package es.mjsplayground.acda.jdbc.copycenter.model.repository;

/** Conserva la causa técnica y ofrece un mensaje comprensible a la interfaz. */
public class PersistenciaException extends RuntimeException {
    public PersistenciaException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
