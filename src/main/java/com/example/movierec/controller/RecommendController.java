package com.example.movierec.controller;

import com.example.movierec.algorithm.SimilarityMetric;
import com.example.movierec.common.Result;
import com.example.movierec.dto.ExperimentBatch;
import com.example.movierec.dto.ExperimentRequest;
import com.example.movierec.dto.ExperimentResult;
import com.example.movierec.dto.PredictionDetail;
import com.example.movierec.dto.RecommendItem;
import com.example.movierec.service.ExperimentService;
import com.example.movierec.service.RecommendService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class RecommendController {

    private final RecommendService recommendService;
    private final ExperimentService experimentService;

    @GetMapping("/recommend/{userId}")
    public Result<List<RecommendItem>> recommend(@PathVariable Integer userId,
                                                 @RequestParam(defaultValue = "10") int n,
                                                 @RequestParam(defaultValue = "20") int k,
                                                 @RequestParam(defaultValue = "COSINE") String metric) {
        return Result.ok(recommendService.recommend(userId, n, k, SimilarityMetric.from(metric)));
    }

    @GetMapping("/predict")
    public Result<PredictionDetail> predict(@RequestParam Integer userId,
                                            @RequestParam Integer movieId,
                                            @RequestParam(defaultValue = "20") int k,
                                            @RequestParam(defaultValue = "COSINE") String metric) {
        return Result.ok(recommendService.predict(userId, movieId, k, SimilarityMetric.from(metric)));
    }

    @PostMapping("/recommend/refresh")
    public Result<String> refresh() {
        recommendService.rebuild();
        return Result.ok("推荐模型已重建");
    }

    @PostMapping("/experiment/run")
    public Result<ExperimentResult> experiment(@RequestBody(required = false) ExperimentRequest request) {
        return Result.ok(experimentService.run(request));
    }

    @PostMapping("/experiment/all")
    public Result<ExperimentBatch> experimentAll() {
        return Result.ok(experimentService.runAll());
    }
}
