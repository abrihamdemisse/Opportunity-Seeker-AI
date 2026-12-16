package com.dbu.opportunityseeker.service;

import com.dbu.opportunityseeker.domain.enums.OpportunityType;
import com.dbu.opportunityseeker.domain.model.Opportunity;
import com.dbu.opportunityseeker.domain.model.RecentlyViewed;
import com.dbu.opportunityseeker.domain.model.User;
import com.dbu.opportunityseeker.domain.repository.RecentlyViewedRepository;
import com.dbu.opportunityseeker.web.dto.OpportunityDtos;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Service
public class RecentlyViewedService {

    private static final int MAX_ITEMS = 10;

    private final RecentlyViewedRepository repository;
    private final OpportunityQueryService opportunityQueryService;
    private final OpportunityMapper mapper;

    public RecentlyViewedService(RecentlyViewedRepository repository,
                                 OpportunityQueryService opportunityQueryService,
                                 OpportunityMapper mapper) {
        this.repository = repository;
        this.opportunityQueryService = opportunityQueryService;
        this.mapper = mapper;
    }

    @Transactional
    public void recordView(User user, Long opportunityId) {
        Opportunity opportunity = opportunityQueryService.requireOpportunity(opportunityId);
        if (opportunity.getOpportunityType() == OpportunityType.OTHER) {
            return;
        }
        Instant now = Instant.now();
        RecentlyViewed viewed = repository.findByUserIdAndOpportunityId(user.getId(), opportunityId)
                .orElseGet(() -> {
                    RecentlyViewed created = new RecentlyViewed();
                    created.setUser(user);
                    created.setOpportunity(opportunity);
                    return created;
                });
        viewed.setViewedAt(now);
        repository.save(viewed);

        List<RecentlyViewed> all = repository.findByUserIdOrderByViewedAtDesc(user.getId());
        if (all.size() > MAX_ITEMS) {
            repository.deleteAll(all.subList(MAX_ITEMS, all.size()));
        }
    }

    @Transactional(readOnly = true)
    public List<OpportunityDtos.OpportunitySummary> list(User user) {
        LocalDate today = LocalDate.now();
        return repository.findByUserIdOrderByViewedAtDesc(user.getId()).stream()
                .map(RecentlyViewed::getOpportunity)
                .filter(opportunity -> opportunity.getOpportunityType() != OpportunityType.OTHER)
                .limit(MAX_ITEMS)
                .map(opportunity -> mapper.toSummary(opportunity, today))
                .toList();
    }

    @Transactional
    public void remove(User user, Long opportunityId) {
        repository.deleteByUserIdAndOpportunityId(user.getId(), opportunityId);
    }

    @Transactional
    public void clear(User user) {
        repository.deleteByUserId(user.getId());
    }
}
