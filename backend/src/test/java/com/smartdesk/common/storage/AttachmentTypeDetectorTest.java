package com.smartdesk.common.storage;

import com.smartdesk.common.api.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.http.HttpStatus;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AttachmentTypeDetectorTest {

    private final AttachmentTypeDetector detector = new AttachmentTypeDetector();

    @Test
    void acceptsRealPngWithMatchingExtension() {
        byte[] png = new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1, 2};
        MockMultipartFile file = new MockMultipartFile("file", "imagem.png", "image/png", png);

        assertEquals("image/png", detector.validateAndNormalize(file));
    }

    @Test
    void rejectsHtmlDisguisedAsPng() {
        MockMultipartFile file = new MockMultipartFile("file", "pagina.png", "image/png",
                "<html><script>alert(1)</script></html>".getBytes(StandardCharsets.UTF_8));

        ApiException ex = assertThrows(ApiException.class, () -> detector.validateAndNormalize(file));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    @Test
    void rejectsPdfWithWrongExtension() {
        MockMultipartFile file = new MockMultipartFile("file", "documento.txt", "application/pdf",
                "%PDF-1.7\n%fake".getBytes(StandardCharsets.US_ASCII));

        ApiException ex = assertThrows(ApiException.class, () -> detector.validateAndNormalize(file));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    @Test
    void acceptsUtf8TextWithMatchingExtension() {
        MockMultipartFile file = new MockMultipartFile("file", "erro.txt", "text/plain",
                "Erro de conexão".getBytes(StandardCharsets.UTF_8));

        assertEquals("text/plain", detector.validateAndNormalize(file));
    }

    @Test
    void rejectsBinaryAsText() {
        MockMultipartFile file = new MockMultipartFile("file", "dados.txt", "text/plain",
                new byte[]{1, 0, 2, 3});

        ApiException ex = assertThrows(ApiException.class, () -> detector.validateAndNormalize(file));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    @Test
    void sanitizesFilenameAndLimitsLength() {
        String name = AttachmentTypeDetector.safeName("../../arquivo\r\nmalicioso.png");

        assertEquals("arquivomalicioso.png", name);
        assertEquals("arquivo", AttachmentTypeDetector.safeName("\r\n\u0000"));
    }
}
