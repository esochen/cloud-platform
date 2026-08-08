package com.zja.servlet;

import com.zja.util.UploadStorageUtil;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.regex.Pattern;

/** Public, path-safe access to previously validated uploaded images. */
@WebServlet("/api/upload/image/*")
public class ImageAccessServlet extends HttpServlet {
    private static final Pattern SAFE_FILE_NAME = Pattern.compile(
            "^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.(?:png|jpg)$");

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String pathInfo = req.getPathInfo();
        if (pathInfo == null || pathInfo.length() < 2 || pathInfo.indexOf('/', 1) >= 0) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        String fileName = pathInfo.substring(1);
        if (!SAFE_FILE_NAME.matcher(fileName).matches()) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        Path uploadDirectory;
        try {
            uploadDirectory = UploadStorageUtil.getUploadDirectory();
        } catch (IOException | RuntimeException e) {
            resp.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            return;
        }

        Path imagePath = uploadDirectory.resolve(fileName).normalize();
        if (!imagePath.getParent().equals(uploadDirectory)) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        if (!Files.isRegularFile(imagePath, LinkOption.NOFOLLOW_LINKS)) {
            imagePath = migrateFromPreviousCatalinaStorage(fileName, uploadDirectory, imagePath);
            if (imagePath == null) {
                resp.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
        }

        resp.setContentType(fileName.endsWith(".png") ? "image/png" : "image/jpeg");
        resp.setHeader("X-Content-Type-Options", "nosniff");
        resp.setHeader("Content-Disposition", "inline; filename=\"" + fileName + "\"");
        resp.setContentLengthLong(Files.size(imagePath));
        Files.copy(imagePath, resp.getOutputStream());
    }

    /** Read-only compatibility migration; new uploads never write to catalina.base. */
    private Path migrateFromPreviousCatalinaStorage(
            String fileName, Path uploadDirectory, Path target) throws IOException {
        String catalinaBase = System.getProperty("catalina.base");
        if (catalinaBase == null || catalinaBase.isBlank()) {
            return null;
        }

        Path previousDirectory = Path.of(catalinaBase, "uploads").toAbsolutePath().normalize();
        if (previousDirectory.equals(uploadDirectory)) {
            return null;
        }
        Path source = previousDirectory.resolve(fileName).normalize();
        if (!source.getParent().equals(previousDirectory)
                || !Files.isRegularFile(source, LinkOption.NOFOLLOW_LINKS)) {
            return null;
        }

        Path temporaryFile = Files.createTempFile(uploadDirectory, ".migrated-image-", ".tmp");
        try {
            Files.copy(source, temporaryFile, StandardCopyOption.REPLACE_EXISTING);
            try {
                Files.move(temporaryFile, target, StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException e) {
                Files.move(temporaryFile, target, StandardCopyOption.REPLACE_EXISTING);
            } catch (java.nio.file.FileAlreadyExistsException e) {
                // Another request completed the same migration first.
            }
            return Files.isRegularFile(target, LinkOption.NOFOLLOW_LINKS) ? target : null;
        } finally {
            Files.deleteIfExists(temporaryFile);
        }
    }
}
