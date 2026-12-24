package com.example.movierec.util;

import com.example.movierec.entity.Movie;
import com.example.movierec.entity.Rating;
import com.example.movierec.entity.User;
import com.example.movierec.service.MovieService;
import com.example.movierec.service.RatingService;
import com.example.movierec.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 解析 MovieLens 100K 数据集（u.data / u.item / u.user）并批量写入数据库。
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class MovieLensLoader {

    private static final String[] GENRES = {
            "unknown", "Action", "Adventure", "Animation", "Children's", "Comedy", "Crime",
            "Documentary", "Drama", "Fantasy", "Film-Noir", "Horror", "Musical", "Mystery",
            "Romance", "Sci-Fi", "Thriller", "War", "Western"
    };
    private static final String DEFAULT_PASSWORD = "123456";

    private final UserService userService;
    private final MovieService movieService;
    private final RatingService ratingService;

    public Map<String, Object> load(String dir, boolean reset) throws IOException {
        Path base = Path.of(dir);
        if (!Files.exists(base.resolve("u.data"))) {
            throw new IllegalArgumentException("目录下未找到 u.data: " + base.toAbsolutePath());
        }
        if (reset) {
            ratingService.remove(null);
            movieService.remove(null);
            userService.remove(null);
        } else if (ratingService.count() > 0) {
            throw new IllegalStateException("数据库中已有评分数据，如需重新导入请传 reset=true");
        }

        long start = System.currentTimeMillis();
        int movieCount = loadMovies(base);
        int userCount = loadUsers(base);
        int ratingCount = loadRatings(base);
        log.info("MovieLens 导入完成: 电影={}, 用户={}, 评分={}, 耗时={}ms",
                movieCount, userCount, ratingCount, System.currentTimeMillis() - start);

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("movies", movieCount);
        summary.put("users", userCount);
        summary.put("ratings", ratingCount);
        return summary;
    }

    private int loadMovies(Path base) throws IOException {
        Path file = base.resolve("u.item");
        if (!Files.exists(file)) {
            return 0;
        }
        List<Movie> movies = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.ISO_8859_1)) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                String[] parts = line.split("\\|", -1);
                if (parts.length < 5) {
                    continue;
                }
                Movie movie = new Movie();
                movie.setId(Integer.parseInt(parts[0].trim()));
                movie.setTitle(parts[1]);
                movie.setReleaseDate(parts[2].isBlank() ? null : parts[2]);
                movie.setImdbUrl(parts[4].isBlank() ? null : parts[4]);
                StringBuilder genres = new StringBuilder();
                for (int i = 0; i < GENRES.length && 5 + i < parts.length; i++) {
                    if ("1".equals(parts[5 + i])) {
                        if (genres.length() > 0) {
                            genres.append('|');
                        }
                        genres.append(GENRES[i]);
                    }
                }
                movie.setGenres(genres.toString());
                movies.add(movie);
            }
        }
        if (!movies.isEmpty()) {
            movieService.saveBatch(movies, 1000);
        }
        return movies.size();
    }

    private int loadUsers(Path base) throws IOException {
        Path file = base.resolve("u.user");
        if (!Files.exists(file)) {
            return 0;
        }
        List<User> users = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.ISO_8859_1)) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                String[] parts = line.split("\\|", -1);
                if (parts.length < 2) {
                    continue;
                }
                User user = new User();
                user.setId(Integer.parseInt(parts[0].trim()));
                user.setUsername("user" + user.getId());
                user.setPassword(DEFAULT_PASSWORD);
                user.setAge(parseInt(parts, 1));
                user.setGender(parts.length > 2 ? parts[2] : null);
                user.setOccupation(parts.length > 3 ? parts[3] : null);
                user.setZipCode(parts.length > 4 ? parts[4] : null);
                users.add(user);
            }
        }
        if (!users.isEmpty()) {
            userService.saveBatch(users, 1000);
        }
        return users.size();
    }

    private int loadRatings(Path base) throws IOException {
        List<Rating> ratings = new ArrayList<>(120_000);
        try (BufferedReader reader = Files.newBufferedReader(base.resolve("u.data"), StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                String[] parts = line.trim().split("\\s+");
                if (parts.length < 4) {
                    continue;
                }
                Rating rating = new Rating();
                rating.setUserId(Integer.parseInt(parts[0]));
                rating.setMovieId(Integer.parseInt(parts[1]));
                rating.setRating(Double.parseDouble(parts[2]));
                rating.setTs(Long.parseLong(parts[3]));
                ratings.add(rating);
            }
        }
        if (!ratings.isEmpty()) {
            ratingService.saveBatch(ratings, 2000);
        }
        return ratings.size();
    }

    private Integer parseInt(String[] parts, int index) {
        if (index >= parts.length || parts[index].isBlank()) {
            return null;
        }
        try {
            return Integer.parseInt(parts[index].trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
