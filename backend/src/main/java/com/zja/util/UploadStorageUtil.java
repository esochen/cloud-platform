package com.zja.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Resolves persistent upload storage outside the deployed WAR directory. */
public final class UploadStorageUtil {
    private static final String UPLOAD_DIRECTORY_ENV = "APP_UPLOAD_DIR";

    private UploadStorageUtil() {
    }

    public static Path getUploadDirectory() throws IOException {
        String configuredDirectory = System.getenv(UPLOAD_DIRECTORY_ENV);
        Path uploadDirectory;
        if (configuredDirectory != null && !configuredDirectory.isBlank()) {
            uploadDirectory = Path.of(configuredDirectory.trim());
        } else {
            String userHome = System.getProperty("user.home");
            if (userHome == null || userHome.isBlank()) {
                throw new IOException("User home directory is unavailable");
            }
            uploadDirectory = Path.of(userHome, "CloudPlatform", "uploads");
        }

        uploadDirectory = uploadDirectory.toAbsolutePath().normalize();
        Files.createDirectories(uploadDirectory);
        return uploadDirectory;
    }
}
