package es.mjsplayground.acda.jdbc.copycenter.model.entity;

/** Datos de una cuenta prepago. Todos los importes son céntimos enteros. */
public record Cuenta(long id, String titular, long saldoCentimos) {
}
