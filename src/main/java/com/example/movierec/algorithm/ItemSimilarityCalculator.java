package com.example.movierec.algorithm;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * ItemCF 离线阶段：计算物品两两相似度，并保留每个物品 Top-K 个正相关邻居。
 * <p>
 * 累计量（按共现用户）：
 * s[0]=sum(r_a), s[1]=sum(r_b), s[2]=sum(r_a*r_b),
 * s[3]=sum(r_a^2), s[4]=sum(r_b^2), s[5]=共现用户数
 * <p>
 * COSINE:          sim = sum(ra*rb) / sqrt(sum(ra^2) * sum(rb^2))
 * ADJUSTED_COSINE: 先减去用户均分再按余弦公式计算
 * PEARSON:         sim = cov / sqrt(varA * varB)，在共现用户集合上计算
 */
public class ItemSimilarityCalculator {

    private static final double EPS = 1e-12;

    public Map<Integer, List<Neighbor>> calculate(RatingData data, SimilarityMetric metric, int maxNeighbors) {
        Map<Long, double[]> pairStats = new HashMap<>(1 << 20);
        for (Map.Entry<Integer, Map<Integer, Double>> userEntry : data.getAllUserRatings().entrySet()) {
            int userId = userEntry.getKey();
            Map<Integer, Double> ratings = userEntry.getValue();
            double userMean = metric == SimilarityMetric.ADJUSTED_COSINE ? data.getUserMean(userId) : 0.0;

            List<Integer> items = new ArrayList<>(ratings.keySet());
            Collections.sort(items);
            for (int a = 0; a < items.size(); a++) {
                int itemA = items.get(a);
                double ra = ratings.get(itemA) - userMean;
                for (int b = a + 1; b < items.size(); b++) {
                    int itemB = items.get(b);
                    double rb = ratings.get(itemB) - userMean;
                    long key = pairKey(itemA, itemB);
                    double[] s = pairStats.get(key);
                    if (s == null) {
                        s = new double[6];
                        pairStats.put(key, s);
                    }
                    s[0] += ra;
                    s[1] += rb;
                    s[2] += ra * rb;
                    s[3] += ra * ra;
                    s[4] += rb * rb;
                    s[5] += 1;
                }
            }
        }

        Map<Integer, List<Neighbor>> neighbors = new HashMap<>();
        for (Map.Entry<Long, double[]> entry : pairStats.entrySet()) {
            long key = entry.getKey();
            int itemA = (int) (key >>> 32);
            int itemB = (int) key;
            double[] s = entry.getValue();
            double sim = similarity(metric, s);
            if (Double.isNaN(sim) || sim <= 0) {
                continue;
            }
            neighbors.computeIfAbsent(itemA, k -> new ArrayList<>()).add(new Neighbor(itemB, sim));
            neighbors.computeIfAbsent(itemB, k -> new ArrayList<>()).add(new Neighbor(itemA, sim));
        }

        for (Map.Entry<Integer, List<Neighbor>> entry : neighbors.entrySet()) {
            List<Neighbor> list = entry.getValue();
            list.sort((x, y) -> Double.compare(y.similarity(), x.similarity()));
            if (list.size() > maxNeighbors) {
                entry.setValue(new ArrayList<>(list.subList(0, maxNeighbors)));
            }
        }
        return neighbors;
    }

    private double similarity(SimilarityMetric metric, double[] s) {
        if (metric == SimilarityMetric.PEARSON) {
            double n = s[5];
            if (n < 2) {
                return 0;
            }
            double cov = s[2] - s[0] * s[1] / n;
            double varA = s[3] - s[0] * s[0] / n;
            double varB = s[4] - s[1] * s[1] / n;
            if (cov <= 0 || varA <= EPS || varB <= EPS) {
                return 0;
            }
            return cov / Math.sqrt(varA * varB);
        }
        // COSINE / ADJUSTED_COSINE
        if (s[2] <= 0 || s[3] <= EPS || s[4] <= EPS) {
            return 0;
        }
        return s[2] / Math.sqrt(s[3] * s[4]);
    }

    private long pairKey(int a, int b) {
        int lo = Math.min(a, b);
        int hi = Math.max(a, b);
        return (((long) lo) << 32) | (hi & 0xffffffffL);
    }
}
