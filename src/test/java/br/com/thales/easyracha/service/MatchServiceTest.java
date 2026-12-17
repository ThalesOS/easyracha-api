package br.com.thales.easyracha.service;

import br.com.thales.easyracha.dto.RateioResponse;
import br.com.thales.easyracha.dto.TeamDrawResponse;
import br.com.thales.easyracha.exception.BusinessRuleException;
import br.com.thales.easyracha.exception.ResourceNotFoundException;
import br.com.thales.easyracha.model.*;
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
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MatchServiceTest {

    @Mock
    private MatchRepository matchRepository;

    @Mock
    private AttendanceRepository attendanceRepository;

    @Mock
    private PlayerRepository playerRepository;

    @InjectMocks
    private MatchService matchService;

    private Match sampleMatch;

    @BeforeEach
    void setUp() {
        sampleMatch = new Match();
        sampleMatch.setId(1L);
        sampleMatch.setLocation("Arena Society Central");
        sampleMatch.setSport("Futebol Society");
        sampleMatch.setDateTime(LocalDateTime.now().plusDays(2));
        sampleMatch.setCourtCost(new BigDecimal("300.00"));
        sampleMatch.setMaxPlayers(14);
        sampleMatch.setPixKey("thales@easyracha.com");
        sampleMatch.setFinished(false);
    }

    @Test
    @DisplayName("Deve calcular rateio apenas entre jogadores CASUAL confirmados, isentando MONTHLY")
    void shouldCalculateRateioOnlyAmongConfirmedCasualPlayers() {
        Player casual1 = new Player(1L, "Carlos Silva", "(83) 99999-1111", PlayerType.CASUAL);
        Player casual2 = new Player(2L, "Bruno Costa", "(83) 99999-2222", PlayerType.CASUAL);
        Player monthly = new Player(3L, "Pedro Mensal", "(83) 99999-3333", PlayerType.MONTHLY);
        Player pendingPlayer = new Player(4L, "Lucas Pendente", "(83) 99999-4444", PlayerType.CASUAL);

        Attendance a1 = new Attendance(10L, casual1, sampleMatch, true, true);
        Attendance a2 = new Attendance(11L, casual2, sampleMatch, true, false);
        Attendance a3 = new Attendance(12L, monthly, sampleMatch, true, false);

        when(matchRepository.findById(1L)).thenReturn(Optional.of(sampleMatch));
        when(attendanceRepository.findByMatchId(1L)).thenReturn(List.of(a1, a2, a3));
        when(playerRepository.findAll()).thenReturn(List.of(casual1, casual2, monthly, pendingPlayer));

        User admin = new User(1L, "Admin", "admin@test.com", "pass", Role.ADMIN, null);
        RateioResponse response = matchService.calculateRateioDetails(1L, admin);

        assertEquals(new BigDecimal("150.00"), response.costPerPerson());
        assertEquals(new BigDecimal("150.00"), response.collected());
        assertEquals(new BigDecimal("150.00"), response.remainingAmount());
        assertEquals(3L, response.confirmedCount());
        assertEquals(2L, response.casualCount());
        assertEquals(1L, response.monthlyCount());
        assertEquals(1, response.pending().size());
        assertEquals("Lucas Pendente", response.pending().get(0).name());
        assertEquals("(83) 99999-1111", response.confirmed().get(0).phone());

        // Jogador comum não vê arrecadação, pendentes nem telefone completo de terceiros
        User playerUser = new User(2L, "Bruno", "bruno@test.com", "pass", Role.PLAYER, casual2);
        RateioResponse playerView = matchService.calculateRateioDetails(1L, playerUser);
        assertEquals(BigDecimal.ZERO, playerView.collected());
        assertTrue(playerView.pending().isEmpty());
        assertEquals("(**) *****-1111", playerView.confirmed().get(0).phone());
    }

    @Test
    @DisplayName("Deve exibir telefone completo para ADMIN na consulta de rateio")
    void shouldExposeFullPhoneForAdmin() {
        Player casual = new Player(1L, "Carlos Silva", "(83) 99999-1111", PlayerType.CASUAL);
        Attendance a1 = new Attendance(10L, casual, sampleMatch, true, false);
        User admin = new User(1L, "Admin", "admin@test.com", "pass", Role.ADMIN, null);

        when(matchRepository.findById(1L)).thenReturn(Optional.of(sampleMatch));
        when(attendanceRepository.findByMatchId(1L)).thenReturn(List.of(a1));
        when(playerRepository.findAll()).thenReturn(List.of(casual));

        RateioResponse response = matchService.calculateRateioDetails(1L, admin);

        assertEquals("(83) 99999-1111", response.confirmed().get(0).phone());
    }

    @Test
    @DisplayName("Deve retornar valor zero de rateio quando ainda não há jogadores CASUAL confirmados")
    void shouldReturnZeroCostPerPersonWhenNoCasualConfirmed() {
        when(matchRepository.findById(1L)).thenReturn(Optional.of(sampleMatch));
        when(attendanceRepository.findByMatchId(1L)).thenReturn(List.of());

        RateioResponse response = matchService.calculateRateioDetails(1L, null);

        assertEquals(BigDecimal.ZERO, response.costPerPerson());
        assertEquals(new BigDecimal("21.43"), response.estimatedCostPerSlot());
    }

    @Test
    @DisplayName("Deve sortear dois times equilibrados quando houver pelo menos 2 confirmados")
    void shouldDrawBalancedTeams() {
        Player p1 = new Player(1L, "Jogador 1", "1", PlayerType.CASUAL);
        Player p2 = new Player(2L, "Jogador 2", "2", PlayerType.CASUAL);
        Player p3 = new Player(3L, "Jogador 3", "3", PlayerType.MONTHLY);

        when(matchRepository.findById(1L)).thenReturn(Optional.of(sampleMatch));
        when(attendanceRepository.findByMatchId(1L)).thenReturn(List.of(
                new Attendance(1L, p1, sampleMatch, true, false),
                new Attendance(2L, p2, sampleMatch, true, false),
                new Attendance(3L, p3, sampleMatch, true, false)
        ));

        TeamDrawResponse draw = matchService.drawTeams(1L);

        assertEquals(3, draw.totalConfirmed());
        assertEquals(2, draw.teamA().size());
        assertEquals(1, draw.teamB().size());
    }

    @Test
    @DisplayName("Deve lançar BusinessRuleException ao tentar sortear times com menos de 2 jogadores")
    void shouldThrowWhenDrawingTeamsWithFewerThanTwoPlayers() {
        when(matchRepository.findById(1L)).thenReturn(Optional.of(sampleMatch));
        when(attendanceRepository.findByMatchId(1L)).thenReturn(List.of());

        assertThrows(BusinessRuleException.class, () -> matchService.drawTeams(1L));
    }

    @Test
    @DisplayName("Deve lançar ResourceNotFoundException ao buscar partida inexistente")
    void shouldThrowWhenMatchNotFound() {
        when(matchRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> matchService.findById(99L));
    }
}
