package com.dbu.opportunityseeker.domain.repository;

import com.dbu.opportunityseeker.domain.model.IndividualPreferredCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface IndividualPreferredCategoryRepository
        extends JpaRepository<IndividualPreferredCategory, IndividualPreferredCategory.IndividualPreferredCategoryId> {

    List<IndividualPreferredCategory> findByIndividualProfileId(Long individualProfileId);

    @Modifying
    @Query("delete from IndividualPreferredCategory c where c.individualProfile.id = :profileId")
    void deleteByIndividualProfileId(@Param("profileId") Long profileId);
}
