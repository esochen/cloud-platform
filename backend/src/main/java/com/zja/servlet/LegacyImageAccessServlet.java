package com.zja.servlet;

import com.zja.util.UploadStorageUtil;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Iterator;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Controlled compatibility endpoint for legacy Markdown URLs under /upload/images/.
 * Existing PNG/JPEG files are copied into the configured persistent upload directory on first access.
 */
@WebServlet("/upload/images/*")
public class LegacyImageAccessServlet extends HttpServlet {
    private static final Pattern SAFE_FILE_NAME = Pattern.compile(
            "^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.(?:png|jpe?g)$",
            Pattern.CASE_INSENSITIVE);

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String fileName = getSafeFileName(req.getPathInfo());
        if (fileName == null) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        Path persistentDirectory;
        try {
            persistentDirectory = UploadStorageUtil.getUploadDirectory();
        } catch (IOException | RuntimeException e) {
            resp.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            return;
        }

        Path imagePath = resolveRegularFile(persistentDirectory, fileName);
        if (imagePath == null) {
            Path legacyPath = resolveLegacyWebappFile(req, fileName);
            if (legacyPath == null) {
                resp.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }

            String legacyContentType = detectImageContentType(legacyPath);
            if (legacyContentType == null) {
                resp.sendError(HttpServletResponse.SC_UNSUPPORTED_MEDIA_TYPE);
                return;
            }

            imagePath = migrateToPersistentStorage(legacyPath, persistentDirectory, fileName);
        }

        String contentType = detectImageContentType(imagePath);
        if (contentType == null) {
            resp.sendError(HttpServletResponse.SC_UNSUPPORTED_MEDIA_TYPE);
            return;
        }

        resp.setContentType(contentType);
        resp.setHeader("X-Content-Type-Options", "nosniff");
        resp.setHeader("Content-Disposition", "inline; filename=\"" + fileName + "\"");
        resp.setContentLengthLong(Files.size(imagePath));
        Files.copy(imagePath, resp.getOutputStream());
    }

    private String getSafeFileName(String pathInfo) {
        if (pathInfo == null || pathInfo.length() < 2 || pathInfo.indexOf('/', 1) >= 0) {
            return null;
        }
        String fileName = pathInfo.substring(1);
        return SAFE_FILE_NAME.matcher(fileName).matches() ? fileName : null;
    }

    private Path resolveRegularFile(Path directory, String fileName) {
        Path candidate = directory.resolve(fileName).normalize();
        if (!candidate.getParent().equals(directory)
                || !Files.isRegularFile(candidate, LinkOption.NOFOLLOW_LINKS)) {
            return null;
        }
        return candidate;
    }

    private Path resolveLegacyWebappFile(HttpServletRequest req, String fileName) {
        String legacyDirectoryValue = req.getServletContext().getRealPath("/upload/images");
        if (legacyDirectoryValue == null) {
            return null;
        }

        Path legacyDirectory = Path.of(legacyDirectoryValue).toAbsolutePath().normalize();
        return resolveRegularFile(legacyDirectory, fileName);
    }

    private Path migrateToPersistentStorage(Path source, Path persistentDirectory, String fileName)
            throws IOException {
        Path target = persistentDirectory.resolve(fileName).normalize();
        if (!target.getParent().equals(persistentDirectory)) {
            throw new IOException("Invalid persistent image path");
        }

        Path temporaryFile = Files.createTempFile(persistentDirectory, ".legacy-image-", ".tmp");
        try {
            Files.copy(source, temporaryFile, StandardCopyOption.REPLACE_EXISTING);
            try {
                return Files.move(temporaryFile, target, StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException e) {
                return Files.move(temporaryFile, target, StandardCopyOption.REPLACE_EXISTING);
            } catch (java.nio.file.FileAlreadyExistsException e) {
                return target;
            }
        } finally {
            Files.deleteIfExists(temporaryFile);
        }
    }

    private String detectImageContentType(Path imagePath) throws IOException {
        try (ImageInputStream input = ImageIO.createImageInputStream(imagePath.toFile())) {
            if (input == null) {
                return null;
            }
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                return null;
            }

            ImageReader reader = readers.next();
            try {
                String format = reader.getFormatName().toLowerCase(Locale.ROOT);
                if (!"png".equals(format) && !"jpeg".equals(format) && !"jpg".equals(format)) {
                    return null;
                }
                reader.setInput(input, true, true);
                BufferedImage image = reader.read(0);
                if (image == null) {
                    return null;
                }
                return "png".equals(format) ? "image/png" : "image/jpeg";
            } finally {
                reader.dispose();
            }
        }
    }
}
