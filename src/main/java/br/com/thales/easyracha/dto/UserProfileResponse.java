package br.com.thales.easyracha.dto;

import br.com.thales.easyracha.model.Role;

public record UserProfileResponse(
        Long id,
        String name,
        String email,
        Role role,
        Long playerId,          // null se nunca fez check-in
        long matchesCount,      // quantidade de rachas confirmados
        String phone            // telefone do jogador associado
) {}
