package es.mjsplayground.acda.jdbc.copycenter.model.dto;

/** Contrato de presentación del historial, independiente de su persistencia. */
public record ImpresionResumen(long id, long cuentaId, int paginas, long totalCentimos) {
}
