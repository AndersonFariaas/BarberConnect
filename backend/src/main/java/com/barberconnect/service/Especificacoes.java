package com.barberconnect.service;

/** Utilitários das consultas dinâmicas (Criteria API). */
final class Especificacoes {

    private Especificacoes() {
    }

    /** Escapa os curingas do LIKE para que a busca trate % e _ como texto (escape = '\'). */
    static String escaparLike(String termo) {
        return termo.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
