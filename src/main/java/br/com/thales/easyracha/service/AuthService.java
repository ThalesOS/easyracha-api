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
    private final PlayerRepository playerRepository;

    public record AuthSession(String token, AuthResponse response) {}

    /**
     * Registra um novo usuário no sistema e cria automaticamente um jogador associado.
     */
    public AuthSession register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new BusinessRuleException("E-mail já cadastrado: " + request.email());
        }

        Player player = new Player();
        player.setName(request.name());
        player.setPhone("Não informado");
        player.setType(request.playerType() != null ? request.playerType() : PlayerType.CASUAL);
        player = playerRepository.save(player);

        User user = new User();
        user.setName(request.name());
        user.setEmail(request.email());
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole(request.role());
        user.setPlayer(player);

        userRepository.save(user);

        String token = jwtService.generateToken(user);
        return new AuthSession(token, new AuthResponse(user.getName(), user.getEmail(), user.getRole()));
    }

    /**
     * Realiza a autenticação (login) e gera o token JWT.
     */
    public AuthSession login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.password())
        );

        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new RuntimeException("Usuário não encontrado."));

        String token = jwtService.generateToken(user);
        return new AuthSession(token, new AuthResponse(user.getName(), user.getEmail(), user.getRole()));
    }

    /**
     * Garante que o usuário autenticado possua um Player vinculado e retorna-o.
     */
    public Player ensurePlayerLinked(User user) {
        if (user.getPlayer() != null) {
            return user.getPlayer();
        }
        Player player = new Player();
        player.setName(user.getName());
        player.setPhone("Não informado");
        player.setType(PlayerType.CASUAL);
        player = playerRepository.save(player);

        user.setPlayer(player);
        userRepository.save(user);
        return player;
    }

    /**
     * Retorna o perfil do usuário logado.
     */
    public UserProfileResponse getProfile(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Usuário não encontrado."));

        Player player = ensurePlayerLinked(user);
        Long playerId = player.getId();
        long matchesCount = attendanceRepository.countByPlayerIdAndConfirmedTrue(playerId);

        return new UserProfileResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole(),
                playerId,
                matchesCount,
                player.getPhone(),
                player.getType()
        );
    }
}
