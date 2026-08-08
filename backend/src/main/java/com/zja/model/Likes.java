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
public class Likes {
    private Long id;
    private Long userId;
    private Long articleId;
    private Timestamp createdAt;
}
