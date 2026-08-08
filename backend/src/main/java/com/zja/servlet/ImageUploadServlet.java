package com.zja.servlet;

import com.zja.model.JsonResponse;
import com.zja.model.User;
import com.zja.util.AuthUtil;
import com.zja.util.ServletUtil;
import com.zja.util.UploadStorageUtil;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import javax.servlet.ServletException;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.Part;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** Authenticated PNG/JPEG upload endpoint. */
@WebServlet("/api/upload/image")
@MultipartConfig(
        fileSizeThreshold = 0,
        maxFileSize = ImageUploadServlet.MAX_FILE_SIZE,
        maxRequestSize = ImageUploadServlet.MAX_REQUEST_SIZE
)
public class ImageUploadServlet extends HttpServlet {
    static final long MAX_FILE_SIZE = 5L * 1024L * 1024L;
    static final long MAX_REQUEST_SIZE = 6L * 1024L * 1024L;

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User currentUser = AuthUtil.requireLogin(req, resp);
        if (currentUser == null) {
            return;
        }

        if (req.getContentLengthLong() > MAX_REQUEST_SIZE) {
            writeError(resp, HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE, "上传文件过大");
            return;
        }

        Part filePart;
        try {
            filePart = req.getPart("image");
            if (filePart == null) {
                filePart = req.getPart("file");
            }
        } catch (IllegalStateException e) {
            writeError(resp, HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE, "上传文件过大");
            return;
        } catch (ServletException e) {
            int status = isSizeLimitException(e)
                    ? HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE
                    : HttpServletResponse.SC_BAD_REQUEST;
            writeError(resp, status, status == HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE
                    ? "上传文件过大" : "上传请求格式错误");
            return;
        }

        if (filePart == null || filePart.getSize() == 0) {
            writeError(resp, HttpServletResponse.SC_BAD_REQUEST, "未上传图片");
            return;
        }
        if (filePart.getSize() > MAX_FILE_SIZE) {
            writeError(resp, HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE, "上传文件过大");
            return;
        }

        ValidatedImage validatedImage;
        try {
            validatedImage = readAndValidateImage(filePart);
        } catch (IOException | RuntimeException e) {
            writeError(resp, HttpServletResponse.SC_UNSUPPORTED_MEDIA_TYPE, "仅支持PNG或JPEG图片");
            return;
        }
        if (validatedImage == null) {
            writeError(resp, HttpServletResponse.SC_UNSUPPORTED_MEDIA_TYPE, "仅支持PNG或JPEG图片");
            return;
        }

        try {
            Path uploadDirectory = UploadStorageUtil.getUploadDirectory();
            String storedFileName = UUID.randomUUID() + "." + validatedImage.extension();
            Path target = uploadDirectory.resolve(storedFileName);
            writeValidatedImage(validatedImage, uploadDirectory, target);

            String storageKey = "upload://" + storedFileName;
            String imageUrl = req.getContextPath() + "/api/upload/image/" + storedFileName;
            Map<String, String> data = new LinkedHashMap<>();
            data.put("storageKey", storageKey);
            data.put("url", imageUrl);
            ServletUtil.writeJsonResponse(resp, JsonResponse.success("上传成功", data));
        } catch (IOException | RuntimeException e) {
            writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "图片保存失败");
        }
    }

    private ValidatedImage readAndValidateImage(Part filePart) throws IOException {
        try (InputStream input = filePart.getInputStream();
             ImageInputStream imageInput = ImageIO.createImageInputStream(input)) {
            if (imageInput == null) {
                return null;
            }

            Iterator<ImageReader> readers = ImageIO.getImageReaders(imageInput);
            if (!readers.hasNext()) {
                return null;
            }

            ImageReader reader = readers.next();
            try {
                String format = reader.getFormatName().toLowerCase(Locale.ROOT);
                String extension;
                if ("png".equals(format)) {
                    extension = "png";
                } else if ("jpeg".equals(format) || "jpg".equals(format)) {
                    extension = "jpg";
                } else {
                    return null;
                }

                reader.setInput(imageInput, true, true);
                BufferedImage image = reader.read(0);
                return image == null ? null : new ValidatedImage(image, extension);
            } finally {
                reader.dispose();
            }
        }
    }

    private void writeValidatedImage(ValidatedImage image, Path uploadDirectory, Path target)
            throws IOException {
        Path temporaryFile = Files.createTempFile(uploadDirectory, ".image-", ".tmp");
        try {
            try (OutputStream output = Files.newOutputStream(temporaryFile)) {
                if (!ImageIO.write(image.image(), image.extension(), output)) {
                    throw new IOException("No image encoder available");
                }
            }
            try {
                Files.move(temporaryFile, target, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporaryFile, target);
            }
        } finally {
            Files.deleteIfExists(temporaryFile);
        }
    }

    private boolean isSizeLimitException(Throwable throwable) {
        Throwable current = throwable;
        while (current != null) {
            String className = current.getClass().getSimpleName();
            if (className.contains("SizeLimitExceeded") || className.contains("FileSizeLimitExceeded")) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    private void writeError(HttpServletResponse resp, int status, String message) throws IOException {
        resp.setStatus(status);
        ServletUtil.writeJsonResponse(resp, JsonResponse.error(message));
    }

    private record ValidatedImage(BufferedImage image, String extension) {
    }
}
