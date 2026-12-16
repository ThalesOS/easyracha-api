package br.com.thales.easyracha.controller;

import br.com.thales.easyracha.exception.ResourceNotFoundException;
import br.com.thales.easyracha.model.Player;
import br.com.thales.easyracha.model.Role;
import br.com.thales.easyracha.model.User;
import br.com.thales.easyracha.service.PlayerService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Objects;

@RestController
@RequestMapping("/api/players")
public class PlayerController {

    private final PlayerService playerService;

    public PlayerController(PlayerService playerService) {
        this.playerService = playerService;
    }

    @PostMapping
    public ResponseEntity<Player> create(@Valid @RequestBody Player player) {
        return ResponseEntity.status(HttpStatus.CREATED).body(playerService.savePlayer(player));
    }

    @GetMapping
    public ResponseEntity<List<Player>> listAll() {
        return ResponseEntity.ok(playerService.listAllPlayers());
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> findById(@PathVariable Long id, @AuthenticationPrincipal User currentUser) {
        boolean isAdmin = currentUser != null && currentUser.getRole() == Role.ADMIN;
        boolean isSelf = currentUser != null && currentUser.getPlayer() != null
                && Objects.equals(currentUser.getPlayer().getId(), id);

        if (!isAdmin && !isSelf) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("Acesso negado: você só pode consultar os dados do seu próprio jogador.");
        }

        Player player = playerService.findPlayerById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Jogador não encontrado com o ID: " + id));
        return ResponseEntity.ok(player);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Player> update(@PathVariable Long id, @Valid @RequestBody Player player) {
        Player existing = playerService.findPlayerById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Jogador não encontrado com o ID: " + id));

        existing.setName(player.getName());
        existing.setPhone(player.getPhone());
        existing.setType(player.getType());

        return ResponseEntity.ok(playerService.savePlayer(existing));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        playerService.findPlayerById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Jogador não encontrado com o ID: " + id));

        playerService.delPlayerById(id);
        return ResponseEntity.noContent().build();
    }
}
