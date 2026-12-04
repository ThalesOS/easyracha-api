package br.com.thales.easyracha.controller;

import br.com.thales.easyracha.dto.AnalyticsResponse;
import br.com.thales.easyracha.dto.RateioResponse;
import br.com.thales.easyracha.dto.TeamDrawResponse;
import br.com.thales.easyracha.model.Match;
import br.com.thales.easyracha.model.User;
import br.com.thales.easyracha.service.MatchService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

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

    @GetMapping("/analytics")
    public ResponseEntity<AnalyticsResponse> getAnalytics() {
        return ResponseEntity.ok(matchService.getAnalytics());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Match> findById(@PathVariable Long id) {
        return ResponseEntity.ok(matchService.findById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Match> update(@PathVariable Long id, @Valid @RequestBody Match match) {
        return ResponseEntity.ok(matchService.update(id, match));
    }

    @PatchMapping("/{id}/finish")
    public ResponseEntity<Match> setFinished(@PathVariable Long id,
                                             @RequestParam(defaultValue = "true") boolean finished) {
        return ResponseEntity.ok(matchService.setFinished(id, finished));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        matchService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/rateio")
    public ResponseEntity<RateioResponse> getRateio(@PathVariable Long id,
                                                    @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(matchService.calculateRateioDetails(id, currentUser));
    }

    @GetMapping("/{id}/teams")
    public ResponseEntity<TeamDrawResponse> drawTeams(@PathVariable Long id) {
        return ResponseEntity.ok(matchService.drawTeams(id));
    }
}
