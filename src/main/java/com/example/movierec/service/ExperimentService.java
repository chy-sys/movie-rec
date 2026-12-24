package com.example.movierec.service;

import com.example.movierec.algorithm.ItemSimilarityCalculator;
import com.example.movierec.algorithm.MetricsEvaluator;
import com.example.movierec.algorithm.Neighbor;
import com.example.movierec.algorithm.RatingData;
import com.example.movierec.algorithm.RatingPredictor;
import com.example.movierec.algorithm.SimilarityMetric;
import com.example.movierec.algorithm.TopNRecommender;
import com.example.movierec.algorithm.UserBasedCF;
import com.example.movierec.dto.ExperimentBatch;
import com.example.movierec.dto.ExperimentRequest;
import com.example.movierec.dto.ExperimentResult;
import com.example.movierec.entity.Rating;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * 对照实验服务：负责「数据划分 + 调用算法层 + 汇总指标」，
 * 支撑算法对比、相似度对比、邻居数 K 对比三组实验。
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ExperimentService {

    private static final int MAX_NEIGHBORS = 100;

    private final RatingService ratingService;
    private final ItemSimilarityCalculator similarityCalculator = new ItemSimilarityCalculator();

    private SplitCache cache;

    public synchronized void invalidate() {
        cache = null;
    }

    public ExperimentResult run(ExperimentRequest request) {
        ExperimentRequest req = normalize(request);
        long start = System.currentTimeMillis();
        SplitCache split = getSplit(req.getTrainRatio(), req.getSeed());
        String algorithm = req.getAlgorithm().trim().toUpperCase();
        int k = req.getK();
        int topN = req.getTopN();

        Map<Integer, Set<Integer>> relevantByUser = new HashMap<>();
        for (Rating r : split.test) {
            if (r.getRating() >= req.getRelevantThreshold()) {
                relevantByUser.computeIfAbsent(r.getUserId(), x -> new HashSet<>()).add(r.getMovieId());
            }
        }

        List<double[]> errors = new ArrayList<>(split.test.size());
        double precisionSum = 0.0;
        double recallSum = 0.0;
        int evaluatedUsers = 0;
        Set<Integer> recommendedAll = new HashSet<>();
        String metricLabel = "-";

        switch (algorithm) {
            case "BASELINE" -> {
                double globalMean = split.train.getGlobalMean();
                for (Rating r : split.test) {
                    errors.add(new double[]{r.getRating(), globalMean});
                }
                List<Integer> popular = popularItemIds(split.train, topN);
                recommendedAll.addAll(popular);
                for (Set<Integer> relevant : relevantByUser.values()) {
                    precisionSum += MetricsEvaluator.precisionAtK(popular, relevant, topN);
                    recallSum += MetricsEvaluator.recallAtK(popular, relevant, topN);
                    evaluatedUsers++;
                }
            }
            case "USER_CF" -> {
                UserBasedCF userCF = getUserCF(split);
                for (Rating r : split.test) {
                    errors.add(new double[]{r.getRating(), userCF.predict(r.getUserId(), r.getMovieId(), k)});
                }
                for (Map.Entry<Integer, Set<Integer>> entry : relevantByUser.entrySet()) {
                    List<Integer> recIds = userCF.recommend(entry.getKey(), topN, k).stream()
                            .map(UserBasedCF.RecommendedItem::movieId)
                            .toList();
                    recommendedAll.addAll(recIds);
                    precisionSum += MetricsEvaluator.precisionAtK(recIds, entry.getValue(), topN);
                    recallSum += MetricsEvaluator.recallAtK(recIds, entry.getValue(), topN);
                    evaluatedUsers++;
                }
            }
            case "ITEM_CF" -> {
                SimilarityMetric metric = SimilarityMetric.from(req.getMetric());
                metricLabel = metric.name();
                RatingPredictor predictor = new RatingPredictor(split.train, getItemNeighbors(split, metric));
                for (Rating r : split.test) {
                    errors.add(new double[]{r.getRating(), predictor.predict(r.getUserId(), r.getMovieId(), k).score()});
                }
                TopNRecommender recommender = new TopNRecommender(split.train, predictor);
                for (Map.Entry<Integer, Set<Integer>> entry : relevantByUser.entrySet()) {
                    List<Integer> recIds = recommender.recommend(entry.getKey(), topN, k).stream()
                            .map(TopNRecommender.RecommendedItem::movieId)
                            .toList();
                    recommendedAll.addAll(recIds);
                    precisionSum += MetricsEvaluator.precisionAtK(recIds, entry.getValue(), topN);
                    recallSum += MetricsEvaluator.recallAtK(recIds, entry.getValue(), topN);
                    evaluatedUsers++;
                }
            }
            default -> throw new IllegalArgumentException("不支持的算法: " + req.getAlgorithm()
                    + "（可选 ITEM_CF / USER_CF / BASELINE）");
        }

        int totalItems = split.train.getItemCount();
        double coverage = totalItems == 0 ? 0.0 : recommendedAll.size() / (double) totalItems;
        long runtime = System.currentTimeMillis() - start;
        ExperimentResult result = new ExperimentResult(
                algorithm,
                "ITEM_CF".equals(algorithm) ? metricLabel : "-",
                k,
                req.getTrainRatio(),
                topN,
                round4(MetricsEvaluator.rmse(errors)),
                round4(MetricsEvaluator.mae(errors)),
                round4(evaluatedUsers == 0 ? 0.0 : precisionSum / evaluatedUsers),
                round4(evaluatedUsers == 0 ? 0.0 : recallSum / evaluatedUsers),
                round4(coverage),
                split.test.size(),
                evaluatedUsers,
                runtime);
        log.info("实验完成: algorithm={}, metric={}, k={}, rmse={}, mae={}, P@{}={}, R@{}={}, 耗时={}ms",
                result.algorithm(), result.metric(), result.k(), result.rmse(), result.mae(),
                topN, result.precisionAtK(), topN, result.recallAtK(), runtime);
        return result;
    }

    /**
     * 一键运行报告所需的全部对照实验。
     */
    public ExperimentBatch runAll() {
        ExperimentRequest base = normalize(null);

        List<ExperimentResult> algorithmCompare = new ArrayList<>();
        for (String algorithm : List.of("BASELINE", "USER_CF", "ITEM_CF")) {
            ExperimentRequest req = copy(base);
            req.setAlgorithm(algorithm);
            algorithmCompare.add(run(req));
        }

        List<ExperimentResult> metricCompare = new ArrayList<>();
        for (String metric : List.of("COSINE", "PEARSON", "ADJUSTED_COSINE")) {
            ExperimentRequest req = copy(base);
            req.setAlgorithm("ITEM_CF");
            req.setMetric(metric);
            metricCompare.add(run(req));
        }

        List<ExperimentResult> kCompare = new ArrayList<>();
        for (int k : List.of(5, 10, 20, 40)) {
            ExperimentRequest req = copy(base);
            req.setAlgorithm("ITEM_CF");
            req.setK(k);
            kCompare.add(run(req));
        }
        return new ExperimentBatch(algorithmCompare, metricCompare, kCompare);
    }

    private synchronized SplitCache getSplit(double ratio, int seed) {
        if (cache != null && Math.abs(cache.ratio - ratio) < 1e-9 && cache.seed == seed) {
            return cache;
        }
        List<Rating> all = ratingService.list();
        if (all.isEmpty()) {
            throw new IllegalStateException("暂无评分数据，请先导入 MovieLens 数据集");
        }
        List<Rating> shuffled = new ArrayList<>(all);
        Collections.shuffle(shuffled, new Random(seed));
        int trainSize = (int) Math.round(shuffled.size() * ratio);
        RatingData train = new RatingData();
        List<Rating> test = new ArrayList<>();
        for (int i = 0; i < shuffled.size(); i++) {
            Rating r = shuffled.get(i);
            if (i < trainSize) {
                train.add(r.getUserId(), r.getMovieId(), r.getRating());
            } else {
                test.add(r);
            }
        }
        SplitCache split = new SplitCache();
        split.ratio = ratio;
        split.seed = seed;
        split.train = train;
        split.test = test;
        cache = split;
        log.info("数据集划分完成: 训练集={}, 测试集={}, 比例={}, seed={}", train.getRatingCount(), test.size(), ratio, seed);
        return split;
    }

    private synchronized Map<Integer, List<Neighbor>> getItemNeighbors(SplitCache split, SimilarityMetric metric) {
        return split.itemNeighbors.computeIfAbsent(metric,
                m -> similarityCalculator.calculate(split.train, m, MAX_NEIGHBORS));
    }

    private synchronized UserBasedCF getUserCF(SplitCache split) {
        if (split.userCF == null) {
            split.userCF = new UserBasedCF(split.train, MAX_NEIGHBORS);
        }
        return split.userCF;
    }

    private List<Integer> popularItemIds(RatingData train, int topN) {
        return train.getAllItemRatings().keySet().stream()
                .sorted((a, b) -> {
                    int byCount = Integer.compare(train.getItemRaterCount(b), train.getItemRaterCount(a));
                    if (byCount != 0) {
                        return byCount;
                    }
                    return Double.compare(train.getItemMean(b), train.getItemMean(a));
                })
                .limit(topN)
                .toList();
    }

    private ExperimentRequest normalize(ExperimentRequest request) {
        ExperimentRequest req = request == null ? new ExperimentRequest() : copy(request);
        if (req.getAlgorithm() == null || req.getAlgorithm().isBlank()) {
            req.setAlgorithm("ITEM_CF");
        }
        req.setK(Math.max(1, Math.min(200, req.getK())));
        req.setTopN(Math.max(1, Math.min(50, req.getTopN())));
        double ratio = req.getTrainRatio();
        if (ratio <= 0.1 || ratio >= 0.95) {
            ratio = 0.8;
        }
        req.setTrainRatio(ratio);
        if (req.getRelevantThreshold() <= 0 || req.getRelevantThreshold() > 5) {
            req.setRelevantThreshold(4.0);
        }
        return req;
    }

    private ExperimentRequest copy(ExperimentRequest source) {
        ExperimentRequest req = new ExperimentRequest();
        req.setAlgorithm(source.getAlgorithm());
        req.setMetric(source.getMetric());
        req.setK(source.getK());
        req.setTrainRatio(source.getTrainRatio());
        req.setTopN(source.getTopN());
        req.setSeed(source.getSeed());
        req.setRelevantThreshold(source.getRelevantThreshold());
        return req;
    }

    private double round4(double value) {
        return Math.round(value * 10000.0) / 10000.0;
    }

    private static class SplitCache {
        double ratio;
        int seed;
        RatingData train;
        List<Rating> test;
        final Map<SimilarityMetric, Map<Integer, List<Neighbor>>> itemNeighbors = new HashMap<>();
        UserBasedCF userCF;
    }
}
