package com.example.movierec.algorithm;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class AlgorithmSmokeTest {

    /**
     * u1: 1=5, 2=4, 3=1
     * u2: 1=4, 2=5
     * u3: 3=5
     */
    private RatingData sample() {
        RatingData data = new RatingData();
        data.add(1, 1, 5);
        data.add(1, 2, 4);
        data.add(1, 3, 1);
        data.add(2, 1, 4);
        data.add(2, 2, 5);
        data.add(3, 3, 5);
        return data;
    }

    @Test
    void itemCfPredictsWeightedAverage() {
        RatingData data = sample();
        Map<Integer, List<Neighbor>> neighbors = new ItemSimilarityCalculator()
                .calculate(data, SimilarityMetric.COSINE, 10);

        Neighbor sim12 = neighbors.get(1).stream()
                .filter(n -> n.id() == 2).findFirst().orElseThrow();
        // (5*4 + 4*5) / (sqrt(25+16) * sqrt(16+25)) = 40/41
        assertEquals(40.0 / 41.0, sim12.similarity(), 1e-6);

        RatingPredictor predictor = new RatingPredictor(data, neighbors);
        RatingPredictor.PredictionResult result = predictor.predict(2, 3, 2);
        // item1/item3 与 item2/item3 在 u1 上共现，余弦相似度均为 1，故 (4 + 5) / 2 = 4.5
        assertFalse(result.fallback());
        assertEquals(2, result.contributions().size());
        assertEquals(4.5, result.score(), 1e-6);
    }

    @Test
    void topNExcludesRatedAndRanksByScore() {
        RatingData data = sample();
        Map<Integer, List<Neighbor>> neighbors = new ItemSimilarityCalculator()
                .calculate(data, SimilarityMetric.COSINE, 10);
        RatingPredictor predictor = new RatingPredictor(data, neighbors);
        List<TopNRecommender.RecommendedItem> recs =
                new TopNRecommender(data, predictor).recommend(2, 5, 2);

        assertEquals(1, recs.size());
        assertEquals(3, recs.get(0).movieId());
        assertEquals(4.5, recs.get(0).predictedRating(), 1e-6);
    }

    @Test
    void metricsAreCorrect() {
        List<double[]> errors = List.of(new double[]{5, 4}, new double[]{3, 4});
        assertEquals(1.0, MetricsEvaluator.rmse(errors), 1e-9);
        assertEquals(1.0, MetricsEvaluator.mae(errors), 1e-9);
        assertEquals(0.5, MetricsEvaluator.precisionAtK(List.of(3, 1), Set.of(1, 2), 2), 1e-9);
        assertEquals(0.5, MetricsEvaluator.recallAtK(List.of(3, 1), Set.of(1, 2), 2), 1e-9);
    }
}
