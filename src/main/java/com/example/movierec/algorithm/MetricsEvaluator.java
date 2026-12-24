package com.example.movierec.algorithm;

import java.util.List;
import java.util.Set;

/**
 * 推荐系统评价指标：RMSE、MAE、Precision@K、Recall@K。
 */
public final class MetricsEvaluator {

    private MetricsEvaluator() {
    }

    /**
     * @param actualPredicted 每项为 {真实评分, 预测评分}
     */
    public static double rmse(List<double[]> actualPredicted) {
        if (actualPredicted.isEmpty()) {
            return 0.0;
        }
        double sum = 0.0;
        for (double[] pair : actualPredicted) {
            double diff = pair[0] - pair[1];
            sum += diff * diff;
        }
        return Math.sqrt(sum / actualPredicted.size());
    }

    public static double mae(List<double[]> actualPredicted) {
        if (actualPredicted.isEmpty()) {
            return 0.0;
        }
        double sum = 0.0;
        for (double[] pair : actualPredicted) {
            sum += Math.abs(pair[0] - pair[1]);
        }
        return sum / actualPredicted.size();
    }

    public static double precisionAtK(List<Integer> recommended, Set<Integer> relevant, int k) {
        if (k <= 0) {
            return 0.0;
        }
        return hits(recommended, relevant, k) / (double) k;
    }

    public static double recallAtK(List<Integer> recommended, Set<Integer> relevant, int k) {
        if (relevant.isEmpty()) {
            return 0.0;
        }
        return hits(recommended, relevant, k) / (double) relevant.size();
    }

    private static int hits(List<Integer> recommended, Set<Integer> relevant, int k) {
        int hits = 0;
        int limit = Math.min(k, recommended.size());
        for (int i = 0; i < limit; i++) {
            if (relevant.contains(recommended.get(i))) {
                hits++;
            }
        }
        return hits;
    }
}
