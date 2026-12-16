package com.dbu.opportunityseeker.service;

import com.dbu.opportunityseeker.domain.enums.MatchLevel;
import com.dbu.opportunityseeker.error.ApiException;
import com.dbu.opportunityseeker.domain.model.MatchResult;
import com.dbu.opportunityseeker.domain.model.Opportunity;
import com.dbu.opportunityseeker.domain.model.User;
import com.dbu.opportunityseeker.domain.repository.MatchResultRepository;
import com.dbu.opportunityseeker.domain.repository.OpportunityRepository;
import com.dbu.opportunityseeker.domain.repository.OpportunityRequirementRepository;
import com.dbu.opportunityseeker.domain.repository.OpportunitySkillRepository;
import com.dbu.opportunityseeker.service.matching.EligibilityEvaluation;
import com.dbu.opportunityseeker.service.matching.EligibilityService;
import com.dbu.opportunityseeker.service.matching.MatchEvaluation;
import com.dbu.opportunityseeker.service.matching.MatchingService;
import com.dbu.opportunityseeker.service.matching.ProfileContext;
import com.dbu.opportunityseeker.web.dto.MatchDtos;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
public class OpportunityMatchService {

    private final MatchingService matchingService;
    private final EligibilityService eligibilityService;
    private final ProfileContextFactory profileContextFactory;
    private final OpportunitySkillRepository skillRepository;
    private final OpportunityRequirementRepository requirementRepository;
    private final MatchResultRepository matchResultRepository;
    private final OpportunityRepository opportunityRepository;
    private final ObjectMapper objectMapper;

    public OpportunityMatchService(MatchingService matchingService,
                                   EligibilityService eligibilityService,
                                   ProfileContextFactory profileContextFactory,
                                   OpportunitySkillRepository skillRepository,
                                   OpportunityRequirementRepository requirementRepository,
                                   MatchResultRepository matchResultRepository,
                                   OpportunityRepository opportunityRepository,
                                   ObjectMapper objectMapper) {
        this.matchingService = matchingService;
        this.eligibilityService = eligibilityService;
        this.profileContextFactory = profileContextFactory;
        this.skillRepository = skillRepository;
        this.requirementRepository = requirementRepository;
        this.matchResultRepository = matchResultRepository;
        this.opportunityRepository = opportunityRepository;
        this.objectMapper = objectMapper;
    }

    /** POST /api/opportunities/{id}/match: stores a snapshot of the result (FR-15 - FR-17). */
    @Transactional
    public MatchDtos.MatchResponse evaluate(User user, Long opportunityId) {
        Opportunity opportunity = opportunityRepository.findById(opportunityId)
                .orElseThrow(() -> ApiException.notFound("This opportunity does not exist."));
        Optional<ProfileContext> profile = profileContextFactory.forUser(user);
        if (profile.isEmpty()) {
            return emptyProfileResponse();
        }

        MatchEvaluation match = matchingService.evaluate(profile.get(), opportunity,
                skillRepository.findByOpportunityId(opportunityId));
        EligibilityEvaluation eligibility = eligibilityService.evaluate(profile.get(), opportunity,
                requirementRepository.findByOpportunityId(opportunityId));

        MatchDtos.MatchResponse response = MatchDtos.MatchResponse.from(match, eligibility, Instant.now());
        persist(user, opportunity, profile.get(), response);
        return response;
    }

    /** Preview used by search and detail views. Does not write a snapshot. */
    @Transactional(readOnly = true)
    public MatchDtos.MatchResponse preview(Opportunity opportunity, User user) {
        if (user == null) {
            return null;
        }
        Optional<ProfileContext> profile = profileContextFactory.forUser(user);
        if (profile.isEmpty()) {
            return null;
        }
        MatchEvaluation match = matchingService.evaluate(profile.get(), opportunity,
                skillRepository.findByOpportunityId(opportunity.getId()));
        EligibilityEvaluation eligibility = eligibilityService.evaluate(profile.get(), opportunity,
                requirementRepository.findByOpportunityId(opportunity.getId()));
        return MatchDtos.MatchResponse.from(match, eligibility, Instant.now());
    }

    private void persist(User user, Opportunity opportunity, ProfileContext profile, MatchDtos.MatchResponse response) {
        MatchResult result = new MatchResult();
        result.setUser(user);
        result.setOpportunity(opportunity);
        result.setProfileType(profile.profileType());
        result.setScore(response.score());
        result.setMatchLevel(response.matchLevel() == null ? MatchLevel.INSUFFICIENT : response.matchLevel());
        result.setEligibilityStatus(response.eligibilityStatus());
        try {
            result.setExplanationJson(objectMapper.writeValueAsString(response));
        } catch (JsonProcessingException exception) {
            result.setExplanationJson(null);
        }
        matchResultRepository.save(result);
    }

    private MatchDtos.MatchResponse emptyProfileResponse() {
        return new MatchDtos.MatchResponse(
                null,
                MatchLevel.INSUFFICIENT,
                "Insufficient information",
                List.of(),
                null,
                "Not applicable",
                List.of(),
                "Add profile information to assess eligibility.",
                "Add your skills, education and preferences to calculate compatibility.",
                Instant.now());
    }
}
