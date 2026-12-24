package com.example.movierec.dto;

import java.util.List;

public record ExperimentBatch(
        List<ExperimentResult> algorithmCompare,
        List<ExperimentResult> metricCompare,
        List<ExperimentResult> kCompare
) {
}
