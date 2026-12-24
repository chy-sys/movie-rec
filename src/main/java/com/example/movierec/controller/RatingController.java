package com.example.movierec.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.movierec.common.Result;
import com.example.movierec.dto.RatedMovie;
import com.example.movierec.dto.UserRatingStats;
import com.example.movierec.entity.Movie;
import com.example.movierec.entity.Rating;
import com.example.movierec.service.ExperimentService;
import com.example.movierec.service.MovieService;
import com.example.movierec.service.RatingService;
import com.example.movierec.service.RecommendService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ratings")
@RequiredArgsConstructor
public class RatingController {

    private final RatingService ratingService;
    private final MovieService movieService;
    private final RecommendService recommendService;
    private final ExperimentService experimentService;

    @PostMapping
    public Result<Rating> rate(@RequestBody Rating rating) {
        if (rating.getUserId() == null || rating.getMovieId() == null) {
            throw new IllegalArgumentException("userId 和 movieId 不能为空");
        }
        if (rating.getRating() == null || rating.getRating() < 1 || rating.getRating() > 5) {
            throw new IllegalArgumentException("评分必须在 1~5 之间");
        }
        Rating saved = ratingService.upsert(rating.getUserId(), rating.getMovieId(), rating.getRating());
        recommendService.invalidate();
        experimentService.invalidate();
        return Result.ok(saved);
    }

    @GetMapping("/user/{userId}")
    public Result<List<RatedMovie>> userRatings(@PathVariable Integer userId) {
        Map<Integer, Movie> movies = movieService.mapById();
        List<RatedMovie> list = ratingService.list(new LambdaQueryWrapper<Rating>()
                        .eq(Rating::getUserId, userId)
                        .orderByDesc(Rating::getTs))
                .stream()
                .map(r -> {
                    Movie movie = movies.get(r.getMovieId());
                    return new RatedMovie(r.getMovieId(),
                            movie == null ? "电影#" + r.getMovieId() : movie.getTitle(),
                            r.getRating());
                })
                .toList();
        return Result.ok(list);
    }

    @GetMapping("/user/{userId}/stats")
    public Result<UserRatingStats> userStats(@PathVariable Integer userId) {
        Map<Integer, Movie> movies = movieService.mapById();
        List<Rating> ratings = ratingService.list(new LambdaQueryWrapper<Rating>()
                .eq(Rating::getUserId, userId));

        int totalCount = ratings.size();
        double avgRating = ratings.stream()
                .mapToDouble(Rating::getRating)
                .average()
                .orElse(0.0);

        Map<String, int[]> genreCount = new HashMap<>();
        Map<String, Double> genreSum = new HashMap<>();
        for (Rating r : ratings) {
            Movie movie = movies.get(r.getMovieId());
            if (movie == null || movie.getGenres() == null || movie.getGenres().isBlank()) {
                continue;
            }
            for (String part : movie.getGenres().split("\\|")) {
                String genre = part.trim();
                if (genre.isEmpty()) {
                    continue;
                }
                genreCount.computeIfAbsent(genre, k -> new int[]{0})[0]++;
                genreSum.merge(genre, r.getRating(), Double::sum);
            }
        }

        List<UserRatingStats.GenrePreference> preferences = new ArrayList<>();
        genreCount.forEach((genre, count) -> {
            double avg = genreSum.get(genre) / count[0];
            preferences.add(new UserRatingStats.GenrePreference(genre, count[0], round2(avg)));
        });
        preferences.sort((a, b) -> Integer.compare(b.count(), a.count()));

        return Result.ok(new UserRatingStats(totalCount, round2(avgRating), preferences));
    }

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
