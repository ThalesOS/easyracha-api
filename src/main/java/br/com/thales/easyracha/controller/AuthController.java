package br.com.thales.easyracha.controller;

import br.com.thales.easyracha.dto.AuthResponse;
import br.com.thales.easyracha.dto.LoginRequest;
import br.com.thales.easyracha.dto.RegisterRequest;
import br.com.thales.easyracha.dto.UserProfileResponse;
import br.com.thales.easyracha.security.JwtAuthFilter;
import br.com.thales.easyracha.security.JwtService;
import br.com.thales.easyracha.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final JwtService jwtService;

    /**
     * Cadastro de novo usuário (admin ou jogador). Define o JWT em cookie HttpOnly.
     * POST /api/auth/register
     */
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request,
                                                 HttpServletRequest httpRequest,
                                                 HttpServletResponse httpResponse) {
        AuthService.AuthSession session = authService.register(request);
        setAuthCookie(httpRequest, httpResponse, session.token(), jwtService.getExpirationSeconds());
        return ResponseEntity.status(HttpStatus.CREATED).body(session.response());
    }

    /**
     * Login — define o JWT em cookie HttpOnly; Secure; SameSite=Strict.
     * POST /api/auth/login
     */
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request,
                                              HttpServletRequest httpRequest,
                                              HttpServletResponse httpResponse) {
        AuthService.AuthSession session = authService.login(request);
        setAuthCookie(httpRequest, httpResponse, session.token(), jwtService.getExpirationSeconds());
        return ResponseEntity.ok(session.response());
    }

    /**
     * Logout — invalida o cookie HttpOnly de sessão.
     * POST /api/auth/logout
     */
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        setAuthCookie(httpRequest, httpResponse, "", 0);
        return ResponseEntity.noContent().build();
    }

    /**
     * Perfil do usuário logado — nome, email, role e qtd de rachas inscritos.
     * GET /api/auth/me
     */
    @GetMapping("/me")
    public ResponseEntity<UserProfileResponse> me(Principal principal) {
        return ResponseEntity.ok(authService.getProfile(principal.getName()));
    }

    private void setAuthCookie(HttpServletRequest request, HttpServletResponse response, String token, long maxAgeSeconds) {
        ResponseCookie cookie = ResponseCookie.from(JwtAuthFilter.AUTH_COOKIE_NAME, token)
                .httpOnly(true)
                .secure(isSecureRequest(request))
                .path("/")
                .maxAge(maxAgeSeconds)
                .sameSite("Strict")
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private boolean isSecureRequest(HttpServletRequest request) {
        String forwardedProto = request.getHeader("X-Forwarded-Proto");
        return request.isSecure() || "https".equalsIgnoreCase(forwardedProto);
    }
}
