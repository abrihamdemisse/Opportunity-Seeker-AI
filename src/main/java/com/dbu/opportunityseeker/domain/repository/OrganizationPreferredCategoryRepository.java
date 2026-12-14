package com.dbu.opportunityseeker.domain.repository;

import com.dbu.opportunityseeker.domain.model.OrganizationPreferredCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface OrganizationPreferredCategoryRepository
        extends JpaRepository<OrganizationPreferredCategory, OrganizationPreferredCategory.PreferredCategoryId> {

    List<OrganizationPreferredCategory> findByOrganizationProfileId(Long organizationProfileId);

    @Modifying
    @Query("delete from OrganizationPreferredCategory c where c.organizationProfile.id = :profileId")
    void deleteByOrganizationProfileId(@Param("profileId") Long profileId);
}
