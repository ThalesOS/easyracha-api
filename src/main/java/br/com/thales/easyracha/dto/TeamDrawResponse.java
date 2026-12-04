package br.com.thales.easyracha.dto;

import br.com.thales.easyracha.model.PlayerType;

import java.util.List;

public record TeamDrawResponse(
        Long matchId,
        String location,
        int totalConfirmed,
        List<TeamPlayer> teamA,
        List<TeamPlayer> teamB
) {
    public record TeamPlayer(
            Long playerId,
            String name,
            PlayerType type
    ) {}
}
