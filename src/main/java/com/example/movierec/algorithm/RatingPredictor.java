package com.example.movierec.algorithm;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 评分预测器：利用目标物品的 Top-K 相似邻居，对用户已有评分做相似度加权平均。
 * <pre>
 * r_hat(u, i) = sum_{j in N(i) ∩ I(u)} sim(i, j) * r(u, j) / sum sim(i, j)
 * </pre>
 * 若没有可用邻居，则按「用户均分 -> 物品均分 -> 全局均分」逐级兜底。
 */
public class RatingPredictor {

    private final RatingData data;
    private final Map<Integer, List<Neighbor>> itemNeighbors;

    public RatingPredictor(RatingData data, Map<Integer, List<Neighbor>> itemNeighbors) {
        this.data = data;
        this.itemNeighbors = itemNeighbors;
    }

    public PredictionResult predict(int userId, int movieId, int k) {
        Double existing = data.getUserRating(userId, movieId);
        if (existing != null) {
            return new PredictionResult(existing, List.of(), false);
        }
        Map<Integer, Double> userRatings = data.getUserRatings(userId);
        List<Contribution> contributions = new ArrayList<>();
        double numerator = 0.0;
        double denominator = 0.0;
        if (!userRatings.isEmpty() && k > 0) {
            for (Neighbor neighbor : itemNeighbors.getOrDefault(movieId, Collections.emptyList())) {
                Double r = userRatings.get(neighbor.id());
                if (r == null) {
                    continue;
                }
                numerator += neighbor.similarity() * r;
                denominator += neighbor.similarity();
                contributions.add(new Contribution(neighbor.id(), neighbor.similarity(), r));
                if (contributions.size() >= k) {
                    break;
                }
            }
        }
        if (denominator > 0) {
            return new PredictionResult(clamp(numerator / denominator), contributions, false);
        }
        double fallback;
        if (!userRatings.isEmpty()) {
            fallback = data.getUserMean(userId);
        } else if (data.getAllItemRatings().containsKey(movieId)) {
            fallback = data.getItemMean(movieId);
        } else {
            fallback = data.getGlobalMean();
        }
        return new PredictionResult(clamp(fallback), List.of(), true);
    }

    private static double clamp(double value) {
        return Math.max(1.0, Math.min(5.0, value));
    }

    public record Contribution(int movieId, double similarity, double rating) {
    }

    public record PredictionResult(double score, List<Contribution> contributions, boolean fallback) {
    }
}
