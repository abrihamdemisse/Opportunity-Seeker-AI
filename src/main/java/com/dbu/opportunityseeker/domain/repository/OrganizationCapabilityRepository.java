package com.dbu.opportunityseeker.domain.repository;

import com.dbu.opportunityseeker.domain.model.OrganizationCapability;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface OrganizationCapabilityRepository extends JpaRepository<OrganizationCapability, Long> {

    List<OrganizationCapability> findByOrganizationProfileId(Long organizationProfileId);

    @Modifying
    @Query("delete from OrganizationCapability c where c.organizationProfile.id = :profileId")
    void deleteByOrganizationProfileId(@Param("profileId") Long profileId);
}
