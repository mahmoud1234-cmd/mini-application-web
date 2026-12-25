package com.example.mini_application_web.service;

import java.math.BigDecimal;
import java.util.List;

public record EntrepreneurResult(
        long id,
        String name,
        BigDecimal start,
        BigDecimal mid,
        BigDecimal end,
        BigDecimal absoluteChange,
        BigDecimal evolutionPct,
        EvolutionStatus status,
        boolean includedInGroup,
        List<DataIssue> issues) {
}
