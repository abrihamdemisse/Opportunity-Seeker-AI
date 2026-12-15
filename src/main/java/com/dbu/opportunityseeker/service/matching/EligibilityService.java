package com.dbu.opportunityseeker.service.matching;

import com.dbu.opportunityseeker.domain.enums.EligibilityStatus;
import com.dbu.opportunityseeker.domain.enums.ExperienceLevel;
import com.dbu.opportunityseeker.domain.enums.OpportunityMode;
import com.dbu.opportunityseeker.domain.enums.ProfileType;
import com.dbu.opportunityseeker.domain.enums.RequirementType;
import com.dbu.opportunityseeker.domain.model.Opportunity;
import com.dbu.opportunityseeker.domain.model.OpportunityRequirement;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Independent mandatory-condition assessment (SRS section 9.4).
 * A high compatibility score never overrides a failed mandatory condition.
 */
@Service
public class EligibilityService {

    public EligibilityEvaluation evaluate(ProfileContext profile, Opportunity opportunity,
                                          List<OpportunityRequirement> requirements) {
        if (profile.profileType() == ProfileType.ORGANIZATION) {
            return new EligibilityEvaluation(null, List.of(),
                    "Eligibility applies to individual profiles. Organization matching shows compatibility only.");
        }

        List<OpportunityRequirement> mandatory = requirements.stream()
                .filter(OpportunityRequirement::isMandatory)
                .toList();

        if (mandatory.isEmpty()) {
            return new EligibilityEvaluation(EligibilityStatus.NEEDS_VERIFICATION, List.of(),
                    "The source does not state a confirmed mandatory condition. Check the original listing.");
        }

        List<EligibilityReason> reasons = new ArrayList<>();
        for (OpportunityRequirement requirement : mandatory) {
            reasons.add(assess(profile, opportunity, requirement));
        }

        boolean anyFailed = reasons.stream().anyMatch(reason -> reason.status() == EligibilityStatus.NOT_ELIGIBLE);
        boolean anyUnknown = reasons.stream().anyMatch(reason -> reason.status() == EligibilityStatus.NEEDS_VERIFICATION);

        EligibilityStatus status = anyFailed ? EligibilityStatus.NOT_ELIGIBLE
                : anyUnknown ? EligibilityStatus.NEEDS_VERIFICATION
                : EligibilityStatus.ELIGIBLE;

        String message = switch (status) {
            case ELIGIBLE -> "All stated mandatory conditions are met by your profile.";
            case NOT_ELIGIBLE -> "At least one stated mandatory condition is not met.";
            case NEEDS_VERIFICATION -> "Some mandatory conditions cannot be confirmed. Check the source page.";
        };
        return new EligibilityEvaluation(status, reasons, message);
    }

    private EligibilityReason assess(ProfileContext profile, Opportunity opportunity, OpportunityRequirement requirement) {
        RequirementType type = requirement.getRequirementType();
        return switch (type) {
            case EDUCATION -> education(profile, opportunity, requirement);
            case DEGREE_FIELD -> field(profile, opportunity, requirement);
            case EXPERIENCE -> experience(profile, opportunity, requirement);
            case AVAILABILITY -> availability(profile, opportunity, requirement);
            case LOCATION -> location(profile, opportunity, requirement);
            default -> new EligibilityReason(requirement.getRequirementText(),
                    EligibilityStatus.NEEDS_VERIFICATION,
                    "This condition must be checked on the source page.");
        };
    }

    private EligibilityReason education(ProfileContext profile, Opportunity opportunity, OpportunityRequirement requirement) {
        Integer requiredRank = EducationAssessment.rankOrNull(opportunity.getEducationLevel());
        Integer profileRank = EducationAssessment.rankOrNull(profile.educationLevel());
        if (requiredRank == null || profileRank == null) {
            return unknown(requirement, "The required education level or your education level is not stated.");
        }
        return profileRank >= requiredRank
                ? met(requirement, "Your education level meets the stated requirement.")
                : failed(requirement, "The opportunity asks for " + opportunity.getEducationLevel() + ".");
    }

    private EligibilityReason field(ProfileContext profile, Opportunity opportunity, OpportunityRequirement requirement) {
        if (opportunity.getFieldOfStudy() == null || profile.fieldOfStudy() == null) {
            return unknown(requirement, "The required field of study or your field of study is not stated.");
        }
        return EducationAssessment.sameField(opportunity.getFieldOfStudy(), profile.fieldOfStudy())
                ? met(requirement, "Your field of study matches the stated field.")
                : failed(requirement, "The opportunity asks for " + opportunity.getFieldOfStudy() + ".");
    }

    private EligibilityReason experience(ProfileContext profile, Opportunity opportunity, OpportunityRequirement requirement) {
        if (opportunity.getMinYearsExperience() != null && profile.yearsExperience() != null) {
            return profile.yearsExperience() >= opportunity.getMinYearsExperience()
                    ? met(requirement, "Your experience meets the stated minimum.")
                    : failed(requirement, "The opportunity asks for at least " + opportunity.getMinYearsExperience() + " year(s).");
        }
        ExperienceLevel required = ExperienceLevel.parse(opportunity.getExperienceLevel());
        if (required != null && profile.experienceLevel() != null) {
            return profile.experienceLevel().rank() >= required.rank()
                    ? met(requirement, "Your experience level meets the stated level.")
                    : failed(requirement, "The opportunity targets " + required.name().toLowerCase(Locale.ROOT) + " level.");
        }
        return unknown(requirement, "The experience requirement or your experience is not stated.");
    }

    private EligibilityReason availability(ProfileContext profile, Opportunity opportunity, OpportunityRequirement requirement) {
        if (opportunity.getWeeklyHours() == null || profile.availableHoursPerWeek() == null) {
            return unknown(requirement, "The weekly hour commitment or your availability is not stated.");
        }
        return profile.availableHoursPerWeek() >= opportunity.getWeeklyHours()
                ? met(requirement, "Your availability meets the stated commitment.")
                : failed(requirement, "The opportunity needs about " + opportunity.getWeeklyHours() + " hours per week.");
    }

    private EligibilityReason location(ProfileContext profile, Opportunity opportunity, OpportunityRequirement requirement) {
        if (opportunity.getMode() == OpportunityMode.REMOTE) {
            return met(requirement, "The opportunity is remote, so location does not restrict it.");
        }
        if (opportunity.getLocation() == null || profile.location() == null) {
            return unknown(requirement, "The location condition or your location is not stated.");
        }
        String required = opportunity.getLocation().toLowerCase(Locale.ROOT);
        String offered = profile.location().toLowerCase(Locale.ROOT);
        boolean matches = required.contains(offered) || offered.contains(required);
        return matches
                ? met(requirement, "Your location meets the stated location condition.")
                : failed(requirement, "The opportunity is based in " + opportunity.getLocation() + ".");
    }

    private EligibilityReason met(OpportunityRequirement requirement, String detail) {
        return new EligibilityReason(requirement.getRequirementText(), EligibilityStatus.ELIGIBLE, detail);
    }

    private EligibilityReason failed(OpportunityRequirement requirement, String detail) {
        return new EligibilityReason(requirement.getRequirementText(), EligibilityStatus.NOT_ELIGIBLE, detail);
    }

    private EligibilityReason unknown(OpportunityRequirement requirement, String detail) {
        return new EligibilityReason(requirement.getRequirementText(), EligibilityStatus.NEEDS_VERIFICATION, detail);
    }
}
