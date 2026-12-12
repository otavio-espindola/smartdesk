package com.smartdesk.common.storage;

import com.smartdesk.common.api.ApiException;
import com.smartdesk.config.AppProperties;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@Component
public class LocalStorageService implements StorageService {

    private final Path root;

    public LocalStorageService(AppProperties properties) {
        this.root = Paths.get(properties.getStorage().getPath()).toAbsolutePath().normalize();
        try {
            Files.createDirectories(root);
        } catch (IOException ex) {
            throw new IllegalStateException("Não foi possível criar o diretório de anexos: " + root, ex);
        }
    }

    @Override
    public String store(MultipartFile file) {
        String key = UUID.randomUUID().toString().replace("-", "");
        try {
            file.transferTo(root.resolve(key));
        } catch (IOException ex) {
            throw new ApiException(org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR, "Falha ao salvar o anexo");
        }
        return key;
    }

    @Override
    public byte[] load(String key) {
        if (key == null || key.isBlank() || key.contains("/") || key.contains("\\")
                || key.contains(".")) {
            throw ApiException.notFound("Anexo não encontrado");
        }
        Path path = root.resolve(key).normalize();
        if (!path.startsWith(root)) {
            throw ApiException.notFound("Anexo não encontrado");
        }
        try {
            return Files.readAllBytes(path);
        } catch (IOException ex) {
            throw ApiException.notFound("Anexo não encontrado");
        }
    }
}
