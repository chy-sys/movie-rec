package com.example.movierec.algorithm;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 在线 Top-N 推荐：对用户未评分的电影逐个预测评分，取最高的 N 个。
 * 冷启动 / 没有任何相似邻居可用时，用「高评分人数 + 高均分」的热门电影兜底。
 */
public class TopNRecommender {

    private final RatingData data;
    private final RatingPredictor predictor;

    public TopNRecommender(RatingData data, RatingPredictor predictor) {
        this.data = data;
        this.predictor = predictor;
    }

    public List<RecommendedItem> recommend(int userId, int n, int k) {
        Map<Integer, Double> userRatings = data.getUserRatings(userId);
        Set<Integer> excluded = new HashSet<>(userRatings.keySet());
        List<RecommendedItem> candidates = new ArrayList<>();

        for (Integer movieId : data.getAllItemIds()) {
            if (excluded.contains(movieId)) {
                continue;
            }
            RatingPredictor.PredictionResult result = predictor.predict(userId, movieId, k);
            if (!result.fallback()) {
                candidates.add(new RecommendedItem(movieId, result.score()));
                excluded.add(movieId);
            }
        }
        candidates.sort(Comparator.comparingDouble(RecommendedItem::predictedRating).reversed());
        List<RecommendedItem> result = new ArrayList<>(candidates.subList(0, Math.min(n, candidates.size())));

        if (result.size() < n) {
            List<Integer> popular = data.getAllItemRatings().keySet().stream()
                    .filter(id -> !excluded.contains(id))
                    .sorted((a, b) -> {
                        int byCount = Integer.compare(data.getItemRaterCount(b), data.getItemRaterCount(a));
                        if (byCount != 0) {
                            return byCount;
                        }
                        return Double.compare(data.getItemMean(b), data.getItemMean(a));
                    })
                    .toList();
            for (Integer movieId : popular) {
                if (result.size() >= n) {
                    break;
                }
                result.add(new RecommendedItem(movieId, data.getItemMean(movieId)));
            }
        }
        return result;
    }

    public record RecommendedItem(int movieId, double predictedRating) {
    }
}
