package com.dbu.opportunityseeker.domain.repository;

import com.dbu.opportunityseeker.domain.model.OpportunitySource;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OpportunitySourceRepository extends JpaRepository<OpportunitySource, Long> {

    Optional<OpportunitySource> findByOpportunityIdAndSourceUrl(Long opportunityId, String sourceUrl);
}
