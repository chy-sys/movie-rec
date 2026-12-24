package com.example.movierec.config;

import com.example.movierec.service.RatingService;
import com.example.movierec.service.RecommendService;
import com.example.movierec.util.MovieLensLoader;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 启动时若评分表为空且 data-dir 下存在 u.data，则自动导入 MovieLens 并预热内存模型。
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final RatingService ratingService;
    private final MovieLensLoader loader;
    private final RecommendService recommendService;

    @Value("${movielens.data-dir:./data/ml-100k}")
    private String dataDir;

    @Override
    public void run(String... args) {
        try {
            if (ratingService.count() == 0) {
                Path dir = Path.of(dataDir);
                if (Files.exists(dir.resolve("u.data"))) {
                    loader.load(dataDir, false);
                } else {
                    log.warn("未找到 MovieLens 数据目录 {}（需包含 u.data / u.item / u.user）。"
                            + "可下载 ml-100k 解压到该目录后重启，或调用 POST /api/movies/import?dir=...",
                            dir.toAbsolutePath());
                }
            }
            if (ratingService.count() > 0) {
                recommendService.rebuild();
            }
        } catch (Exception e) {
            log.warn("启动初始化数据/模型失败: {}", e.getMessage());
        }
    }
}
