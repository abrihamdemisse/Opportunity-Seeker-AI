package com.dbu.opportunityseeker.domain.repository;

import com.dbu.opportunityseeker.domain.model.RecentlyViewed;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RecentlyViewedRepository extends JpaRepository<RecentlyViewed, Long> {

    @EntityGraph(attributePaths = {"opportunity", "opportunity.sources"})
    List<RecentlyViewed> findByUserIdOrderByViewedAtDesc(Long userId);

    @EntityGraph(attributePaths = {"opportunity"})
    Optional<RecentlyViewed> findByUserIdAndOpportunityId(Long userId, Long opportunityId);

    long deleteByUserIdAndOpportunityId(Long userId, Long opportunityId);

    long deleteByUserId(Long userId);
}
