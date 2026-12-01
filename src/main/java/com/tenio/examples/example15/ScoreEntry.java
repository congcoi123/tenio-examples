package com.tenio.examples.example15;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "score_entries")
class ScoreEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = ScoreService.MAX_NAME_LENGTH)
    private String playerName;

    @Column(nullable = false)
    private int points;

    protected ScoreEntry() {
    }

    ScoreEntry(String playerName, int points) {
        this.playerName = playerName;
        this.points = points;
    }

    ScoreService.Score summary() {
        return new ScoreService.Score(id, playerName, points);
    }
}
