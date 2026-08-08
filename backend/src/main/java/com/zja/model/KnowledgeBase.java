package com.zja.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.sql.Timestamp;

/**
 * @author JA
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class KnowledgeBase {

    private Long id;
    private String name;
    private String description;
    private Long creatorId;
    private String accessLevel;
    // 'private', 'public'
    private Timestamp createdAt;
    private Timestamp updatedAt;

}
