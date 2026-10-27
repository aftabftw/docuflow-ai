package docuflow.service;

import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;

public interface StorageService {

    String upload(String key, MultipartFile file) throws IOException;

    InputStream download(String key) throws IOException;

    void delete(String key);
}