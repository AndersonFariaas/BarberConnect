package com.barberconnect.service;

import com.barberconnect.exception.RequisicaoInvalidaException;
import java.util.Set;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/** Ordenação limitada a uma lista permitida por recurso (proteção e previsibilidade — §7.4). */
public final class Paginacao {

    public static final int TAMANHO_MAXIMO = 50;

    private Paginacao() {
    }

    public static Pageable validar(Pageable pageable, Set<String> permitidos, Sort padrao) {
        for (Sort.Order ordem : pageable.getSort()) {
            if (!permitidos.contains(ordem.getProperty())) {
                throw RequisicaoInvalidaException.campo("sort",
                        "ordenação não permitida; use um destes campos: " + String.join(", ", permitidos));
            }
        }
        Sort ordenacao = pageable.getSort().isSorted() ? pageable.getSort() : padrao;
        int tamanho = Math.min(pageable.getPageSize(), TAMANHO_MAXIMO);
        return PageRequest.of(pageable.getPageNumber(), tamanho, ordenacao);
    }
}
