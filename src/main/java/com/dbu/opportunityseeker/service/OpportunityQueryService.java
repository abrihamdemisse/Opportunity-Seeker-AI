package com.dbu.opportunityseeker.service;

import com.dbu.opportunityseeker.domain.enums.OpportunityMode;
import com.dbu.opportunityseeker.domain.enums.OpportunityType;
import com.dbu.opportunityseeker.domain.model.Opportunity;
import com.dbu.opportunityseeker.domain.model.User;
import com.dbu.opportunityseeker.domain.repository.OpportunityRepository;
import com.dbu.opportunityseeker.domain.repository.OpportunityRequirementRepository;
import com.dbu.opportunityseeker.domain.repository.OpportunitySkillRepository;
import com.dbu.opportunityseeker.error.ApiException;
import com.dbu.opportunityseeker.util.OpportunityUrlFilter;
import com.dbu.opportunityseeker.util.OrganizationTypes;
import com.dbu.opportunityseeker.util.Texts;
import com.dbu.opportunityseeker.web.dto.CommonDtos;
import com.dbu.opportunityseeker.web.dto.OpportunityDtos;
import com.dbu.opportunityseeker.web.dto.SearchDtos;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class OpportunityQueryService {

    private final OpportunityRepository opportunityRepository;
    private final OpportunitySkillRepository skillRepository;
    private final OpportunityRequirementRepository requirementRepository;
    private final OpportunityMapper mapper;
    private final OpportunityMatchService matchService;

    public OpportunityQueryService(OpportunityRepository opportunityRepository,
                                   OpportunitySkillRepository skillRepository,
                                   OpportunityRequirementRepository requirementRepository,
                                   OpportunityMapper mapper,
                                   OpportunityMatchService matchService) {
        this.opportunityRepository = opportunityRepository;
        this.skillRepository = skillRepository;
        this.requirementRepository = requirementRepository;
        this.mapper = mapper;
        this.matchService = matchService;
    }

    /** Browsing adds a live compatibility score for signed-in users (FR-15). */
    @Transactional(readOnly = true)
    public CommonDtos.PageResponse<SearchDtos.SearchResultView> browse(String query, OpportunityType type,
                                                                       String location, OpportunityMode mode,
                                                                       LocalDate deadlineBefore,
                                                                       int page, int size, User user) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 50);
        Specification<Opportunity> specification = buildSpecification(query, type, location, mode, deadlineBefore,
                OrganizationTypes.isOrganization(user));
        Page<Opportunity> result = opportunityRepository.findAll(specification,
                PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt")));
        LocalDate today = LocalDate.now();
        List<SearchDtos.SearchResultView> items = result.getContent().stream()
                .map(opportunity -> new SearchDtos.SearchResultView(
                        mapper.toSummary(opportunity, today),
                        matchService.preview(opportunity, user),
                        opportunity.getDataOrigin() == com.dbu.opportunityseeker.domain.enums.DataOrigin.SAMPLE))
                .filter(item -> !OpportunityUrlFilter.isProfileOrPersonPage(item.opportunity().sourceUrl()))
                .toList();
        return new CommonDtos.PageResponse<>(items, safePage, safeSize,
                result.getTotalElements(), result.getTotalPages());
    }

    @Transactional(readOnly = true)
    public OpportunityDtos.OpportunityDetail detail(Long id) {
        Opportunity opportunity = requireOpportunity(id);
        if (opportunity.getOpportunityType() == OpportunityType.OTHER) {
            throw ApiException.notFound("This opportunity does not exist.");
        }
        return mapper.toDetail(opportunity,
                skillRepository.findByOpportunityId(id),
                requirementRepository.findByOpportunityId(id),
                LocalDate.now());
    }

    @Transactional(readOnly = true)
    public Opportunity requireOpportunity(Long id) {
        return opportunityRepository.findById(id)
                .filter(opportunity -> opportunity.getOpportunityType() != OpportunityType.OTHER)
                .orElseThrow(() -> ApiException.notFound("This opportunity does not exist."));
    }

    private Specification<Opportunity> buildSpecification(String query, OpportunityType type, String location,
                                                          OpportunityMode mode, LocalDate deadlineBefore,
                                                          boolean organizationAccount) {
        String keyword = Texts.trimToNull(query);
        String place = Texts.trimToNull(location);
        return (root, criteriaQuery, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            // Other-type records are profile pages and other non-opportunity pages. Never show them.
            predicates.add(builder.notEqual(root.get("opportunityType"), OpportunityType.OTHER));
            if (organizationAccount) {
                predicates.add(root.get("opportunityType").in(OrganizationTypes.allowed()));
            }
            if (keyword != null) {
                String like = "%" + keyword.toLowerCase(Locale.ROOT) + "%";
                predicates.add(builder.or(
                        builder.like(builder.lower(root.get("title")), like),
                        builder.like(builder.lower(root.get("organizationName")), like),
                        builder.like(builder.lower(root.get("description")), like)));
            }
            if (type != null) {
                predicates.add(builder.equal(root.get("opportunityType"), type));
            }
            if (place != null) {
                predicates.add(builder.like(builder.lower(root.get("location")),
                        "%" + place.toLowerCase(Locale.ROOT) + "%"));
            }
            if (mode != null) {
                predicates.add(builder.equal(root.get("mode"), mode));
            }
            if (deadlineBefore != null) {
                predicates.add(builder.lessThanOrEqualTo(root.get("deadline"), deadlineBefore));
            }
            return builder.and(predicates.toArray(new Predicate[0]));
        };
    }
}
