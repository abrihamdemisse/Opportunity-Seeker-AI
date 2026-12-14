package com.dbu.opportunityseeker.domain.repository;

import com.dbu.opportunityseeker.domain.model.OpportunityRequirement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OpportunityRequirementRepository extends JpaRepository<OpportunityRequirement, Long> {

    List<OpportunityRequirement> findByOpportunityId(Long opportunityId);
}
