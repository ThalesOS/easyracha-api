package br.com.thales.easyracha.dto;

import br.com.thales.easyracha.model.PlayerType;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record MatchResponse(
        Long id,
        String location,
        String sport,
        LocalDateTime dateTime,
        BigDecimal courtCost,
        Integer maxPlayers,
        String pixKey,
        boolean finished,
        String creatorName,
        long confirmedCount,
        List<AttendanceSummary> attendances
) {
    public record AttendanceSummary(
            Long id,
            boolean confirmed,
            boolean paid,
            PlayerSummary player
    ) {}

    public record PlayerSummary(
            Long id,
            String name,
            String phone,
            PlayerType type
    ) {}
}
