package com.example.movierec.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.movierec.common.Result;
import com.example.movierec.entity.Movie;
import com.example.movierec.service.ExperimentService;
import com.example.movierec.service.MovieService;
import com.example.movierec.service.RecommendService;
import com.example.movierec.util.MovieLensLoader;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/movies")
@RequiredArgsConstructor
public class MovieController {

    private final MovieService movieService;
    private final MovieLensLoader loader;
    private final RecommendService recommendService;
    private final ExperimentService experimentService;

    @GetMapping
    public Result<Page<Movie>> page(@RequestParam(required = false) String keyword,
                                    @RequestParam(defaultValue = "1") long page,
                                    @RequestParam(defaultValue = "10") long size) {
        List<Movie> all;
        if (keyword != null && !keyword.isBlank()) {
            String kw = keyword.trim().toLowerCase();
            all = movieService.list().stream()
                    .filter(m -> m.getTitle() != null && m.getTitle().toLowerCase().contains(kw))
                    .sorted(Comparator
                            .comparing((Movie m) -> m.getTitle().toLowerCase().startsWith(kw) ? 0 : 1)
                            .thenComparing(Movie::getId))
                    .toList();
        } else {
            all = movieService.list(new LambdaQueryWrapper<Movie>().orderByAsc(Movie::getId));
        }

        long sizeClamped = Math.min(Math.max(size, 1), 100);
        long total = all.size();
        long from = (page - 1) * sizeClamped;
        long to = Math.min(from + sizeClamped, total);
        List<Movie> records = from >= total ? List.of() : new ArrayList<>(all.subList((int) from, (int) to));

        Page<Movie> result = new Page<>(page, sizeClamped, total);
        result.setRecords(records);
        return Result.ok(result);
    }

    @GetMapping("/{id}")
    public Result<Movie> detail(@PathVariable Integer id) {
        Movie movie = movieService.getById(id);
        if (movie == null) {
            throw new IllegalArgumentException("电影不存在: " + id);
        }
        return Result.ok(movie);
    }

    @PostMapping("/import")
    public Result<Map<String, Object>> importData(
            @RequestParam(defaultValue = "./data/ml-100k") String dir,
            @RequestParam(defaultValue = "false") boolean reset) throws IOException {
        Map<String, Object> summary = loader.load(dir, reset);
        recommendService.invalidate();
        experimentService.invalidate();
        return Result.ok(summary);
    }
}
