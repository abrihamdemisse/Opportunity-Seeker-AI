package com.dbu.opportunityseeker.service;

import com.dbu.opportunityseeker.domain.enums.AccessStatus;
import com.dbu.opportunityseeker.domain.enums.ExtractionStatus;
import com.dbu.opportunityseeker.domain.model.Opportunity;
import com.dbu.opportunityseeker.domain.model.OpportunityRequirement;
import com.dbu.opportunityseeker.domain.model.OpportunitySkill;
import com.dbu.opportunityseeker.domain.model.OpportunitySource;
import com.dbu.opportunityseeker.util.UrlNormalizer;
import com.dbu.opportunityseeker.web.dto.OpportunityDtos;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Component
public class OpportunityMapper {

    public OpportunityDtos.OpportunitySummary toSummary(Opportunity opportunity, LocalDate today) {
        OpportunitySource primary = primarySource(opportunity);
        String sourceUrl = primary == null ? null : primary.getSourceUrl();
        return new OpportunityDtos.OpportunitySummary(
                opportunity.getId(),
                opportunity.getTitle(),
                opportunity.getOrganizationName(),
                opportunity.getOpportunityType(),
                opportunity.getLocation(),
                opportunity.getMode(),
                opportunity.getDeadline(),
                opportunity.effectiveStatus(today),
                DeadlineStates.of(opportunity.getDeadline(), today),
                opportunity.getDataOrigin(),
                sourceUrl,
                sourceUrl == null ? null : UrlNormalizer.hostOf(sourceUrl),
                primary == null ? ExtractionStatus.PENDING : primary.getExtractionStatus(),
                primary == null ? null : primary.getRetrievedAt());
    }

    public OpportunityDtos.OpportunityDetail toDetail(Opportunity opportunity, List<OpportunitySkill> skills,
                                                      List<OpportunityRequirement> requirements, LocalDate today) {
        List<String> notices = new ArrayList<>();
        if (opportunity.getDataOrigin() == com.dbu.opportunityseeker.domain.enums.DataOrigin.SAMPLE) {
            notices.add("This is a sample record for demonstration. It is not a live listing.");
        }
        if (opportunity.getDeadline() == null) {
            notices.add("The source did not state a confirmed deadline. It is shown as unknown, not expired.");
        } else if (opportunity.getDeadline().isBefore(today)) {
            notices.add("The stated deadline has passed. Verify the opportunity on the source page.");
        }
        OpportunitySource primary = primarySource(opportunity);
        if (primary == null) {
            notices.add("No source link is stored for this record.");
        } else if (primary.getAccessStatus() != AccessStatus.OK) {
            notices.add("The source page could not be read completely. Some fields may be missing.");
        }
        if (primary != null && primary.getExtractionStatus() != ExtractionStatus.SUCCESS) {
            notices.add("Some fields need review. Compare the details with the original source before you apply.");
        }
        if (opportunity.getApplicationUrl() == null) {
            notices.add("No application link was found. Use the source link to apply.");
        }

        List<OpportunityDtos.SkillView> skillViews = skills.stream()
                .map(skill -> new OpportunityDtos.SkillView(skill.getSkill().getName(), skill.getRequirementLevel()))
                .toList();
        List<OpportunityDtos.RequirementView> requirementViews = requirements.stream()
                .map(requirement -> new OpportunityDtos.RequirementView(
                        requirement.getRequirementText(), requirement.getRequirementType(),
                        requirement.isMandatory(), requirement.getVerificationStatus()))
                .toList();
        List<OpportunityDtos.SourceView> sourceViews = opportunity.getSources().stream()
                .map(source -> new OpportunityDtos.SourceView(
                        source.getSourceUrl(), source.getSourceName(), source.getAccessStatus(),
                        source.getExtractionStatus(), source.getSnippet(),
                        source.getRetrievedAt(), source.getLastCheckedAt()))
                .toList();

        return new OpportunityDtos.OpportunityDetail(
                opportunity.getId(),
                opportunity.getTitle(),
                opportunity.getOrganizationName(),
                opportunity.getOpportunityType(),
                opportunity.getDescription(),
                opportunity.getLocation(),
                opportunity.getMode(),
                opportunity.getDeadline(),
                opportunity.effectiveStatus(today),
                DeadlineStates.of(opportunity.getDeadline(), today),
                opportunity.getApplicationUrl(),
                opportunity.getEligibilitySummary(),
                opportunity.getEducationLevel(),
                opportunity.getFieldOfStudy(),
                opportunity.getMinYearsExperience(),
                opportunity.getExperienceLevel(),
                opportunity.getWeeklyHours(),
                opportunity.getDataOrigin(),
                primary == null ? ExtractionStatus.PENDING : primary.getExtractionStatus(),
                opportunity.getCreatedAt(),
                opportunity.getUpdatedAt(),
                skillViews,
                requirementViews,
                sourceViews,
                notices);
    }

    public OpportunitySource primarySource(Opportunity opportunity) {
        if (opportunity.getSources() == null || opportunity.getSources().isEmpty()) {
            return null;
        }
        return opportunity.getSources().stream()
                .filter(source -> UrlNormalizer.isHttpUrl(source.getSourceUrl()))
                .findFirst()
                .orElse(opportunity.getSources().get(0));
    }
}
