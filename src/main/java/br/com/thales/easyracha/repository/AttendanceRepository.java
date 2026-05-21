package br.com.thales.easyracha.repository;

import br.com.thales.easyracha.model.Attendance;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {

    long countByMatchIdAndConfirmedTrue(Long matchId);

    boolean existsByPlayerIdAndMatchId(Long playerId, Long matchId);

    List<Attendance> findByMatchId(Long matchId);

    Optional<Attendance> findByPlayerIdAndMatchId(Long playerId, Long matchId);

    // Conta quantas partidas um jogador está inscrito
    long countByPlayerIdAndConfirmedTrue(Long playerId);

    // Lista partidas de um jogador
    List<Attendance> findByPlayerIdAndConfirmedTrue(Long playerId);
}
