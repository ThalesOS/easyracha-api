package br.com.thales.easyracha.controller;

import br.com.thales.easyracha.dto.AnalyticsResponse;
import br.com.thales.easyracha.dto.MatchResponse;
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
public class MatchController {

    private final MatchService matchService;

    public MatchController(MatchService matchService) {
        this.matchService = matchService;
    }

    @PostMapping
    public ResponseEntity<MatchResponse> create(@Valid @RequestBody Match match,
                                                @AuthenticationPrincipal User currentUser) {
        if (currentUser != null) {
            match.setCreatorName(currentUser.getName());
        } else {
            match.setCreatorName("Administrador");
        }
        Match created = matchService.create(match);
        return ResponseEntity.status(HttpStatus.CREATED).body(matchService.toMatchResponse(created, currentUser));
    }

    @GetMapping
    public ResponseEntity<List<MatchResponse>> listAll(@AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(matchService.listAllResponses(currentUser));
    }

    @GetMapping("/analytics")
    public ResponseEntity<AnalyticsResponse> getAnalytics() {
        return ResponseEntity.ok(matchService.getAnalytics());
    }

    @GetMapping("/{id}")
    public ResponseEntity<MatchResponse> findById(@PathVariable Long id,
                                                  @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(matchService.findResponseById(id, currentUser));
    }

    @PutMapping("/{id}")
    public ResponseEntity<MatchResponse> update(@PathVariable Long id,
                                                @Valid @RequestBody Match match,
                                                @AuthenticationPrincipal User currentUser) {
        Match updated = matchService.update(id, match);
        return ResponseEntity.ok(matchService.toMatchResponse(updated, currentUser));
    }

    @PatchMapping("/{id}/finish")
    public ResponseEntity<MatchResponse> setFinished(@PathVariable Long id,
                                                     @RequestParam(defaultValue = "true") boolean finished,
                                                     @AuthenticationPrincipal User currentUser) {
        Match updated = matchService.setFinished(id, finished);
        return ResponseEntity.ok(matchService.toMatchResponse(updated, currentUser));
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
