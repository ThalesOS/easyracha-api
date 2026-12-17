package br.com.thales.easyracha.dto;

import br.com.thales.easyracha.model.PlayerType;
import br.com.thales.easyracha.model.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotNull @Size(min = 3, max = 100) String name,
        @NotNull @Email String email,
        @NotNull @Size(min = 6) String password,
        @NotNull Role role,
        PlayerType playerType
) {}
