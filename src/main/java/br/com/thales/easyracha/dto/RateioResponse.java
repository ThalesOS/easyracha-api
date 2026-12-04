package br.com.thales.easyracha.dto;

import br.com.thales.easyracha.model.PlayerType;

import java.math.BigDecimal;
import java.util.List;

public record RateioResponse(
        Long matchId,
        String location,
        String pixKey,
        boolean finished,
        BigDecimal courtCost,
        BigDecimal collected,
        BigDecimal remainingAmount,
        BigDecimal costPerPerson,
        BigDecimal estimatedCostPerSlot,
        long confirmedCount,
        long casualCount,
        long monthlyCount,
        int maxPlayers,
        int openSlots,
        List<ParticipantSummary> confirmed,
        List<ParticipantSummary> pending
) {
    public record ParticipantSummary(
            Long attendanceId,
            Long playerId,
            String name,
            String phone,
            PlayerType type,
            boolean paid
    ) {}
}
