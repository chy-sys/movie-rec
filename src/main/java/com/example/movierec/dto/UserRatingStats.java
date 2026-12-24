package com.example.movierec.dto;

import java.util.List;

public record UserRatingStats(int totalCount, double avgRating, List<GenrePreference> genrePreferences) {

    public record GenrePreference(String genre, int count, double avgRating) {
    }
}
