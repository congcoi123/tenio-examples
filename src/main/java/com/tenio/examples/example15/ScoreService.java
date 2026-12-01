package com.tenio.examples.example15;

import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class ScoreService {

    static final int MAX_NAME_LENGTH = 32;
    private static final int MAX_POINTS = 1_000_000;

    private final ScoreRepository repository;

    ScoreService(ScoreRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public Score submit(String playerName, Integer points) {
        if (!isValidPlayerName(playerName) || points == null || points < 0 || points > MAX_POINTS) {
            throw new IllegalArgumentException("Expected a name of 1–32 characters and 0–1,000,000 points");
        }
        return repository.save(new ScoreEntry(playerName, points)).summary();
    }

    @Transactional(readOnly = true)
    public List<Score> leaderboard() {
        return repository.findTop10ByOrderByPointsDescIdAsc().stream().map(ScoreEntry::summary).toList();
    }

    @Transactional(readOnly = true)
    public Optional<Score> find(long id) {
        return repository.findById(id).map(ScoreEntry::summary);
    }

    static boolean isValidPlayerName(String name) {
        return name != null && !name.isBlank() && name.length() <= MAX_NAME_LENGTH;
    }

    record Score(long id, String playerName, int points) {
    }
}
