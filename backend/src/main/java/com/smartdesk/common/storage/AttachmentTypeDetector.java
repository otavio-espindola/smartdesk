package com.smartdesk.common.storage;

import com.smartdesk.common.api.ApiException;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;

@Component
public class AttachmentTypeDetector {

    private static final Set<String> ALLOWED_TYPES = Set.of(
            "application/pdf", "image/png", "image/jpeg", "image/gif", "image/webp",
            "text/plain", "text/csv", "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "application/vnd.ms-excel",
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            "application/zip"
    );

    public String validateAndNormalize(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("Envie um arquivo");
        }

        String declared = normalizeDeclaredType(file.getContentType());
        if (!ALLOWED_TYPES.contains(declared)) {
            throw ApiException.badRequest("Tipo de arquivo não permitido: "
                    + (declared.isBlank() ? "desconhecido" : declared));
        }

        String name = safeName(file.getOriginalFilename()).toLowerCase(Locale.ROOT);
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw ApiException.badRequest("Não foi possível ler o arquivo");
        }

        String detected = detect(bytes);
        if (looksLikeHtml(bytes) && !declared.equals("text/html")
                && !declared.equals("text/plain") && !declared.equals("text/csv")) {
            throw ApiException.badRequest("A assinatura do arquivo não corresponde ao tipo declarado");
        }
        if (detected != null && !detected.equals(declared)
                && !isOfficeContainerMatch(detected, declared)) {
            throw ApiException.badRequest("A assinatura do arquivo não corresponde ao tipo declarado");
        }

        if (declared.startsWith("text/") && !looksLikeText(bytes)) {
            throw ApiException.badRequest("Arquivo textual inválido ou não codificado em UTF-8");
        }

        if (!matchesExtension(name, declared)) {
            throw ApiException.badRequest("Extensão do arquivo não corresponde ao tipo declarado");
        }
        return declared;
    }

    public static String safeName(String originalName) {
        if (originalName == null || originalName.isBlank()) {
            return "arquivo";
        }
        String sanitized = originalName.replace("\\", "/")
                .replace("\r", "")
                .replace("\n", "")
                .replace("\u0000", "")
                .replaceAll("[\\x00-\\x1F\\x7F]", "");
        String name = java.nio.file.Paths.get(sanitized).getFileName().toString()
                .replaceAll("[\\x00-\\x1F\\x7F]", "")
                .trim();
        if (name.isBlank()) {
            return "arquivo";
        }
        if (name.length() > 120) {
            int dot = name.lastIndexOf('.');
            String extension = dot >= 0 ? name.substring(dot) : "";
            if (extension.length() > 12) {
                extension = "";
            }
            name = name.substring(0, Math.max(1, 120 - extension.length())) + extension;
        }
        return name;
    }

    private static String normalizeDeclaredType(String declared) {
        if (declared == null) {
            return "";
        }
        String value = declared.toLowerCase(Locale.ROOT).trim();
        int semicolon = value.indexOf(';');
        return semicolon >= 0 ? value.substring(0, semicolon).trim() : value;
    }

    private static boolean looksLikeText(byte[] bytes) {
        if (bytes.length == 0) {
            return false;
        }
        try {
            new String(bytes, StandardCharsets.UTF_8).getBytes(StandardCharsets.UTF_8);
            for (byte value : bytes) {
                if (value == 0) {
                    return false;
                }
            }
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private static boolean looksLikeHtml(byte[] bytes) {
        String prefix = new String(bytes, 0, Math.min(bytes.length, 1024), StandardCharsets.UTF_8)
                .toLowerCase(Locale.ROOT);
        return prefix.contains("<html") || prefix.contains("<!doctype html")
                || prefix.contains("<script") || prefix.contains("<body");
    }

    private static String detect(byte[] bytes) {
        if (starts(bytes, "%PDF-".getBytes(StandardCharsets.US_ASCII))) return "application/pdf";
        if (starts(bytes, new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A})) return "image/png";
        if (starts(bytes, new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF})) return "image/jpeg";
        if (starts(bytes, "GIF87a".getBytes(StandardCharsets.US_ASCII))
                || starts(bytes, "GIF89a".getBytes(StandardCharsets.US_ASCII))) return "image/gif";
        if (starts(bytes, "RIFF".getBytes(StandardCharsets.US_ASCII))
                && bytes.length >= 12
                && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P') return "image/webp";
        if (starts(bytes, "PK".getBytes(StandardCharsets.US_ASCII))) return "application/zip";
        if (starts(bytes, new byte[]{(byte) 0xD0, (byte) 0xCF, 0x11, (byte) 0xE0,
                (byte) 0xA1, (byte) 0xB1, 0x1A, (byte) 0xE1})) return "application/vnd.ms-office";
        return null;
    }

    private static boolean isOfficeContainerMatch(String detected, String declared) {
        return "application/vnd.ms-office".equals(detected)
                && (declared.equals("application/msword")
                || declared.equals("application/vnd.ms-excel")
                || declared.equals("application/vnd.ms-office"));
    }

    private static boolean matchesExtension(String name, String declared) {
        if (declared.equals("application/pdf")) return name.endsWith(".pdf");
        if (declared.equals("image/png")) return name.endsWith(".png");
        if (declared.equals("image/jpeg")) return name.endsWith(".jpg") || name.endsWith(".jpeg");
        if (declared.equals("image/gif")) return name.endsWith(".gif");
        if (declared.equals("image/webp")) return name.endsWith(".webp");
        if (declared.equals("text/plain")) return name.endsWith(".txt") || name.endsWith(".log");
        if (declared.equals("text/csv")) return name.endsWith(".csv");
        if (declared.equals("application/msword")) return name.endsWith(".doc");
        if (declared.equals("application/vnd.openxmlformats-officedocument.wordprocessingml.document")) return name.endsWith(".docx");
        if (declared.equals("application/vnd.ms-excel")) return name.endsWith(".xls");
        if (declared.equals("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")) return name.endsWith(".xlsx");
        if (declared.equals("application/zip")) return name.endsWith(".zip");
        return false;
    }

    private static boolean starts(byte[] bytes, byte[] prefix) {
        if (bytes.length < prefix.length) {
            return false;
        }
        for (int i = 0; i < prefix.length; i++) {
            if (bytes[i] != prefix[i]) {
                return false;
            }
        }
        return true;
    }
}
