package com.dbu.opportunityseeker.domain.repository;

import com.dbu.opportunityseeker.domain.model.OrganizationProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OrganizationProfileRepository extends JpaRepository<OrganizationProfile, Long> {

    Optional<OrganizationProfile> findByUserId(Long userId);
}
