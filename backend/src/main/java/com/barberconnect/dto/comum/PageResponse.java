package com.barberconnect.dto.comum;

import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Page;

/** Página no formato da API (arquitetura.md §5). */
public record PageResponse<T>(List<T> conteudo, int pagina, int tamanho, long totalElementos, int totalPaginas) {

    public static <E, T> PageResponse<T> de(Page<E> pagina, Function<E, T> conversor) {
        return new PageResponse<>(pagina.getContent().stream().map(conversor).toList(),
                pagina.getNumber(), pagina.getSize(), pagina.getTotalElements(), pagina.getTotalPages());
    }

    public static <T> PageResponse<T> de(Page<?> pagina, List<T> conteudo) {
        return new PageResponse<>(conteudo, pagina.getNumber(), pagina.getSize(),
                pagina.getTotalElements(), pagina.getTotalPages());
    }
}
