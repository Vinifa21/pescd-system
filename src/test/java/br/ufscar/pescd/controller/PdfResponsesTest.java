package br.ufscar.pescd.controller;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class PdfResponsesTest {

    @Test
    void inline1_comNomeDeArquivo() {
        byte[] conteudo = {1, 2, 3};

        ResponseEntity<byte[]> resposta = PdfResponses.inline("plano.pdf", conteudo);

        assertEquals(200, resposta.getStatusCode().value());
        assertEquals(MediaType.APPLICATION_PDF, resposta.getHeaders().getContentType());
        assertEquals("inline; filename=\"plano.pdf\"",
                resposta.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION));
        assertArrayEquals(conteudo, resposta.getBody());
    }

    @Test
    void inline2_semNomeUsaNomePadrao() {
        ResponseEntity<byte[]> resposta = PdfResponses.inline(null, new byte[]{1});

        assertEquals("inline; filename=\"arquivo.pdf\"",
                resposta.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION));
    }
}
