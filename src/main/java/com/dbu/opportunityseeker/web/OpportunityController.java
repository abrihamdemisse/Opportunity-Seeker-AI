package com.dbu.opportunityseeker.web;

import com.dbu.opportunityseeker.domain.enums.OpportunityMode;
import com.dbu.opportunityseeker.domain.enums.OpportunityType;
import com.dbu.opportunityseeker.security.CurrentUserProvider;
import com.dbu.opportunityseeker.service.OpportunityMatchService;
import com.dbu.opportunityseeker.service.OpportunityQueryService;
import com.dbu.opportunityseeker.service.RecentlyViewedService;
import com.dbu.opportunityseeker.web.dto.CommonDtos;
import com.dbu.opportunityseeker.web.dto.MatchDtos;
import com.dbu.opportunityseeker.web.dto.OpportunityDtos;
import com.dbu.opportunityseeker.web.dto.SearchDtos;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/opportunities")
public class OpportunityController {

    private final OpportunityQueryService queryService;
    private final OpportunityMatchService matchService;
    private final RecentlyViewedService recentlyViewedService;
    private final CurrentUserProvider currentUserProvider;

    public OpportunityController(OpportunityQueryService queryService,
                                 OpportunityMatchService matchService,
                                 RecentlyViewedService recentlyViewedService,
                                 CurrentUserProvider currentUserProvider) {
        this.queryService = queryService;
        this.matchService = matchService;
        this.recentlyViewedService = recentlyViewedService;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping
    public CommonDtos.PageResponse<SearchDtos.SearchResultView> browse(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) OpportunityType type,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) OpportunityMode mode,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate deadlineBefore,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {
        return queryService.browse(query, type, location, mode, deadlineBefore, page, size,
                currentUserProvider.currentUser().orElse(null));
    }

    @GetMapping("/{id}")
    public OpportunityDtos.OpportunityDetail detail(@PathVariable Long id) {
        OpportunityDtos.OpportunityDetail detail = queryService.detail(id);
        currentUserProvider.currentUser()
                .ifPresent(user -> recentlyViewedService.recordView(user, id));
        return detail;
    }

    @PostMapping("/{id}/match")
    public MatchDtos.MatchResponse match(@PathVariable Long id) {
        return matchService.evaluate(currentUserProvider.requireUser(), id);
    }
}
