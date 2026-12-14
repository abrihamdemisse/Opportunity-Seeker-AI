package com.dbu.opportunityseeker.domain.repository;

import com.dbu.opportunityseeker.domain.enums.OpportunityType;
import com.dbu.opportunityseeker.domain.model.Opportunity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface OpportunityRepository extends JpaRepository<Opportunity, Long>, JpaSpecificationExecutor<Opportunity> {

    Optional<Opportunity> findByCanonicalUrl(String canonicalUrl);

    List<Opportunity> findByTitleIgnoreCaseAndOrganizationNameIgnoreCase(String title, String organizationName);

    long countByOpportunityType(OpportunityType opportunityType);
}
