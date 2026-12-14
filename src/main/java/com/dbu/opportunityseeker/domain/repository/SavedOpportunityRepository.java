package com.dbu.opportunityseeker.domain.repository;

import com.dbu.opportunityseeker.domain.model.SavedOpportunity;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SavedOpportunityRepository extends JpaRepository<SavedOpportunity, Long> {

    @EntityGraph(attributePaths = {"opportunity", "notes"})
    List<SavedOpportunity> findByUserIdOrderBySavedAtDesc(Long userId);

    @EntityGraph(attributePaths = {"opportunity", "notes"})
    Optional<SavedOpportunity> findByIdAndUserId(Long id, Long userId);

    Optional<SavedOpportunity> findByUserIdAndOpportunityId(Long userId, Long opportunityId);

    boolean existsByUserIdAndOpportunityId(Long userId, Long opportunityId);
}
