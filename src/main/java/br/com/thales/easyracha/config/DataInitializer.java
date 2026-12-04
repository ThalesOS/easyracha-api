package br.com.thales.easyracha.config;

import br.com.thales.easyracha.model.*;
import br.com.thales.easyracha.repository.AttendanceRepository;
import br.com.thales.easyracha.repository.MatchRepository;
import br.com.thales.easyracha.repository.PlayerRepository;
import br.com.thales.easyracha.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PlayerRepository playerRepository;
    private final MatchRepository matchRepository;
    private final AttendanceRepository attendanceRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0 || matchRepository.count() > 0) {
            return;
        }

        // Jogadores
        Player pThales = playerRepository.save(new Player(null, "Thales Oliveira", "(83) 99900-1122", PlayerType.MONTHLY));
        Player pCarlos = playerRepository.save(new Player(null, "Carlos Silva", "(83) 99911-2233", PlayerType.CASUAL));
        Player pBruno = playerRepository.save(new Player(null, "Bruno Costa", "(83) 99922-3344", PlayerType.CASUAL));
        Player pPedro = playerRepository.save(new Player(null, "Pedro Santos", "(83) 99933-4455", PlayerType.MONTHLY));
        Player pLucas = playerRepository.save(new Player(null, "Lucas Mendes", "(83) 99944-5566", PlayerType.CASUAL));
        Player pRafael = playerRepository.save(new Player(null, "Rafael Lima", "(83) 99955-6677", PlayerType.CASUAL));

        String encodedPass = passwordEncoder.encode("123456");

        userRepository.save(new User(null, "Thales Oliveira", "thales@easyracha.com", encodedPass, Role.ADMIN, pThales));
        userRepository.save(new User(null, "Carlos Silva", "carlos@easyracha.com", encodedPass, Role.PLAYER, pCarlos));
        userRepository.save(new User(null, "Bruno Costa", "bruno@easyracha.com", encodedPass, Role.PLAYER, pBruno));
        userRepository.save(new User(null, "Pedro Santos", "pedro@easyracha.com", encodedPass, Role.PLAYER, pPedro));
        userRepository.save(new User(null, "Lucas Mendes", "lucas@easyracha.com", encodedPass, Role.PLAYER, pLucas));
        userRepository.save(new User(null, "Rafael Lima", "rafael@easyracha.com", encodedPass, Role.PLAYER, pRafael));

        // Partida 1 (Aberta)
        Match m1 = new Match();
        m1.setLocation("Arena Society Campina");
        m1.setSport("Futebol Society");
        m1.setDateTime(LocalDateTime.now().plusDays(2).withHour(20).withMinute(0).withSecond(0).withNano(0));
        m1.setCourtCost(new BigDecimal("280.00"));
        m1.setMaxPlayers(14);
        m1.setPixKey("thales@easyracha.com");
        m1.setFinished(false);
        m1.setCreatorName("Thales Oliveira");
        m1 = matchRepository.save(m1);

        attendanceRepository.save(new Attendance(null, pThales, m1, true, true));
        attendanceRepository.save(new Attendance(null, pCarlos, m1, true, true));
        attendanceRepository.save(new Attendance(null, pBruno, m1, true, true));
        attendanceRepository.save(new Attendance(null, pPedro, m1, true, true));
        attendanceRepository.save(new Attendance(null, pLucas, m1, true, false));

        // Partida 2 (Aberta)
        Match m2 = new Match();
        m2.setLocation("Quadra Gol de Placa");
        m2.setSport("Futsal");
        m2.setDateTime(LocalDateTime.now().plusDays(5).withHour(19).withMinute(30).withSecond(0).withNano(0));
        m2.setCourtCost(new BigDecimal("200.00"));
        m2.setMaxPlayers(10);
        m2.setPixKey("(83) 99900-1122");
        m2.setFinished(false);
        m2.setCreatorName("Thales Oliveira");
        m2 = matchRepository.save(m2);

        attendanceRepository.save(new Attendance(null, pCarlos, m2, true, false));
        attendanceRepository.save(new Attendance(null, pRafael, m2, true, true));

        // Partida 3 (Encerrada - histórico e analytics)
        Match m3 = new Match();
        m3.setLocation("Arena Bela Vista");
        m3.setSport("Futebol Society");
        m3.setDateTime(LocalDateTime.now().minusDays(3).withHour(21).withMinute(0).withSecond(0).withNano(0));
        m3.setCourtCost(new BigDecimal("240.00"));
        m3.setMaxPlayers(12);
        m3.setPixKey("thales@easyracha.com");
        m3.setFinished(true);
        m3.setCreatorName("Thales Oliveira");
        m3 = matchRepository.save(m3);

        attendanceRepository.save(new Attendance(null, pThales, m3, true, true));
        attendanceRepository.save(new Attendance(null, pCarlos, m3, true, true));
        attendanceRepository.save(new Attendance(null, pBruno, m3, true, true));
        attendanceRepository.save(new Attendance(null, pLucas, m3, true, true));
    }
}
