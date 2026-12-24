package com.example.movierec.algorithm;

/**
 * 物品/用户相似度度量方式。
 */
public enum SimilarityMetric {
    COSINE,
    PEARSON,
    ADJUSTED_COSINE;

    public static SimilarityMetric from(String value) {
        if (value == null || value.isBlank()) {
            return COSINE;
        }
        try {
            return SimilarityMetric.valueOf(value.trim().toUpperCase().replace('-', '_'));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("不支持的相似度度量: " + value + "（可选 COSINE / PEARSON / ADJUSTED_COSINE）");
        }
    }
}
