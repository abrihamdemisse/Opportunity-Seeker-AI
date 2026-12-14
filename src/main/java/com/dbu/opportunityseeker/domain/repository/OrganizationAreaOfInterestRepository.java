package com.dbu.opportunityseeker.domain.repository;

import com.dbu.opportunityseeker.domain.model.OrganizationAreaOfInterest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface OrganizationAreaOfInterestRepository extends JpaRepository<OrganizationAreaOfInterest, Long> {

    List<OrganizationAreaOfInterest> findByOrganizationProfileId(Long organizationProfileId);

    @Modifying
    @Query("delete from OrganizationAreaOfInterest a where a.organizationProfile.id = :profileId")
    void deleteByOrganizationProfileId(@Param("profileId") Long profileId);
}
