package br.com.thales.easyracha.dto;

import br.com.thales.easyracha.model.PlayerType;
import br.com.thales.easyracha.model.Role;

public record UserProfileResponse(
        Long id,
        String name,
        String email,
        Role role,
        Long playerId,          // ID do jogador vinculado
        long matchesCount,      // quantidade de rachas confirmados
        String phone,           // telefone do jogador associado
        PlayerType playerType   // CASUAL (avulso) ou MONTHLY (mensalista)
) {}
