package com.barberconnect.controller;

import java.net.URI;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/** Cabeçalho Location das respostas 201. */
final class Localizacao {

    private Localizacao() {
    }

    static URI de(Long id) {
        return ServletUriComponentsBuilder.fromCurrentRequestUri().path("/{id}").buildAndExpand(id).toUri();
    }
}
