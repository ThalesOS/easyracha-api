package br.com.thales.easyracha.controller;

import br.com.thales.easyracha.model.Attendance;
import br.com.thales.easyracha.model.Role;
import br.com.thales.easyracha.model.User;
import br.com.thales.easyracha.service.AttendanceService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/attendances")
@CrossOrigin(origins = "*")
public class AttendanceController {

    private final AttendanceService attendanceService;

    public AttendanceController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    /**
     * Confirma presença de um jogador em uma partida.
     * Qualquer usuário autenticado pode fazer check-in.
     * Jogadores comuns só podem confirmar presença para si mesmos.
     * POST /api/attendances/{playerId}/{matchId}
     */
    @PostMapping("/{playerId}/{matchId}")
    public ResponseEntity<?> checkIn(
            @PathVariable Long playerId, 
            @PathVariable Long matchId,
            @RequestParam(required = false) String phone,
            @AuthenticationPrincipal User currentUser) {
        // Regra de segurança: se o usuário não for ADMIN e estiver tentando se inscrever usando o playerId de outro jogador
        if (currentUser.getRole() != Role.ADMIN) {
            if (currentUser.getPlayer() == null || !currentUser.getPlayer().getId().equals(playerId)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body("Acesso negado: Você só pode confirmar presença para si mesmo.");
            }
        }
        return ResponseEntity.ok(attendanceService.checkIn(playerId, matchId, phone));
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

        // Regra de segurança: se o usuário não for ADMIN e tentar cancelar a presença de outro jogador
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
    public ResponseEntity<Attendance> updatePayment(
            @PathVariable Long attendanceId,
            @RequestParam(defaultValue = "true") boolean paid) {
        return ResponseEntity.ok(attendanceService.togglePayment(attendanceId, paid));
    }

    /**
     * Lista todas as presenças de uma partida.
     * GET /api/attendances/match/{matchId}
     */
    @GetMapping("/match/{matchId}")
    public ResponseEntity<List<Attendance>> listByMatch(@PathVariable Long matchId) {
        return ResponseEntity.ok(attendanceService.listByMatch(matchId));
    }
}
