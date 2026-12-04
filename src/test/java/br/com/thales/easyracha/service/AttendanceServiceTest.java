package br.com.thales.easyracha.service;

import br.com.thales.easyracha.exception.BusinessRuleException;
import br.com.thales.easyracha.model.Attendance;
import br.com.thales.easyracha.model.Match;
import br.com.thales.easyracha.model.Player;
import br.com.thales.easyracha.model.PlayerType;
import br.com.thales.easyracha.repository.AttendanceRepository;
import br.com.thales.easyracha.repository.MatchRepository;
import br.com.thales.easyracha.repository.PlayerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AttendanceServiceTest {

    @Mock
    private AttendanceRepository attendanceRepository;

    @Mock
    private MatchRepository matchRepository;

    @Mock
    private PlayerRepository playerRepository;

    @InjectMocks
    private AttendanceService attendanceService;

    private Player player;
    private Match match;

    @BeforeEach
    void setUp() {
        player = new Player(1L, "João Silva", "Não informado", PlayerType.CASUAL);
        match = new Match();
        match.setId(10L);
        match.setLocation("Arena Sul");
        match.setDateTime(LocalDateTime.now().plusDays(1));
        match.setCourtCost(new BigDecimal("200.00"));
        match.setMaxPlayers(10);
        match.setFinished(false);
    }

    @Test
    @DisplayName("Deve confirmar presença com sucesso e atualizar telefone do jogador")
    void shouldCheckInSuccessfullyAndUpdatePhone() {
        when(playerRepository.findById(1L)).thenReturn(Optional.of(player));
        when(matchRepository.findById(10L)).thenReturn(Optional.of(match));
        when(attendanceRepository.existsByPlayerIdAndMatchId(1L, 10L)).thenReturn(false);
        when(attendanceRepository.countByMatchIdAndConfirmedTrue(10L)).thenReturn(3L);
        when(attendanceRepository.save(any(Attendance.class))).thenAnswer(inv -> {
            Attendance a = inv.getArgument(0);
            a.setId(50L);
            return a;
        });

        Attendance saved = attendanceService.checkIn(1L, 10L, "(83) 98888-7777");

        assertTrue(saved.getConfirmed());
        assertFalse(saved.getPaid());
        assertEquals("(83) 98888-7777", player.getPhone());
        verify(playerRepository).save(player);
    }

    @Test
    @DisplayName("Deve bloquear check-in duplicado na mesma partida")
    void shouldRejectDuplicateCheckIn() {
        when(playerRepository.findById(1L)).thenReturn(Optional.of(player));
        when(matchRepository.findById(10L)).thenReturn(Optional.of(match));
        when(attendanceRepository.existsByPlayerIdAndMatchId(1L, 10L)).thenReturn(true);

        assertThrows(BusinessRuleException.class, () -> attendanceService.checkIn(1L, 10L, null));
    }

    @Test
    @DisplayName("Deve bloquear check-in quando partida atingir lotação máxima")
    void shouldRejectCheckInWhenMatchIsFull() {
        when(playerRepository.findById(1L)).thenReturn(Optional.of(player));
        when(matchRepository.findById(10L)).thenReturn(Optional.of(match));
        when(attendanceRepository.existsByPlayerIdAndMatchId(1L, 10L)).thenReturn(false);
        when(attendanceRepository.countByMatchIdAndConfirmedTrue(10L)).thenReturn(10L);

        assertThrows(BusinessRuleException.class, () -> attendanceService.checkIn(1L, 10L, null));
    }

    @Test
    @DisplayName("Deve bloquear check-in em partida encerrada")
    void shouldRejectCheckInOnFinishedMatch() {
        match.setFinished(true);
        when(playerRepository.findById(1L)).thenReturn(Optional.of(player));
        when(matchRepository.findById(10L)).thenReturn(Optional.of(match));

        assertThrows(BusinessRuleException.class, () -> attendanceService.checkIn(1L, 10L, null));
    }

    @Test
    @DisplayName("Deve alternar status de pagamento da presença")
    void shouldTogglePaymentStatus() {
        Attendance attendance = new Attendance(50L, player, match, true, false);
        when(attendanceRepository.findById(50L)).thenReturn(Optional.of(attendance));
        when(attendanceRepository.save(any(Attendance.class))).thenAnswer(inv -> inv.getArgument(0));

        Attendance updated = attendanceService.togglePayment(50L, true);

        assertTrue(updated.getPaid());
    }
}
