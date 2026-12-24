package com.example.movierec.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PredictionDetail {

    private Integer userId;
    private Integer movieId;
    private String movieTitle;
    private Double predictedRating;
    private Double actualRating;
    private Boolean fallback;
    private List<NeighborContribution> neighbors;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class NeighborContribution {
        private Integer movieId;
        private String title;
        private Double similarity;
        private Double rating;
    }
}
