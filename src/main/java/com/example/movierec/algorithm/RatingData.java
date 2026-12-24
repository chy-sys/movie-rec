package com.example.movierec.algorithm;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * 算法层内部使用的纯内存评分数据，不依赖 Spring / 数据库。
 * 同时维护「用户 -> 电影」和「电影 -> 用户」两个倒排索引。
 */
public class RatingData {

    private final Map<Integer, Map<Integer, Double>> userRatings = new HashMap<>();
    private final Map<Integer, Map<Integer, Double>> itemRatings = new HashMap<>();
    private final Map<Integer, Double> userMeans = new HashMap<>();
    private final Map<Integer, Double> itemMeans = new HashMap<>();
    private double sum;
    private long count;

    public void add(int userId, int movieId, double rating) {
        userRatings.computeIfAbsent(userId, k -> new HashMap<>()).put(movieId, rating);
        itemRatings.computeIfAbsent(movieId, k -> new HashMap<>()).put(userId, rating);
        sum += rating;
        count++;
    }

    public Map<Integer, Double> getUserRatings(int userId) {
        return userRatings.getOrDefault(userId, Collections.emptyMap());
    }

    public Double getUserRating(int userId, int movieId) {
        Map<Integer, Double> ratings = userRatings.get(userId);
        return ratings == null ? null : ratings.get(movieId);
    }

    public Map<Integer, Map<Integer, Double>> getAllUserRatings() {
        return userRatings;
    }

    public Map<Integer, Map<Integer, Double>> getAllItemRatings() {
        return itemRatings;
    }

    public Set<Integer> getAllItemIds() {
        return itemRatings.keySet();
    }

    public double getGlobalMean() {
        return count == 0 ? 0.0 : sum / count;
    }

    public double getUserMean(int userId) {
        return userMeans.computeIfAbsent(userId, u -> {
            Map<Integer, Double> ratings = userRatings.get(u);
            if (ratings == null || ratings.isEmpty()) {
                return getGlobalMean();
            }
            double s = 0;
            for (double v : ratings.values()) {
                s += v;
            }
            return s / ratings.size();
        });
    }

    public double getItemMean(int movieId) {
        return itemMeans.computeIfAbsent(movieId, i -> {
            Map<Integer, Double> ratings = itemRatings.get(i);
            if (ratings == null || ratings.isEmpty()) {
                return getGlobalMean();
            }
            double s = 0;
            for (double v : ratings.values()) {
                s += v;
            }
            return s / ratings.size();
        });
    }

    public int getItemRaterCount(int movieId) {
        Map<Integer, Double> ratings = itemRatings.get(movieId);
        return ratings == null ? 0 : ratings.size();
    }

    public int getUserCount() {
        return userRatings.size();
    }

    public int getItemCount() {
        return itemRatings.size();
    }

    public long getRatingCount() {
        return count;
    }
}
