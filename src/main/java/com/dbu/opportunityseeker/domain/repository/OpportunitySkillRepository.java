package com.dbu.opportunityseeker.domain.repository;

import com.dbu.opportunityseeker.domain.model.OpportunitySkill;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface OpportunitySkillRepository extends JpaRepository<OpportunitySkill, OpportunitySkill.OpportunitySkillId> {

    @Query("select os from OpportunitySkill os join fetch os.skill where os.opportunity.id = :opportunityId")
    List<OpportunitySkill> findByOpportunityId(@Param("opportunityId") Long opportunityId);

    @Query("select os from OpportunitySkill os join fetch os.skill where os.opportunity.id in :opportunityIds")
    List<OpportunitySkill> findByOpportunityIds(@Param("opportunityIds") Collection<Long> opportunityIds);

    @Modifying
    @Query("delete from OpportunitySkill os where os.opportunity.id = :opportunityId")
    void deleteByOpportunityId(@Param("opportunityId") Long opportunityId);
}
