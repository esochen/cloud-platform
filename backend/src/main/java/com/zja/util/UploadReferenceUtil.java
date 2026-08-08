package com.zja.util;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Converts legacy context-bound upload URLs into stable upload:// storage keys. */
public final class UploadReferenceUtil {
    private static final String UUID_IMAGE_FILE =
            "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.(?:png|jpg)";
    private static final Pattern STORAGE_KEY = Pattern.compile(
            "^upload://(" + UUID_IMAGE_FILE + ")$", Pattern.CASE_INSENSITIVE);
    private static final Pattern LEGACY_RELATIVE_URL = Pattern.compile(
            "^/(?:[^/\\s]+/)?(?:api/upload/image|upload/images)/(" + UUID_IMAGE_FILE + ")$",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern MARKDOWN_IMAGE_URL = Pattern.compile(
            "(!\\[[^]]*]\\()\\s*(/(?:[^/\\s)]+/)?(?:api/upload/image|upload/images)/("
                    + UUID_IMAGE_FILE + "))\\s*(\\))",
            Pattern.CASE_INSENSITIVE);

    private UploadReferenceUtil() {
    }

    public static String normalizeImageReference(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        Matcher storageKeyMatcher = STORAGE_KEY.matcher(trimmed);
        if (storageKeyMatcher.matches()) {
            return "upload://" + storageKeyMatcher.group(1).toLowerCase();
        }
        Matcher legacyUrlMatcher = LEGACY_RELATIVE_URL.matcher(trimmed);
        if (legacyUrlMatcher.matches()) {
            return "upload://" + legacyUrlMatcher.group(1).toLowerCase();
        }
        return trimmed;
    }

    public static String normalizeMarkdownImageReferences(String markdown) {
        if (markdown == null || markdown.isEmpty()) {
            return markdown;
        }

        Matcher matcher = MARKDOWN_IMAGE_URL.matcher(markdown);
        StringBuffer normalized = new StringBuffer();
        while (matcher.find()) {
            String replacement = matcher.group(1)
                    + "upload://" + matcher.group(3).toLowerCase()
                    + matcher.group(4);
            matcher.appendReplacement(normalized, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(normalized);
        return normalized.toString();
    }
}
