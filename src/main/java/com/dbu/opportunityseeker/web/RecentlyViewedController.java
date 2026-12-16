package com.dbu.opportunityseeker.web;

import com.dbu.opportunityseeker.domain.model.User;
import com.dbu.opportunityseeker.security.CurrentUserProvider;
import com.dbu.opportunityseeker.service.RecentlyViewedService;
import com.dbu.opportunityseeker.web.dto.CommonDtos;
import com.dbu.opportunityseeker.web.dto.OpportunityDtos;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/recently-viewed")
public class RecentlyViewedController {

    private final RecentlyViewedService recentlyViewedService;
    private final CurrentUserProvider currentUserProvider;

    public RecentlyViewedController(RecentlyViewedService recentlyViewedService,
                                    CurrentUserProvider currentUserProvider) {
        this.recentlyViewedService = recentlyViewedService;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping
    public List<OpportunityDtos.OpportunitySummary> list() {
        return recentlyViewedService.list(currentUserProvider.requireUser());
    }

    @DeleteMapping("/{opportunityId}")
    public CommonDtos.MessageResponse remove(@PathVariable Long opportunityId) {
        User user = currentUserProvider.requireUser();
        recentlyViewedService.remove(user, opportunityId);
        return new CommonDtos.MessageResponse("The opportunity was removed from recently viewed.");
    }

    @DeleteMapping
    public CommonDtos.MessageResponse clear() {
        User user = currentUserProvider.requireUser();
        recentlyViewedService.clear(user);
        return new CommonDtos.MessageResponse("Recently viewed history was cleared.");
    }
}
