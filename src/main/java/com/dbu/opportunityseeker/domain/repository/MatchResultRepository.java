package com.dbu.opportunityseeker.domain.repository;

import com.dbu.opportunityseeker.domain.model.MatchResult;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MatchResultRepository extends JpaRepository<MatchResult, Long> {

    Optional<MatchResult> findTopByUserIdAndOpportunityIdOrderByCalculatedAtDesc(Long userId, Long opportunityId);
}
