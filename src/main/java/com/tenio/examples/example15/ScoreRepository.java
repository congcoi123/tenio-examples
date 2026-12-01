package com.tenio.examples.example15;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface ScoreRepository extends JpaRepository<ScoreEntry, Long> {

    List<ScoreEntry> findTop10ByOrderByPointsDescIdAsc();
}
