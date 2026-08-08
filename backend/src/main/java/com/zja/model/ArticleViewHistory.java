package com.zja.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.sql.Timestamp;

/** A user's most recent visit to an article. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ArticleViewHistory {
    private Long id;
    @JsonIgnore
    private Long viewerId;
    private Long articleId;
    private String title;
    private Long knowledgeBaseId;
    private Timestamp viewTime;
}
