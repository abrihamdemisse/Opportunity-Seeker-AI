package com.dbu.opportunityseeker.service.matching;

import com.dbu.opportunityseeker.domain.enums.ExperienceLevel;
import com.dbu.opportunityseeker.domain.enums.MatchLevel;
import com.dbu.opportunityseeker.domain.enums.OpportunityMode;
import com.dbu.opportunityseeker.domain.enums.OpportunityType;
import com.dbu.opportunityseeker.domain.enums.ProfileType;
import com.dbu.opportunityseeker.domain.enums.SkillRequirementLevel;
import com.dbu.opportunityseeker.domain.model.Opportunity;
import com.dbu.opportunityseeker.domain.model.OpportunitySkill;
import com.dbu.opportunityseeker.domain.model.Skill;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class MatchingServiceTest {

    private final MatchingService matchingService = new MatchingService();

    private Opportunity opportunity() {
        Opportunity opportunity = new Opportunity();
        opportunity.setTitle("Junior Java Backend Internship");
        opportunity.setDescription("Work with Spring Boot and SQL in a small team.");
        opportunity.setOpportunityType(OpportunityType.INTERNSHIP);
        opportunity.setMode(OpportunityMode.HYBRID);
        opportunity.setLocation("Addis Ababa, Ethiopia");
        opportunity.setEducationLevel("Bachelor's degree");
        opportunity.setExperienceLevel("ENTRY");
        opportunity.setWeeklyHours(20);
        return opportunity;
    }

    private ProfileContext profile(Set<String> skills) {
        return new ProfileContext(ProfileType.INDIVIDUAL, skills, "Bachelor's degree", "Computer Science",
                1, ExperienceLevel.JUNIOR, "Addis Ababa", OpportunityMode.HYBRID,
                Set.of(OpportunityType.INTERNSHIP), Set.of("backend", "software engineering"),
                "Grow into backend engineering", 30);
    }

    @Test
    void computesScoreFromMatchedOverApplicableCriteria() {
        Opportunity opportunity = opportunity();
        List<OpportunitySkill> skills = List.of(
                new OpportunitySkill(opportunity, new Skill("Java", "java"), SkillRequirementLevel.REQUIRED),
                new OpportunitySkill(opportunity, new Skill("SQL", "sql"), SkillRequirementLevel.REQUIRED));

        MatchEvaluation evaluation = matchingService.evaluate(profile(Set.of("java", "sql")), opportunity, skills);

        assertThat(evaluation.applicableCriteria()).isEqualTo(8);
        assertThat(evaluation.matchedCriteria()).isEqualTo(8);
        assertThat(evaluation.score()).isEqualByComparingTo(new BigDecimal("100.00"));
        assertThat(evaluation.matchLevel()).isEqualTo(MatchLevel.HIGH);
    }

    @Test
    void unknownCriteriaAreExcludedFromTheDenominator() {
        Opportunity opportunity = opportunity();
        opportunity.setEducationLevel(null);
        opportunity.setWeeklyHours(null);
        opportunity.setLocation(null);
        List<OpportunitySkill> skills = List.of(
                new OpportunitySkill(opportunity, new Skill("Java", "java"), SkillRequirementLevel.REQUIRED));

        MatchEvaluation evaluation = matchingService.evaluate(
                profile(Set.of("java")), opportunity, skills);

        assertThat(evaluation.applicableCriteria()).isEqualTo(5);
        assertThat(evaluation.matchedCriteria()).isEqualTo(5);
        assertThat(evaluation.score()).isEqualByComparingTo(new BigDecimal("100.00"));
        assertThat(evaluation.criteria())
                .filteredOn(criterion -> criterion.status() == CriterionStatus.UNKNOWN)
                .hasSize(3);
    }

    @Test
    void returnsInsufficientInformationWhenNothingCanBeCompared() {
        Opportunity opportunity = new Opportunity();
        opportunity.setTitle("Untitled");
        ProfileContext emptyProfile = new ProfileContext(ProfileType.INDIVIDUAL, Set.of(), null, null, null,
                null, null, null, Set.of(), Set.of(), null, null);

        MatchEvaluation evaluation = matchingService.evaluate(emptyProfile, opportunity, List.of());

        assertThat(evaluation.score()).isNull();
        assertThat(evaluation.matchLevel()).isEqualTo(MatchLevel.INSUFFICIENT);
        assertThat(evaluation.applicableCriteria()).isZero();
    }

    @Test
    void missingSkillsAreReportedAsNotMatched() {
        Opportunity opportunity = opportunity();
        List<OpportunitySkill> skills = List.of(
                new OpportunitySkill(opportunity, new Skill("Kotlin", "kotlin"), SkillRequirementLevel.REQUIRED));

        MatchEvaluation evaluation = matchingService.evaluate(profile(Set.of("java")), opportunity, skills);

        CriterionResult skillsCriterion = evaluation.criteria().stream()
                .filter(criterion -> criterion.code().equals("SKILLS"))
                .findFirst()
                .orElseThrow();
        assertThat(skillsCriterion.status()).isEqualTo(CriterionStatus.NOT_MATCHED);
        assertThat(evaluation.score()).isLessThan(new BigDecimal("100.00"));
    }
}
