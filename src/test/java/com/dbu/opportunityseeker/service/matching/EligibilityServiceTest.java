package com.dbu.opportunityseeker.service.matching;

import com.dbu.opportunityseeker.domain.enums.EligibilityStatus;
import com.dbu.opportunityseeker.domain.enums.ExperienceLevel;
import com.dbu.opportunityseeker.domain.enums.OpportunityMode;
import com.dbu.opportunityseeker.domain.enums.ProfileType;
import com.dbu.opportunityseeker.domain.enums.RequirementType;
import com.dbu.opportunityseeker.domain.model.Opportunity;
import com.dbu.opportunityseeker.domain.model.OpportunityRequirement;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class EligibilityServiceTest {

    private final EligibilityService eligibilityService = new EligibilityService();

    private ProfileContext profile(String educationLevel, Integer years) {
        return new ProfileContext(ProfileType.INDIVIDUAL, Set.of("java"), educationLevel, "Computer Science",
                years, ExperienceLevel.JUNIOR, "Addis Ababa", OpportunityMode.ONSITE,
                Set.of(), Set.of(), null, 40);
    }

    private Opportunity opportunity() {
        Opportunity opportunity = new Opportunity();
        opportunity.setTitle("Scholarship");
        opportunity.setEducationLevel("Master's degree");
        opportunity.setMinYearsExperience(2);
        return opportunity;
    }

    private OpportunityRequirement requirement(Opportunity opportunity, RequirementType type, boolean mandatory,
                                               String text) {
        return new OpportunityRequirement(opportunity, text, type, mandatory);
    }

    @Test
    void reportsNotEligibleWhenAConfirmedConditionFails() {
        Opportunity opportunity = opportunity();
        List<OpportunityRequirement> requirements = List.of(
                requirement(opportunity, RequirementType.EDUCATION, true,
                        "Applicants must hold a master's degree."));

        EligibilityEvaluation evaluation = eligibilityService.evaluate(
                profile("Bachelor's degree", 3), opportunity, requirements);

        assertThat(evaluation.status()).isEqualTo(EligibilityStatus.NOT_ELIGIBLE);
        assertThat(evaluation.reasons()).hasSize(1);
    }

    @Test
    void reportsNeedsVerificationWhenDataIsMissing() {
        Opportunity opportunity = opportunity();
        opportunity.setEducationLevel(null);
        List<OpportunityRequirement> requirements = List.of(
                requirement(opportunity, RequirementType.EDUCATION, true,
                        "Applicants must hold a bachelor's degree."));

        EligibilityEvaluation evaluation = eligibilityService.evaluate(
                profile("Bachelor's degree", 3), opportunity, requirements);

        assertThat(evaluation.status()).isEqualTo(EligibilityStatus.NEEDS_VERIFICATION);
    }

    @Test
    void reportsEligibleWhenAllMandatoryConditionsAreMet() {
        Opportunity opportunity = opportunity();
        List<OpportunityRequirement> requirements = List.of(
                requirement(opportunity, RequirementType.EDUCATION, true,
                        "Applicants must hold a master's degree."),
                requirement(opportunity, RequirementType.EXPERIENCE, true,
                        "At least 2 years of experience."));

        EligibilityEvaluation evaluation = eligibilityService.evaluate(
                profile("Master's degree", 4), opportunity, requirements);

        assertThat(evaluation.status()).isEqualTo(EligibilityStatus.ELIGIBLE);
    }

    @Test
    void nonMandatoryConditionsAreIgnored() {
        Opportunity opportunity = opportunity();
        List<OpportunityRequirement> requirements = List.of(
                requirement(opportunity, RequirementType.EDUCATION, false, "A degree is preferred."));

        EligibilityEvaluation evaluation = eligibilityService.evaluate(
                profile("Bachelor's degree", 1), opportunity, requirements);

        assertThat(evaluation.status()).isEqualTo(EligibilityStatus.NEEDS_VERIFICATION);
        assertThat(evaluation.reasons()).isEmpty();
    }

    @Test
    void organizationProfilesDoNotReceiveAnEligibilityStatus() {
        Opportunity opportunity = opportunity();
        ProfileContext organization = new ProfileContext(ProfileType.ORGANIZATION, Set.of("java"), null, null,
                null, null, "Addis Ababa", null, Set.of(), Set.of(), "Goals", null);

        EligibilityEvaluation evaluation = eligibilityService.evaluate(organization, opportunity, List.of());

        assertThat(evaluation.status()).isNull();
        assertThat(evaluation.message()).contains("individual profiles");
    }
}
