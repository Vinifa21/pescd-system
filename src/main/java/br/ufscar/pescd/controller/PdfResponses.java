package br.ufscar.pescd.controller;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

/**
 * Monta a resposta HTTP padrão para exibir um PDF armazenado.
 * Antes, esta lógica estava duplicada em StudentOfferController e StudentOfferApiController.
 */
final class PdfResponses {

    private static final String DEFAULT_FILE_NAME = "arquivo.pdf";

    private PdfResponses() {
    }

    static ResponseEntity<byte[]> inline(String fileName, byte[] content) {
        String safeName = fileName != null ? fileName : DEFAULT_FILE_NAME;
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + safeName + "\"")
                .body(content);
    }
}
