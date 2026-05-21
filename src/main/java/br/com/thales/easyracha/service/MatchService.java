package br.com.thales.easyracha.service;

import br.com.thales.easyracha.model.Match;
import br.com.thales.easyracha.model.PlayerType;
import br.com.thales.easyracha.repository.MatchRepository;
import br.com.thales.easyracha.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class MatchService {

    private final MatchRepository matchRepository;

    public MatchService(MatchRepository matchRepository) {
        this.matchRepository = matchRepository;
    }

    public Match create(Match match) {
        return matchRepository.save(match);
    }

    public List<Match> listAll() {
        return matchRepository.findAll();
    }

    public Match findById(Long id) {
        return matchRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Partida não encontrada com o ID: " + id));
    }

    public Match update(Long id, Match updated) {
        Match existing = findById(id);
        existing.setLocation(updated.getLocation());
        existing.setDateTime(updated.getDateTime());
        existing.setCourtCost(updated.getCourtCost());
        existing.setMaxPlayers(updated.getMaxPlayers());
        return matchRepository.save(existing);
    }

    public void delete(Long id) {
        findById(id); // garante que existe antes de deletar
        matchRepository.deleteById(id);
    }

    /**
     * Calcula o valor do rateio por jogador CASUAL (avulso).
     * Jogadores MONTHLY (mensalistas) não pagam rateio.
     */
    public BigDecimal calculateRateio(Long matchId) {
        Match match = findById(matchId);

        if (match.getMaxPlayers() == null || match.getMaxPlayers() == 0) {
            return BigDecimal.ZERO;
        }

        return match.getCourtCost().divide(new BigDecimal(match.getMaxPlayers()), 2, RoundingMode.HALF_UP);
    }
}
