package com.barberconnect.validation;

import java.util.Locale;

/** Normalizações aplicadas antes de gravar (o banco confere o formato final com CHECKs). */
public final class Normalizacao {

    private Normalizacao() {
    }

    /** RN01: trim + minúsculas. */
    public static String email(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }

    public static String digitos(String valor) {
        return valor == null ? null : valor.replaceAll("\\D", "");
    }

    /** Telefone opcional: só dígitos, ou nulo se vier em branco. */
    public static String telefone(String valor) {
        String digitos = digitos(valor);
        return digitos == null || digitos.isEmpty() ? null : digitos;
    }

    public static String uf(String valor) {
        return valor == null ? null : valor.trim().toUpperCase(Locale.ROOT);
    }

    /** Texto opcional: sem espaços nas pontas; vazio vira nulo. */
    public static String texto(String valor) {
        if (valor == null) {
            return null;
        }
        String limpo = valor.trim();
        return limpo.isEmpty() ? null : limpo;
    }
}
