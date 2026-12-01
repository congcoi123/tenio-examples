package com.tenio.examples.example15;

import java.net.URI;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ScoreController {

    private final ScoreService scores;

    ScoreController(ScoreService scores) {
        this.scores = scores;
    }

    @PostMapping("/api/scores")
    ResponseEntity<ScoreService.Score> submit(@RequestBody Submission submission) {
        var score = scores.submit(submission.playerName(), submission.points());
        return ResponseEntity.created(URI.create("/api/scores/" + score.id())).body(score);
    }

    @GetMapping("/api/scores/{id}")
    ResponseEntity<ScoreService.Score> get(@PathVariable("id") long id) {
        return ResponseEntity.of(scores.find(id));
    }

    @GetMapping("/api/leaderboard")
    List<ScoreService.Score> leaderboard() {
        return scores.leaderboard();
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<Map<String, String>> badRequest(IllegalArgumentException exception) {
        return ResponseEntity.badRequest().body(Map.of("error", exception.getMessage()));
    }

    record Submission(String playerName, Integer points) {
    }
}
