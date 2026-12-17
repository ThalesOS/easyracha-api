package br.com.thales.easyracha.service;

import br.com.thales.easyracha.dto.AnalyticsResponse;
import br.com.thales.easyracha.dto.MatchResponse;
import br.com.thales.easyracha.dto.MatchResponse.AttendanceSummary;
import br.com.thales.easyracha.dto.MatchResponse.PlayerSummary;
import br.com.thales.easyracha.dto.RateioResponse;
import br.com.thales.easyracha.dto.RateioResponse.ParticipantSummary;
import br.com.thales.easyracha.dto.TeamDrawResponse;
import br.com.thales.easyracha.dto.TeamDrawResponse.TeamPlayer;
import br.com.thales.easyracha.exception.BusinessRuleException;
import br.com.thales.easyracha.exception.ResourceNotFoundException;
import br.com.thales.easyracha.model.*;
import br.com.thales.easyracha.repository.AttendanceRepository;
import br.com.thales.easyracha.repository.MatchRepository;
import br.com.thales.easyracha.repository.PlayerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class MatchService {

    private final MatchRepository matchRepository;
    private final AttendanceRepository attendanceRepository;
    private final PlayerRepository playerRepository;

    public MatchService(MatchRepository matchRepository,
                        AttendanceRepository attendanceRepository,
                        PlayerRepository playerRepository) {
        this.matchRepository = matchRepository;
        this.attendanceRepository = attendanceRepository;
        this.playerRepository = playerRepository;
    }

    public Match create(Match match) {
        if (match.getSport() == null || match.getSport().isBlank()) {
            match.setSport("Futebol Society");
        }
        if (match.getFinished() == null) {
            match.setFinished(false);
        }
        return matchRepository.save(match);
    }

    @Transactional(readOnly = true)
    public List<Match> listAll() {
        List<Match> matches = matchRepository.findAll();
        matches.sort(Comparator.comparing(Match::getDateTime));
        return matches;
    }

    @Transactional(readOnly = true)
    public List<MatchResponse> listAllResponses(User currentUser) {
        return listAll().stream()
                .map(match -> toMatchResponse(match, currentUser))
                .toList();
    }

    @Transactional(readOnly = true)
    public MatchResponse findResponseById(Long id, User currentUser) {
        return toMatchResponse(findById(id), currentUser);
    }

    @Transactional(readOnly = true)
    public MatchResponse toMatchResponse(Match match, User currentUser) {
        List<Attendance> attendances = attendanceRepository.findByMatchId(match.getId());
        List<AttendanceSummary> summaries = attendances.stream()
                .map(a -> toAttendanceSummary(a, currentUser))
                .toList();

        long confirmedCount = summaries.stream()
                .filter(AttendanceSummary::confirmed)
                .count();

        return new MatchResponse(
                match.getId(),
                match.getLocation(),
                match.getSport(),
                match.getDateTime(),
                match.getCourtCost(),
                match.getMaxPlayers(),
                match.getPixKey(),
                Boolean.TRUE.equals(match.getFinished()),
                match.getCreatorName(),
                confirmedCount,
                summaries
        );
    }

    public AttendanceSummary toAttendanceSummary(Attendance attendance, User currentUser) {
        Player player = attendance.getPlayer();
        PlayerSummary playerSummary = player == null
                ? null
                : new PlayerSummary(
                        player.getId(),
                        player.getName(),
                        resolveVisiblePhone(player, currentUser),
                        player.getType()
                );

        return new AttendanceSummary(
                attendance.getId(),
                Boolean.TRUE.equals(attendance.getConfirmed()),
                Boolean.TRUE.equals(attendance.getPaid()),
                playerSummary
        );
    }

    @Transactional(readOnly = true)
    public Match findById(Long id) {
        return matchRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Partida não encontrada com o ID: " + id));
    }

    public Match update(Long id, Match updated) {
        Match existing = findById(id);
        existing.setLocation(updated.getLocation());
        if (updated.getSport() != null && !updated.getSport().isBlank()) {
            existing.setSport(updated.getSport());
        }
        existing.setDateTime(updated.getDateTime());
        existing.setCourtCost(updated.getCourtCost());
        existing.setMaxPlayers(updated.getMaxPlayers());
        existing.setPixKey(updated.getPixKey());
        if (updated.getFinished() != null) {
            existing.setFinished(updated.getFinished());
        }
        return matchRepository.save(existing);
    }

    public Match setFinished(Long id, boolean finished) {
        Match existing = findById(id);
        existing.setFinished(finished);
        return matchRepository.save(existing);
    }

    public void delete(Long id) {
        findById(id);
        matchRepository.deleteById(id);
    }

    /**
     * Calcula o valor unitário do rateio por jogador CASUAL (avulso) confirmado.
     * Jogadores MONTHLY (mensalistas) são isentos do rateio avulso.
     */
    @Transactional(readOnly = true)
    public BigDecimal calculateRateio(Long matchId) {
        return calculateRateioDetails(matchId, null).costPerPerson();
    }

    @Transactional(readOnly = true)
    public RateioResponse calculateRateioDetails(Long matchId, User currentUser) {
        Match match = findById(matchId);
        List<Attendance> confirmedAttendances = attendanceRepository.findByMatchId(matchId).stream()
                .filter(a -> Boolean.TRUE.equals(a.getConfirmed()))
                .toList();

        long confirmedCount = confirmedAttendances.size();
        long casualCount = confirmedAttendances.stream()
                .filter(a -> a.getPlayer().getType() == PlayerType.CASUAL)
                .count();
        long monthlyCount = confirmedCount - casualCount;

        BigDecimal courtCost = match.getCourtCost() != null ? match.getCourtCost() : BigDecimal.ZERO;

        BigDecimal costPerPerson = casualCount > 0
                ? courtCost.divide(BigDecimal.valueOf(casualCount), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        int maxPlayers = match.getMaxPlayers() != null ? match.getMaxPlayers() : 0;
        BigDecimal estimatedCostPerSlot = maxPlayers > 0
                ? courtCost.divide(BigDecimal.valueOf(maxPlayers), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        long paidCasualCount = confirmedAttendances.stream()
                .filter(a -> a.getPlayer().getType() == PlayerType.CASUAL && Boolean.TRUE.equals(a.getPaid()))
                .count();

        BigDecimal collected;
        if (casualCount > 0 && paidCasualCount == casualCount) {
            collected = courtCost;
        } else {
            collected = costPerPerson.multiply(BigDecimal.valueOf(paidCasualCount)).min(courtCost);
        }

        BigDecimal remainingAmount = courtCost.subtract(collected).max(BigDecimal.ZERO);

        boolean isAdmin = currentUser != null && currentUser.getRole() == Role.ADMIN;

        BigDecimal visibleCollected = isAdmin ? collected : BigDecimal.ZERO;
        BigDecimal visibleRemaining = isAdmin ? remainingAmount : BigDecimal.ZERO;

        List<ParticipantSummary> confirmedSummaries = confirmedAttendances.stream()
                .map(a -> {
                    boolean isSelf = currentUser != null
                            && currentUser.getPlayer() != null
                            && Objects.equals(currentUser.getPlayer().getId(), a.getPlayer().getId());
                    boolean visiblePaid = (isAdmin || isSelf) && Boolean.TRUE.equals(a.getPaid());
                    return toParticipantSummary(a.getId(), a.getPlayer(), visiblePaid, currentUser);
                })
                .toList();

        List<ParticipantSummary> pendingSummaries = List.of();
        if (isAdmin) {
            Set<Long> confirmedPlayerIds = confirmedAttendances.stream()
                    .map(a -> a.getPlayer().getId())
                    .collect(Collectors.toSet());

            pendingSummaries = playerRepository.findAll().stream()
                    .filter(p -> !confirmedPlayerIds.contains(p.getId()))
                    .map(p -> toParticipantSummary(null, p, false, currentUser))
                    .toList();
        }

        int openSlots = Math.max(0, maxPlayers - (int) confirmedCount);

        return new RateioResponse(
                match.getId(),
                match.getLocation(),
                match.getPixKey(),
                Boolean.TRUE.equals(match.getFinished()),
                courtCost,
                visibleCollected,
                visibleRemaining,
                costPerPerson,
                estimatedCostPerSlot,
                confirmedCount,
                casualCount,
                monthlyCount,
                maxPlayers,
                openSlots,
                confirmedSummaries,
                pendingSummaries
        );
    }

    @Transactional(readOnly = true)
    public TeamDrawResponse drawTeams(Long matchId) {
        Match match = findById(matchId);
        List<Player> confirmedPlayers = new ArrayList<>(
                attendanceRepository.findByMatchId(matchId).stream()
                        .filter(a -> Boolean.TRUE.equals(a.getConfirmed()))
                        .map(Attendance::getPlayer)
                        .toList()
        );

        if (confirmedPlayers.size() < 2) {
            throw new BusinessRuleException("É necessário ter pelo menos 2 jogadores confirmados para sortear os times.");
        }

        Collections.shuffle(confirmedPlayers);

        List<TeamPlayer> teamA = new ArrayList<>();
        List<TeamPlayer> teamB = new ArrayList<>();

        for (int i = 0; i < confirmedPlayers.size(); i++) {
            Player p = confirmedPlayers.get(i);
            TeamPlayer tp = new TeamPlayer(p.getId(), p.getName(), p.getType());
            if (i % 2 == 0) {
                teamA.add(tp);
            } else {
                teamB.add(tp);
            }
        }

        return new TeamDrawResponse(match.getId(), match.getLocation(), confirmedPlayers.size(), teamA, teamB);
    }

    @Transactional(readOnly = true)
    public AnalyticsResponse getAnalytics() {
        List<Match> matches = matchRepository.findAll();
        long totalMatches = matches.size();
        long finishedMatches = matches.stream().filter(m -> Boolean.TRUE.equals(m.getFinished())).count();
        long openMatches = totalMatches - finishedMatches;

        long totalConfirmed = 0;
        BigDecimal totalCost = BigDecimal.ZERO;
        BigDecimal totalCollected = BigDecimal.ZERO;

        User systemAdmin = new User();
        systemAdmin.setRole(Role.ADMIN);

        for (Match match : matches) {
            RateioResponse rateio = calculateRateioDetails(match.getId(), systemAdmin);
            totalConfirmed += rateio.confirmedCount();
            totalCost = totalCost.add(rateio.courtCost());
            totalCollected = totalCollected.add(rateio.collected());
        }

        return new AnalyticsResponse(
                totalMatches,
                openMatches,
                finishedMatches,
                totalConfirmed,
                playerRepository.count(),
                totalCost,
                totalCollected
        );
    }

    private ParticipantSummary toParticipantSummary(Long attendanceId, Player player, boolean paid, User currentUser) {
        return new ParticipantSummary(
                attendanceId,
                player.getId(),
                player.getName(),
                resolveVisiblePhone(player, currentUser),
                player.getType(),
                paid
        );
    }

    public String resolveVisiblePhone(Player player, User currentUser) {
        String phone = player.getPhone();
        if (phone == null || phone.isBlank() || "Não informado".equalsIgnoreCase(phone)) {
            return "Não informado";
        }
        boolean isAdmin = currentUser != null && currentUser.getRole() == Role.ADMIN;
        boolean isSelf = currentUser != null
                && currentUser.getPlayer() != null
                && Objects.equals(currentUser.getPlayer().getId(), player.getId());

        if (isAdmin || isSelf) {
            return phone;
        }
        String digits = phone.replaceAll("\\D", "");
        if (digits.length() >= 4) {
            return "(**) *****-" + digits.substring(digits.length() - 4);
        }
        return "Privado";
    }
}
