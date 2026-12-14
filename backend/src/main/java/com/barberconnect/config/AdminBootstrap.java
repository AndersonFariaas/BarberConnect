package com.barberconnect.config;

import com.barberconnect.model.Role;
import com.barberconnect.repository.UsuarioRepository;
import com.barberconnect.service.UsuarioService;
import com.barberconnect.validation.SenhaForte;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Cria o primeiro ADMIN a partir de ADMIN_EMAIL e ADMIN_PASSWORD quando ainda não existe nenhum
 * (RN05). A senha é tratada como provisória: o primeiro acesso exige a troca. Nada é registrado em log
 * além do fato de o administrador ter sido criado.
 */
@Component
public class AdminBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

    private final AdminProperties admin;
    private final UsuarioRepository usuarios;
    private final UsuarioService usuarioService;

    public AdminBootstrap(AdminProperties admin, UsuarioRepository usuarios, UsuarioService usuarioService) {
        this.admin = admin;
        this.usuarios = usuarios;
        this.usuarioService = usuarioService;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (usuarios.existsByRole(Role.ADMIN)) {
            return;
        }
        if (!admin.configurado()) {
            log.warn("Nenhum administrador cadastrado. Defina ADMIN_EMAIL e ADMIN_PASSWORD para criar o primeiro.");
            return;
        }
        if (!new SenhaForte.Validador().isValid(admin.senha(), null)) {
            throw new IllegalStateException("ADMIN_PASSWORD deve ter de 8 a 72 caracteres, com letras e números.");
        }
        usuarioService.criarConta("Administrador", admin.email(), null, admin.senha(), Role.ADMIN, true, null);
        log.info("Administrador inicial criado a partir de ADMIN_EMAIL (troca de senha exigida no primeiro acesso).");
    }
}
