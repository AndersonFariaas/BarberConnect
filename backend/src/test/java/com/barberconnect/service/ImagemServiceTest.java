package com.barberconnect.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.barberconnect.config.UploadProperties;
import com.barberconnect.exception.RequisicaoInvalidaException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

/** Upload seguro: tipo conferido pelos bytes, nome gerado e remoção restrita ao diretório. */
class ImagemServiceTest {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0};
    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0};
    private static final byte[] WEBP = {'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P'};

    @TempDir
    Path temporario;

    private ImagemService servico(long maximo) {
        return new ImagemService(new UploadProperties(temporario.toString(), maximo));
    }

    @Test
    void detectaJpegPngEWebpPelosBytes() {
        assertThat(ImagemService.detectarTipo(JPEG)).contains("jpg");
        assertThat(ImagemService.detectarTipo(PNG)).contains("png");
        assertThat(ImagemService.detectarTipo(WEBP)).contains("webp");
        assertThat(ImagemService.detectarTipo("<svg xmlns=\"x\"/>".getBytes(StandardCharsets.UTF_8))).isEmpty();
        assertThat(ImagemService.detectarTipo(new byte[0])).isEmpty();
    }

    @Test
    void salvaComNomeGeradoIgnorandoONomeEnviado() throws Exception {
        ImagemService imagens = servico(1024);

        String url = imagens.salvar(new MockMultipartFile("arquivo", "../../segredo.png", "image/png", PNG));

        assertThat(url).startsWith("/uploads/barbearias/").endsWith(".png").doesNotContain("segredo");
        Path gravado = imagens.diretorio().resolve(url.substring("/uploads/barbearias/".length()));
        assertThat(Files.readAllBytes(gravado)).isEqualTo(PNG);

        imagens.remover(url);
        assertThat(gravado).doesNotExist();
    }

    @Test
    void recusaVazioGrandeEFormatoNaoSuportado() {
        ImagemService imagens = servico(8);

        assertThatThrownBy(() -> imagens.salvar(null)).isInstanceOf(RequisicaoInvalidaException.class);
        assertThatThrownBy(() -> imagens.salvar(new MockMultipartFile("arquivo", new byte[0])))
                .isInstanceOf(RequisicaoInvalidaException.class);
        assertThatThrownBy(() -> imagens.salvar(new MockMultipartFile("arquivo", PNG)))
                .isInstanceOf(RequisicaoInvalidaException.class).hasMessageContaining("inválidos");
        assertThatThrownBy(() -> servico(1024).salvar(new MockMultipartFile("arquivo", "x.png", "image/png",
                "<svg/>".getBytes(StandardCharsets.UTF_8)))).isInstanceOf(RequisicaoInvalidaException.class);
    }

    @Test
    void remocaoIgnoraUrlsExternasETentativasDeSairDoDiretorio() throws Exception {
        ImagemService imagens = servico(1024);
        Path fora = Files.writeString(temporario.resolve("fora.txt"), "não apagar");

        imagens.remover(null);
        imagens.remover("https://exemplo.test/imagem.png");
        imagens.remover("/uploads/barbearias/../fora.txt");

        assertThat(fora).exists();
    }
}
