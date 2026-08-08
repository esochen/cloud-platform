package com.zja.util;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class UploadReferenceUtilTest {
    private static final String FILE_NAME = "123e4567-e89b-12d3-a456-426614174000.png";

    @Test
    public void contextBoundAvatarUrlBecomesStorageKey() {
        assertEquals(
                "upload://" + FILE_NAME,
                UploadReferenceUtil.normalizeImageReference(
                        "/backend_war/api/upload/image/" + FILE_NAME));
    }

    @Test
    public void markdownUploadUrlBecomesStorageKey() {
        assertEquals(
                "![图片](upload://" + FILE_NAME + ")",
                UploadReferenceUtil.normalizeMarkdownImageReferences(
                        "![图片](/backend_war/api/upload/image/" + FILE_NAME + ")"));
    }

    @Test
    public void ordinaryHttpsImageRemainsUnchanged() {
        String markdown = "![图片](https://images.example.com/photo.png)";
        assertEquals(markdown, UploadReferenceUtil.normalizeMarkdownImageReferences(markdown));
        assertEquals(
                "https://images.example.com/avatar.png",
                UploadReferenceUtil.normalizeImageReference(
                        "https://images.example.com/avatar.png"));
    }
}
