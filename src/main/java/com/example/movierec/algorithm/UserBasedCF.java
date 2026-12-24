package com.example.movierec.algorithm;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * UserCF（用于对照实验）：
 * 按共评电影向量余弦计算用户相似度，预测时取目标电影上最相似的 K 个用户做加权平均。
 */
public class UserBasedCF {

    private static final double EPS = 1e-12;

    private final RatingData data;
    private final Map<Integer, List<Neighbor>> userNeighbors;

    public UserBasedCF(RatingData data, int maxNeighbors) {
        this.data = data;
        this.userNeighbors = calculateUserNeighbors(data, maxNeighbors);
    }

    private static Map<Integer, List<Neighbor>> calculateUserNeighbors(RatingData data, int maxNeighbors) {
        Map<Long, double[]> pairStats = new HashMap<>(1 << 20);
        for (Map.Entry<Integer, Map<Integer, Double>> itemEntry : data.getAllItemRatings().entrySet()) {
            Map<Integer, Double> ratings = itemEntry.getValue();
            List<Integer> users = new ArrayList<>(ratings.keySet());
            Collections.sort(users);
            for (int a = 0; a < users.size(); a++) {
                int userA = users.get(a);
                double ra = ratings.get(userA);
                for (int b = a + 1; b < users.size(); b++) {
                    int userB = users.get(b);
                    double rb = ratings.get(userB);
                    long key = (((long) userA) << 32) | (userB & 0xffffffffL);
                    double[] s = pairStats.get(key);
                    if (s == null) {
                        s = new double[3];
                        pairStats.put(key, s);
                    }
                    s[0] += ra * rb;
                    s[1] += ra * ra;
                    s[2] += rb * rb;
                }
            }
        }

        Map<Integer, List<Neighbor>> result = new HashMap<>();
        for (Map.Entry<Long, double[]> entry : pairStats.entrySet()) {
            double[] s = entry.getValue();
            if (s[0] <= 0 || s[1] <= EPS || s[2] <= EPS) {
                continue;
            }
            double sim = s[0] / Math.sqrt(s[1] * s[2]);
            if (Double.isNaN(sim) || sim <= 0) {
                continue;
            }
            long key = entry.getKey();
            int userA = (int) (key >>> 32);
            int userB = (int) key;
            result.computeIfAbsent(userA, k -> new ArrayList<>()).add(new Neighbor(userB, sim));
            result.computeIfAbsent(userB, k -> new ArrayList<>()).add(new Neighbor(userA, sim));
        }
        for (List<Neighbor> list : result.values()) {
            list.sort((x, y) -> Double.compare(y.similarity(), x.similarity()));
            if (list.size() > maxNeighbors) {
                list.subList(maxNeighbors, list.size()).clear();
            }
        }
        return result;
    }

    public double predict(int userId, int movieId, int k) {
        Double existing = data.getUserRating(userId, movieId);
        if (existing != null) {
            return existing;
        }
        double numerator = 0.0;
        double denominator = 0.0;
        int used = 0;
        for (Neighbor neighbor : userNeighbors.getOrDefault(userId, Collections.emptyList())) {
            Double r = data.getUserRating(neighbor.id(), movieId);
            if (r == null) {
                continue;
            }
            numerator += neighbor.similarity() * r;
            denominator += neighbor.similarity();
            if (++used >= k) {
                break;
            }
        }
        if (denominator > 0) {
            return clamp(numerator / denominator);
        }
        Map<Integer, Double> userRatings = data.getUserRatings(userId);
        if (!userRatings.isEmpty()) {
            return clamp(data.getUserMean(userId));
        }
        if (data.getAllItemRatings().containsKey(movieId)) {
            return clamp(data.getItemMean(movieId));
        }
        return clamp(data.getGlobalMean());
    }

    public List<RecommendedItem> recommend(int userId, int n, int k) {
        Map<Integer, Double> userRatings = data.getUserRatings(userId);
        Set<Integer> excluded = new HashSet<>(userRatings.keySet());
        // 候选集来自相似用户评过的电影，避免对全部电影做预测
        Set<Integer> candidateItems = new HashSet<>();
        int neighborLimit = Math.max(k * 5, 50);
        int processed = 0;
        for (Neighbor neighbor : userNeighbors.getOrDefault(userId, Collections.emptyList())) {
            candidateItems.addAll(data.getUserRatings(neighbor.id()).keySet());
            if (++processed >= neighborLimit) {
                break;
            }
        }
        // 用户没有相似邻居（如 80/20 划分后的冷启动）时，用全部物品兜底
        if (candidateItems.isEmpty()) {
            candidateItems.addAll(data.getAllItemIds());
        }

        List<RecommendedItem> result = new ArrayList<>();
        for (Integer movieId : candidateItems) {
            if (excluded.contains(movieId)) {
                continue;
            }
            result.add(new RecommendedItem(movieId, predict(userId, movieId, k)));
        }
        result.sort(Comparator.comparingDouble(RecommendedItem::predictedRating).reversed());
        List<RecommendedItem> top = new ArrayList<>(result.subList(0, Math.min(n, result.size())));

        if (top.size() < n) {
            topIds(top, excluded, n, top);
        }
        return top;
    }

    private void topIds(List<RecommendedItem> top, Set<Integer> excluded, int n, List<RecommendedItem> result) {
        data.getAllItemRatings().keySet().stream()
                .filter(id -> !excluded.contains(id))
                .sorted((a, b) -> {
                    int byCount = Integer.compare(data.getItemRaterCount(b), data.getItemRaterCount(a));
                    if (byCount != 0) {
                        return byCount;
                    }
                    return Double.compare(data.getItemMean(b), data.getItemMean(a));
                })
                .forEach(id -> {
                    if (result.size() < n && result.stream().noneMatch(x -> x.movieId() == id)) {
                        result.add(new RecommendedItem(id, data.getItemMean(id)));
                    }
                });
    }

    private static double clamp(double value) {
        return Math.max(1.0, Math.min(5.0, value));
    }

    public record RecommendedItem(int movieId, double predictedRating) {
    }
}
