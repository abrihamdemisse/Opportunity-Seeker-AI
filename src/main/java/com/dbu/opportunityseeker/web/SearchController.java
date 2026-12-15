package com.dbu.opportunityseeker.web;

import com.dbu.opportunityseeker.security.CurrentUserProvider;
import com.dbu.opportunityseeker.service.OpportunityDiscoveryService;
import com.dbu.opportunityseeker.web.dto.SearchDtos;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/search")
public class SearchController {

    private final OpportunityDiscoveryService discoveryService;
    private final CurrentUserProvider currentUserProvider;

    public SearchController(OpportunityDiscoveryService discoveryService,
                            CurrentUserProvider currentUserProvider) {
        this.discoveryService = discoveryService;
        this.currentUserProvider = currentUserProvider;
    }

    @PostMapping
    public SearchDtos.SearchResponse search(@Valid @RequestBody SearchDtos.SearchRequest request) {
        return discoveryService.search(request, currentUserProvider.currentUser().orElse(null));
    }
}
