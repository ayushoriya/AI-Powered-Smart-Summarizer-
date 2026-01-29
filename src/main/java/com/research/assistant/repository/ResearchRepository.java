package com.research.assistant.repository;

import com.research.assistant.enity.ResearchHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ResearchRepository extends JpaRepository<ResearchHistory, Long> {
    // Finds if we already summarized this text before
    Optional<ResearchHistory> findByOriginalContentAndOperation(String content, String operation);

    List<ResearchHistory> findTop5ByOrderByTimestampDesc();
}