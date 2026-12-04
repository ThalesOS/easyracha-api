package br.com.thales.easyracha.service;

import br.com.thales.easyracha.dto.AuthResponse;
import br.com.thales.easyracha.dto.LoginRequest;
import br.com.thales.easyracha.dto.RegisterRequest;
import br.com.thales.easyracha.dto.UserProfileResponse;
import br.com.thales.easyracha.exception.BusinessRuleException;
import br.com.thales.easyracha.model.Player;
import br.com.thales.easyracha.model.PlayerType;
import br.com.thales.easyracha.model.User;
import br.com.thales.easyracha.repository.AttendanceRepository;
import br.com.thales.easyracha.repository.PlayerRepository;
import br.com.thales.easyracha.repository.UserRepository;
import br.com.thales.easyracha.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final AttendanceRepository attendanceRepository;
    private final PlayerRepository playerRepository; // Injeção do repositório de jogador

    /**
     * Registra um novo usuário no sistema e cria automaticamente um jogador associado.
     */
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new BusinessRuleException("E-mail já cadastrado: " + request.email());
        }

        // Criação automática do jogador vinculado a este usuário
        Player player = new Player();
        player.setName(request.name());
        player.setPhone("Não informado");
        player.setType(PlayerType.CASUAL); // Define como CASUAL por padrão
        player = playerRepository.save(player);

        // Criação do usuário propriamente dito
        User user = new User();
        user.setName(request.name());
        user.setEmail(request.email());
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole(request.role());
        user.setPlayer(player); // Vincula o jogador criado

        userRepository.save(user);

        String token = jwtService.generateToken(user);
        return new AuthResponse(token, user.getName(), user.getEmail(), user.getRole());
    }

    /**
     * Realiza a autenticação (login) e gera o token JWT.
     */
    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.password())
        );

        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new RuntimeException("Usuário não encontrado."));

        String token = jwtService.generateToken(user);
        return new AuthResponse(token, user.getName(), user.getEmail(), user.getRole());
    }

    /**
     * Retorna o perfil do usuário logado.
     * Caso o usuário seja antigo e não tenha um Player vinculado, o perfil é criado dinamicamente (Fallback).
     */
    public UserProfileResponse getProfile(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Usuário não encontrado."));

        // Mecanismo de Fallback para associar jogadores a contas que não possuem
        if (user.getPlayer() == null) {
            Player player = new Player();
            player.setName(user.getName());
            player.setPhone("Não informado");
            player.setType(PlayerType.CASUAL);
            player = playerRepository.save(player);

            user.setPlayer(player);
            userRepository.save(user);
        }

        Long playerId = user.getPlayer().getId();
        // Busca a quantidade de rachas nos quais este jogador está confirmado
        long matchesCount = attendanceRepository.countByPlayerIdAndConfirmedTrue(playerId);

        return new UserProfileResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole(),
                playerId,
                matchesCount,
                user.getPlayer().getPhone()
        );
    }
}
