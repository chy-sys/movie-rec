package com.example.movierec.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecommendItem {
    private Integer movieId;
    private String title;
    private String genres;
    private Double predictedRating;
}
