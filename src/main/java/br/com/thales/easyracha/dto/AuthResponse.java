package br.com.thales.easyracha.dto;

import br.com.thales.easyracha.model.Role;

public record AuthResponse(
        String token,
        String name,
        String email,
        Role role
) {}
