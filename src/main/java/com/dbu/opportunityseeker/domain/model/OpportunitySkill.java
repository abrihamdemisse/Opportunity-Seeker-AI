package com.dbu.opportunityseeker.domain.model;

import com.dbu.opportunityseeker.domain.enums.SkillRequirementLevel;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.util.Objects;

@Entity
@Table(name = "opportunity_skills")
@Getter
@Setter
@NoArgsConstructor
public class OpportunitySkill {

    @EmbeddedId
    private OpportunitySkillId id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("opportunityId")
    @JoinColumn(name = "opportunity_id")
    private Opportunity opportunity;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("skillId")
    @JoinColumn(name = "skill_id")
    private Skill skill;

    @Enumerated(EnumType.STRING)
    @Column(name = "requirement_level", nullable = false, length = 20)
    private SkillRequirementLevel requirementLevel = SkillRequirementLevel.REQUIRED;

    public OpportunitySkill(Opportunity opportunity, Skill skill, SkillRequirementLevel level) {
        this.id = new OpportunitySkillId(opportunity.getId(), skill.getId());
        this.opportunity = opportunity;
        this.skill = skill;
        this.requirementLevel = level;
    }

    @Embeddable
    @Getter
    @Setter
    @NoArgsConstructor
    public static class OpportunitySkillId implements Serializable {

        @Column(name = "opportunity_id")
        private Long opportunityId;

        @Column(name = "skill_id")
        private Long skillId;

        public OpportunitySkillId(Long opportunityId, Long skillId) {
            this.opportunityId = opportunityId;
            this.skillId = skillId;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof OpportunitySkillId that)) {
                return false;
            }
            return Objects.equals(opportunityId, that.opportunityId) && Objects.equals(skillId, that.skillId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(opportunityId, skillId);
        }
    }
}
