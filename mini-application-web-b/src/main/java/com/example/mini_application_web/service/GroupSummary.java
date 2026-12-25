package com.example.mini_application_web.service;

import java.math.BigDecimal;
import java.util.List;

public record GroupSummary(
        int entrepreneurCount,
        List<String> includedNames,
        BigDecimal totalStart,
        BigDecimal totalEnd,
        BigDecimal evolutionPct,
        List<String> outlierNames,
        BigDecimal evolutionPctExcludingOutliers,
        BigDecimal medianEvolutionPct,
        int medianSampleSize) {
}
