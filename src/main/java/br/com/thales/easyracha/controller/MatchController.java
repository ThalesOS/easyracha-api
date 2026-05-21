package br.com.thales.easyracha.controller;

import br.com.thales.easyracha.model.Match;
import br.com.thales.easyracha.model.User;
import br.com.thales.easyracha.service.MatchService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/matches")
@CrossOrigin(origins = "*")
public class MatchController {

    private final MatchService matchService;

    public MatchController(MatchService matchService) {
        this.matchService = matchService;
    }

    @PostMapping
    public ResponseEntity<Match> create(@Valid @RequestBody Match match, @AuthenticationPrincipal User currentUser) {
        if (currentUser != null) {
            match.setCreatorName(currentUser.getName());
        } else {
            match.setCreatorName("Administrador");
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(matchService.create(match));
    }

    @GetMapping
    public ResponseEntity<List<Match>> listAll() {
        return ResponseEntity.ok(matchService.listAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Match> findById(@PathVariable Long id) {
        return ResponseEntity.ok(matchService.findById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Match> update(@PathVariable Long id, @Valid @RequestBody Match match) {
        return ResponseEntity.ok(matchService.update(id, match));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        matchService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/rateio")
    public ResponseEntity<BigDecimal> getRateio(@PathVariable Long id) {
        return ResponseEntity.ok(matchService.calculateRateio(id));
    }
}
