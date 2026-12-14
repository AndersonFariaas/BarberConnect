package com.barberconnect.service;

import com.barberconnect.config.UploadProperties;
import com.barberconnect.exception.RequisicaoInvalidaException;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * Imagens das barbearias. O tipo é conferido pelos bytes iniciais (JPEG, PNG ou WebP; SVG recusado),
 * o nome é gerado (UUID) e o arquivo fica fora do código-fonte (arquitetura.md §7.4).
 */
@Service
public class ImagemService {

    public static final String PREFIXO_URL = "/uploads/barbearias/";
    private static final Logger log = LoggerFactory.getLogger(ImagemService.class);

    private final Path diretorio;
    private final long tamanhoMaximo;

    public ImagemService(UploadProperties propriedades) {
        this.diretorio = Path.of(propriedades.diretorio()).toAbsolutePath().normalize().resolve("barbearias");
        this.tamanhoMaximo = propriedades.tamanhoMaximoBytes();
    }

    public Path diretorio() {
        return diretorio;
    }

    /** Grava a imagem e devolve a URL pública relativa (/uploads/barbearias/&lt;uuid&gt;.&lt;ext&gt;). */
    public String salvar(MultipartFile arquivo) {
        if (arquivo == null || arquivo.isEmpty()) {
            throw RequisicaoInvalidaException.campo("arquivo", "envie uma imagem");
        }
        if (arquivo.getSize() > tamanhoMaximo) {
            throw RequisicaoInvalidaException.campo("arquivo", "a imagem deve ter no máximo 2 MB");
        }
        try {
            byte[] inicio;
            try (InputStream entrada = arquivo.getInputStream()) {
                inicio = entrada.readNBytes(12);
            }
            String extensao = detectarTipo(inicio).orElseThrow(() ->
                    RequisicaoInvalidaException.campo("arquivo", "formato não suportado; envie JPEG, PNG ou WebP"));
            Files.createDirectories(diretorio);
            String nome = UUID.randomUUID() + "." + extensao;
            try (InputStream entrada = arquivo.getInputStream()) {
                Files.copy(entrada, diretorio.resolve(nome), StandardCopyOption.REPLACE_EXISTING);
            }
            return PREFIXO_URL + nome;
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao gravar a imagem", e);
        }
    }

    /** Remove uma imagem gerada pelo sistema (ignora URLs que não sejam do diretório de uploads). */
    public void remover(String url) {
        if (url == null || !url.startsWith(PREFIXO_URL)) {
            return;
        }
        Path arquivo = diretorio.resolve(url.substring(PREFIXO_URL.length())).normalize();
        if (!arquivo.startsWith(diretorio)) {
            return;
        }
        try {
            Files.deleteIfExists(arquivo);
        } catch (IOException e) {
            log.warn("Não foi possível remover a imagem antiga {}", arquivo.getFileName());
        }
    }

    /** Assinaturas: JPEG FF D8 FF · PNG 89 50 4E 47 0D 0A 1A 0A · WebP "RIFF" .... "WEBP". */
    static Optional<String> detectarTipo(byte[] b) {
        if (b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
            return Optional.of("jpg");
        }
        byte[] png = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};
        if (b.length >= 8 && Arrays.equals(Arrays.copyOf(b, 8), png)) {
            return Optional.of("png");
        }
        if (b.length >= 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') {
            return Optional.of("webp");
        }
        return Optional.empty();
    }
}
