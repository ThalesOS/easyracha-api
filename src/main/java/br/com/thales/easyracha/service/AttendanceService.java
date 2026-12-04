package br.com.thales.easyracha.service;

import br.com.thales.easyracha.exception.BusinessRuleException;
import br.com.thales.easyracha.exception.ResourceNotFoundException;
import br.com.thales.easyracha.model.Attendance;
import br.com.thales.easyracha.repository.AttendanceRepository;
import br.com.thales.easyracha.repository.MatchRepository;
import br.com.thales.easyracha.repository.PlayerRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final MatchRepository matchRepository;
    private final PlayerRepository playerRepository;

    public AttendanceService(AttendanceRepository attendanceRepository,
                             MatchRepository matchRepository,
                             PlayerRepository playerRepository) {
        this.attendanceRepository = attendanceRepository;
        this.matchRepository = matchRepository;
        this.playerRepository = playerRepository;
    }

    public Attendance checkIn(Long playerId, Long matchId, String phone) {
        var player = playerRepository.findById(playerId)
                .orElseThrow(() -> new ResourceNotFoundException("Jogador não encontrado com o ID: " + playerId));
        var match = matchRepository.findById(matchId)
                .orElseThrow(() -> new ResourceNotFoundException("Partida não encontrada com o ID: " + matchId));

        if (Boolean.TRUE.equals(match.getFinished())) {
            throw new BusinessRuleException("Esta partida já foi encerrada.");
        }

        // Impede check-in duplicado
        if (attendanceRepository.existsByPlayerIdAndMatchId(playerId, matchId)) {
            throw new BusinessRuleException("Jogador já confirmou presença nesta partida.");
        }

        long currentAttendances = attendanceRepository.countByMatchIdAndConfirmedTrue(matchId);
        if (currentAttendances >= match.getMaxPlayers()) {
            throw new BusinessRuleException("A partida já atingiu o limite de " + match.getMaxPlayers() + " jogadores.");
        }

        // Se um telefone foi informado, atualiza o cadastro do jogador
        if (phone != null && !phone.trim().isEmpty()) {
            player.setPhone(phone.trim());
            playerRepository.save(player);
        }

        Attendance attendance = new Attendance();
        attendance.setPlayer(player);
        attendance.setMatch(match);
        attendance.setConfirmed(true);
        attendance.setPaid(false);

        return attendanceRepository.save(attendance);
    }

    public Attendance togglePayment(Long attendanceId, boolean paid) {
        Attendance attendance = findById(attendanceId);
        attendance.setPaid(paid);
        return attendanceRepository.save(attendance);
    }

    public Attendance findById(Long id) {
        return attendanceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Presença não encontrada com o ID: " + id));
    }

    public void cancelCheckIn(Long attendanceId) {
        Attendance attendance = attendanceRepository.findById(attendanceId)
                .orElseThrow(() -> new ResourceNotFoundException("Presença não encontrada com o ID: " + attendanceId));
        attendanceRepository.delete(attendance);
    }

    public List<Attendance> listByMatch(Long matchId) {
        return attendanceRepository.findByMatchId(matchId);
    }

    public long countMatchesByPlayer(Long playerId) {
        return attendanceRepository.countByPlayerIdAndConfirmedTrue(playerId);
    }

    public List<Attendance> listMatchesByPlayer(Long playerId) {
        return attendanceRepository.findByPlayerIdAndConfirmedTrue(playerId);
    }
}
