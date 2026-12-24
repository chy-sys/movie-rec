package com.example.movierec.service;

import com.example.movierec.algorithm.ItemSimilarityCalculator;
import com.example.movierec.algorithm.Neighbor;
import com.example.movierec.algorithm.RatingData;
import com.example.movierec.algorithm.RatingPredictor;
import com.example.movierec.algorithm.SimilarityMetric;
import com.example.movierec.algorithm.TopNRecommender;
import com.example.movierec.dto.PredictionDetail;
import com.example.movierec.dto.RecommendItem;
import com.example.movierec.entity.Movie;
import com.example.movierec.entity.Rating;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * 推荐业务门面：负责从数据库装配内存模型、缓存离线相似度矩阵，并把算法结果包装成前端 DTO。
 * 真正的推荐计算全部在 algorithm 包内完成。
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class RecommendService {

    private static final int MAX_NEIGHBORS = 100;

    private final RatingService ratingService;
    private final MovieService movieService;
    private final UserService userService;
    private final ItemSimilarityCalculator similarityCalculator = new ItemSimilarityCalculator();

    private volatile Model model;

    private static class Model {
        RatingData data;
        Map<Integer, Movie> movies;
        final Map<SimilarityMetric, RatingPredictor> predictors = new EnumMap<>(SimilarityMetric.class);
    }

    public synchronized void invalidate() {
        model = null;
    }

    public synchronized void rebuild() {
        model = buildModel();
    }

    public List<RecommendItem> recommend(int userId, int n, int k, SimilarityMetric metric) {
        ensureUserExists(userId);
        Model m = getModel();
        if (m.data.getItemCount() == 0) {
            throw new IllegalStateException("暂无评分数据，请先导入 MovieLens 数据集");
        }
        RatingPredictor predictor = getPredictor(m, metric);
        TopNRecommender recommender = new TopNRecommender(m.data, predictor);
        return recommender.recommend(userId, Math.max(1, n), Math.max(1, k)).stream()
                .map(item -> {
                    Movie movie = m.movies.get(item.movieId());
                    return RecommendItem.builder()
                            .movieId(item.movieId())
                            .title(movie == null ? "电影#" + item.movieId() : movie.getTitle())
                            .genres(movie == null ? null : movie.getGenres())
                            .predictedRating(round2(item.predictedRating()))
                            .build();
                })
                .toList();
    }

    public PredictionDetail predict(int userId, int movieId, int k, SimilarityMetric metric) {
        ensureUserExists(userId);
        Model m = getModel();
        Movie movie = m.movies.get(movieId);
        if (movie == null) {
            throw new IllegalArgumentException("电影不存在: " + movieId);
        }
        RatingPredictor predictor = getPredictor(m, metric);
        RatingPredictor.PredictionResult result = predictor.predict(userId, movieId, Math.max(1, k));
        Double actual = m.data.getUserRating(userId, movieId);
        List<PredictionDetail.NeighborContribution> neighbors = result.contributions().stream()
                .map(c -> {
                    Movie nb = m.movies.get(c.movieId());
                    return PredictionDetail.NeighborContribution.builder()
                            .movieId(c.movieId())
                            .title(nb == null ? "电影#" + c.movieId() : nb.getTitle())
                            .similarity(round4(c.similarity()))
                            .rating(c.rating())
                            .build();
                })
                .toList();
        return PredictionDetail.builder()
                .userId(userId)
                .movieId(movieId)
                .movieTitle(movie.getTitle())
                .predictedRating(round2(result.score()))
                .actualRating(actual)
                .fallback(result.fallback())
                .neighbors(neighbors)
                .build();
    }

    private Model getModel() {
        Model m = model;
        if (m == null) {
            synchronized (this) {
                m = model;
                if (m == null) {
                    m = buildModel();
                    model = m;
                }
            }
        }
        return m;
    }

    private Model buildModel() {
        long start = System.currentTimeMillis();
        RatingData data = new RatingData();
        for (Rating r : ratingService.list()) {
            data.add(r.getUserId(), r.getMovieId(), r.getRating());
        }
        Model m = new Model();
        m.data = data;
        m.movies = movieService.mapById();
        log.info("推荐模型数据加载完成: 用户={}, 电影={}, 评分={}, 耗时={}ms",
                data.getUserCount(), data.getItemCount(), data.getRatingCount(), System.currentTimeMillis() - start);
        return m;
    }

    /**
     * 相似度矩阵离线计算一次并缓存在内存，后续请求只做查表与加权求和。
     */
    private RatingPredictor getPredictor(Model m, SimilarityMetric metric) {
        synchronized (m) {
            RatingPredictor predictor = m.predictors.get(metric);
            if (predictor == null) {
                long start = System.currentTimeMillis();
                Map<Integer, List<Neighbor>> neighbors = similarityCalculator.calculate(m.data, metric, MAX_NEIGHBORS);
                predictor = new RatingPredictor(m.data, neighbors);
                m.predictors.put(metric, predictor);
                log.info("物品相似度矩阵构建完成: metric={}, 耗时={}ms", metric, System.currentTimeMillis() - start);
            }
            return predictor;
        }
    }

    private void ensureUserExists(int userId) {
        if (userService.getById(userId) == null) {
            throw new IllegalArgumentException("用户不存在: " + userId);
        }
    }

    private double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private double round4(double value) {
        return Math.round(value * 10000.0) / 10000.0;
    }
}
