package br.com.thales.easyracha.controller;

import br.com.thales.easyracha.dto.CheckInRequest;
import br.com.thales.easyracha.dto.MatchResponse.AttendanceSummary;
import br.com.thales.easyracha.model.Attendance;
import br.com.thales.easyracha.model.Player;
import br.com.thales.easyracha.model.Role;
import br.com.thales.easyracha.model.User;
import br.com.thales.easyracha.service.AttendanceService;
import br.com.thales.easyracha.service.AuthService;
import br.com.thales.easyracha.service.MatchService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/attendances")
public class AttendanceController {

    private final AttendanceService attendanceService;
    private final AuthService authService;
    private final MatchService matchService;

    public AttendanceController(AttendanceService attendanceService,
                                AuthService authService,
                                MatchService matchService) {
        this.attendanceService = attendanceService;
        this.authService = authService;
        this.matchService = matchService;
    }

    /**
     * Confirma presença em uma partida via corpo JSON (sem PII na URL).
     * Para usuários não-ADMIN, o playerId é derivado exclusivamente do token JWT.
     * POST /api/attendances
     */
    @PostMapping
    public ResponseEntity<?> checkIn(
            @Valid @RequestBody CheckInRequest request,
            @AuthenticationPrincipal User currentUser) {
        Player ownPlayer = authService.ensurePlayerLinked(currentUser);
        Long effectivePlayerId = ownPlayer.getId();

        if (currentUser.getRole() != Role.ADMIN) {
            if (request.playerId() != null && !request.playerId().equals(ownPlayer.getId())) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body("Acesso negado: Você só pode confirmar presença para si mesmo.");
            }
        } else if (request.playerId() != null) {
            effectivePlayerId = request.playerId();
        }

        Attendance saved = attendanceService.checkIn(effectivePlayerId, request.matchId(), request.phone());
        return ResponseEntity.ok(matchService.toAttendanceSummary(saved, currentUser));
    }

    /**
     * Cancela presença pelo attendanceId.
     * Permitido para o próprio jogador dono da presença ou para qualquer ADMIN.
     * DELETE /api/attendances/{attendanceId}
     */
    @DeleteMapping("/{attendanceId}")
    public ResponseEntity<?> cancelCheckIn(
            @PathVariable Long attendanceId,
            @AuthenticationPrincipal User currentUser) {
        Attendance attendance = attendanceService.findById(attendanceId);

        if (currentUser.getRole() != Role.ADMIN) {
            if (currentUser.getPlayer() == null ||
                attendance.getPlayer() == null ||
                !attendance.getPlayer().getId().equals(currentUser.getPlayer().getId())) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body("Acesso negado: Você só pode cancelar sua própria presença.");
            }
        }

        attendanceService.cancelCheckIn(attendanceId);
        return ResponseEntity.noContent().build();
    }

    /**
     * Marca ou desmarca o pagamento de uma presença confirmada (apenas ADMIN).
     * PATCH /api/attendances/{attendanceId}/payment?paid=true
     */
    @PatchMapping("/{attendanceId}/payment")
    public ResponseEntity<AttendanceSummary> updatePayment(
            @PathVariable Long attendanceId,
            @RequestParam(defaultValue = "true") boolean paid,
            @AuthenticationPrincipal User currentUser) {
        Attendance updated = attendanceService.togglePayment(attendanceId, paid);
        return ResponseEntity.ok(matchService.toAttendanceSummary(updated, currentUser));
    }

    /**
     * Lista todas as presenças de uma partida com telefones devidamente mascarados.
     * GET /api/attendances/match/{matchId}
     */
    @GetMapping("/match/{matchId}")
    public ResponseEntity<List<AttendanceSummary>> listByMatch(
            @PathVariable Long matchId,
            @AuthenticationPrincipal User currentUser) {
        List<AttendanceSummary> result = attendanceService.listByMatch(matchId).stream()
                .map(a -> matchService.toAttendanceSummary(a, currentUser))
                .toList();
        return ResponseEntity.ok(result);
    }
}
