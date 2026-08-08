package com.zja.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.sql.Timestamp;

/** Safe article summary returned by the current user's favorites list. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ArticleFavorite {
    private Long id;
    private Long articleId;
    private String title;
    private Long knowledgeBaseId;
    private String knowledgeBaseName;
    private Timestamp createdAt;
}
