package br.com.thales.easyracha.controller;

import br.com.thales.easyracha.dto.AuthResponse;
import br.com.thales.easyracha.dto.LoginRequest;
import br.com.thales.easyracha.dto.RegisterRequest;
import br.com.thales.easyracha.dto.UserProfileResponse;
import br.com.thales.easyracha.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /**
     * Cadastro de novo usuário (admin ou jogador).
     * POST /api/auth/register
     */
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    /**
     * Login — retorna JWT.
     * POST /api/auth/login
     */
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    /**
     * Perfil do usuário logado — nome, email, role e qtd de rachas inscritos.
     * GET /api/auth/me
     * Requer: Authorization: Bearer <token>
     */
    @GetMapping("/me")
    public ResponseEntity<UserProfileResponse> me(Principal principal) {
        return ResponseEntity.ok(authService.getProfile(principal.getName()));
    }
}
