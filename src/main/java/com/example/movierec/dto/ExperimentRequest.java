package com.example.movierec.dto;

import lombok.Data;

@Data
public class ExperimentRequest {
    /** ITEM_CF / USER_CF / BASELINE */
    private String algorithm = "ITEM_CF";
    /** COSINE / PEARSON / ADJUSTED_COSINE，仅 ITEM_CF 生效 */
    private String metric = "COSINE";
    /** 邻居数 K */
    private int k = 20;
    /** 训练集比例，默认 0.8 */
    private double trainRatio = 0.8;
    /** Top-N 推荐条数 */
    private int topN = 10;
    /** 数据划分随机种子，保证实验可复现 */
    private int seed = 42;
    /** 测试集中评分达到该阈值视为「用户喜欢」，用于 Precision/Recall */
    private double relevantThreshold = 4.0;
}
