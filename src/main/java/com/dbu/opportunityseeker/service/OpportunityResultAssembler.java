package com.dbu.opportunityseeker.service;

import com.dbu.opportunityseeker.domain.enums.DataOrigin;
import com.dbu.opportunityseeker.domain.model.Opportunity;
import com.dbu.opportunityseeker.domain.model.User;
import com.dbu.opportunityseeker.domain.repository.OpportunityRepository;
import com.dbu.opportunityseeker.error.ApiException;
import com.dbu.opportunityseeker.web.dto.SearchDtos;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

/**
 * Builds search result views inside one read transaction, so lazy collections (sources) are
 * initialized before the entity leaves the persistence context.
 */
@Component
public class OpportunityResultAssembler {

    private final OpportunityRepository opportunityRepository;
    private final OpportunityMapper mapper;
    private final OpportunityMatchService matchService;

    public OpportunityResultAssembler(OpportunityRepository opportunityRepository,
                                      OpportunityMapper mapper,
                                      OpportunityMatchService matchService) {
        this.opportunityRepository = opportunityRepository;
        this.mapper = mapper;
        this.matchService = matchService;
    }

    @Transactional(readOnly = true)
    public SearchDtos.SearchResultView toSearchResult(Long opportunityId, User user) {
        Opportunity opportunity = opportunityRepository.findById(opportunityId)
                .orElseThrow(() -> ApiException.notFound("This opportunity does not exist."));
        return new SearchDtos.SearchResultView(
                mapper.toSummary(opportunity, LocalDate.now()),
                matchService.preview(opportunity, user),
                opportunity.getDataOrigin() == DataOrigin.SAMPLE);
    }
}
