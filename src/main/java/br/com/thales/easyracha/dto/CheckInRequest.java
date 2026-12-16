package br.com.thales.easyracha.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CheckInRequest(
        @NotNull(message = "matchId é obrigatório")
        Long matchId,
        Long playerId,
        @Size(max = 30, message = "Telefone deve ter no máximo 30 caracteres")
        String phone
) {}
