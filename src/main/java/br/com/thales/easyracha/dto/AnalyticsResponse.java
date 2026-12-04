package br.com.thales.easyracha.dto;

import java.math.BigDecimal;

public record AnalyticsResponse(
        long totalMatches,
        long openMatches,
        long finishedMatches,
        long totalConfirmedAttendances,
        long totalRegisteredPlayers,
        BigDecimal totalCourtCost,
        BigDecimal totalCollected
) {}
