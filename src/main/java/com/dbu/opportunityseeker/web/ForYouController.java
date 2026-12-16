package com.dbu.opportunityseeker.web;

import com.dbu.opportunityseeker.security.CurrentUserProvider;
import com.dbu.opportunityseeker.service.ForYouService;
import com.dbu.opportunityseeker.web.dto.SearchDtos;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/for-you")
public class ForYouController {

    private final ForYouService forYouService;
    private final CurrentUserProvider currentUserProvider;

    public ForYouController(ForYouService forYouService, CurrentUserProvider currentUserProvider) {
        this.forYouService = forYouService;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping
    public SearchDtos.ForYouResponse today() {
        return forYouService.getToday(currentUserProvider.requireUser());
    }

    @PostMapping("/refresh")
    public SearchDtos.ForYouResponse refresh() {
        return forYouService.refresh(currentUserProvider.requireUser());
    }
}
