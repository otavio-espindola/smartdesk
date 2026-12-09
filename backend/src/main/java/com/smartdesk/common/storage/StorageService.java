package com.smartdesk.common.storage;

import org.springframework.web.multipart.MultipartFile;

public interface StorageService {

    String store(MultipartFile file);

    byte[] load(String key);
}
