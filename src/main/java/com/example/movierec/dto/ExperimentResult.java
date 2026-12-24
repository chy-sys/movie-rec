package com.example.movierec.dto;

public record ExperimentResult(
        String algorithm,
        String metric,
        int k,
        double trainRatio,
        int topN,
        double rmse,
        double mae,
        double precisionAtK,
        double recallAtK,
        double coverage,
        int testCount,
        int evalUserCount,
        long runtimeMs
) {
}
