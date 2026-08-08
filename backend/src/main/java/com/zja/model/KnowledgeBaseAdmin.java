package com.zja.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author JA
 * @date: 2025/5/4
 * description:
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class KnowledgeBaseAdmin {
    private Long id;
    private Long knowledgeBaseId;
    //知识库id
    private Long userId;
}
