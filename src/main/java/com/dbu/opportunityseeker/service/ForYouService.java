package com.dbu.opportunityseeker.service;

import com.dbu.opportunityseeker.domain.enums.OpportunityType;
import com.dbu.opportunityseeker.domain.model.ForYouDailyEntry;
import com.dbu.opportunityseeker.domain.model.Opportunity;
import com.dbu.opportunityseeker.domain.repository.ForYouDailyRepository;
import com.dbu.opportunityseeker.domain.repository.OpportunityRepository;
import com.dbu.opportunityseeker.domain.repository.UserRepository;
import com.dbu.opportunityseeker.error.ApiException;
import com.dbu.opportunityseeker.util.OpportunityUrlFilter;
import com.dbu.opportunityseeker.util.OrganizationTypes;
import com.dbu.opportunityseeker.web.dto.CommonDtos;
import com.dbu.opportunityseeker.web.dto.ProfileDtos;
import com.dbu.opportunityseeker.web.dto.SearchDtos;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Keeps one "For you" list per user per day in the database. Loading the page reads the saved list;
 * a refresh runs a new search and ignores records already shown today.
 */
@Service
public class ForYouService {

    private static final int RESULT_LIMIT = 20;
    private static final int MAX_QUERY_LENGTH = 200;

    private final ForYouDailyRepository dailyRepository;
    private final OpportunityRepository opportunityRepository;
    private final UserRepository userRepository;
    private final ProfileService profileService;
    private final OpportunityDiscoveryService discoveryService;
    private final OpportunityQueryService queryService;
    private final OpportunityResultAssembler resultAssembler;
    private final ConcurrentHashMap<Long, Object> locks = new ConcurrentHashMap<>();

    public ForYouService(ForYouDailyRepository dailyRepository,
                         OpportunityRepository opportunityRepository,
                         UserRepository userRepository,
                         ProfileService profileService,
                         OpportunityDiscoveryService discoveryService,
                         OpportunityQueryService queryService,
                         OpportunityResultAssembler resultAssembler) {
        this.dailyRepository = dailyRepository;
        this.opportunityRepository = opportunityRepository;
        this.userRepository = userRepository;
        this.profileService = profileService;
        this.discoveryService = discoveryService;
        this.queryService = queryService;
        this.resultAssembler = resultAssembler;
    }

    /** Today's saved list. Builds it once with a live search when no list exists for today. */
    public SearchDtos.ForYouResponse getToday(com.dbu.opportunityseeker.domain.model.User user) {
        LocalDate today = LocalDate.now();
        synchronized (lockFor(user.getId())) {
            List<ForYouDailyEntry> entries = todayEntries(user.getId(), today);
            if (!entries.isEmpty()) {
                return toResponse(today, true, 0, entries, List.of(), user);
            }
            return generate(user, today, List.of());
        }
    }

    /** Searches again today, skipping every record already shown today, and adds the new ones. */
    public SearchDtos.ForYouResponse refresh(com.dbu.opportunityseeker.domain.model.User user) {
        LocalDate today = LocalDate.now();
        synchronized (lockFor(user.getId())) {
            List<ForYouDailyEntry> entries = todayEntries(user.getId(), today);
            List<Long> seenIds = entries.stream().map(entry -> entry.getOpportunity().getId()).toList();
            return generate(user, today, seenIds);
        }
    }

    private SearchDtos.ForYouResponse generate(com.dbu.opportunityseeker.domain.model.User user,
                                               LocalDate today, List<Long> seenIds) {
        Set<Long> seen = new HashSet<>(seenIds);
        Set<String> excludedUrls = new HashSet<>();
        if (!seenIds.isEmpty()) {
            opportunityRepository.findAllById(seenIds)
                    .forEach(opportunity -> excludedUrls.add(opportunity.getCanonicalUrl()));
        }

        ProfileDtos.ProfileResponse profile = profileService.getProfile(user);
        SearchDtos.SearchRequest request = buildRequest(profile, user);
        List<SearchDtos.SearchResultView> candidates = new ArrayList<>();
        List<String> notices = new ArrayList<>();

        if (request != null) {
            SearchDtos.SearchResponse search = discoveryService.search(request, user, excludedUrls);
            candidates.addAll(search.results());
            notices.addAll(search.notices());
        } else {
            CommonDtos.PageResponse<SearchDtos.SearchResultView> page =
                    queryService.browse(null, null, null, null, null, 0, 50, user);
            candidates.addAll(page.items());
            if (candidates.isEmpty()) {
                notices.add("No opportunities are available yet. Complete your profile and search live.");
            }
        }

        Map<Long, SearchDtos.SearchResultView> fresh = new LinkedHashMap<>();
        for (SearchDtos.SearchResultView item : candidates) {
            if (item.opportunity() == null || item.opportunity().id() == null) {
                continue;
            }
            Long id = item.opportunity().id();
            if (seen.contains(id)) {
                continue;
            }
            if (OpportunityUrlFilter.isProfileOrPersonPage(item.opportunity().sourceUrl())) {
                continue;
            }
            if (item.opportunity().opportunityType() == OpportunityType.OTHER) {
                continue;
            }
            if (!OrganizationTypes.allows(user, item.opportunity().opportunityType())) {
                continue;
            }
            fresh.putIfAbsent(id, item);
            if (fresh.size() >= RESULT_LIMIT) {
                break;
            }
        }
        if (fresh.isEmpty() && request == null) {
            notices.add("No new stored opportunities are available today.");
        }

        List<ForYouDailyEntry> existing = todayEntries(user.getId(), today);
        int position = existing.stream().mapToInt(ForYouDailyEntry::getPosition).max().orElse(-1) + 1;
        List<ForYouDailyEntry> created = new ArrayList<>();
        for (Long opportunityId : fresh.keySet()) {
            ForYouDailyEntry entry = new ForYouDailyEntry();
            entry.setUser(userRepository.getReferenceById(user.getId()));
            entry.setForDate(today);
            entry.setOpportunity(opportunityRepository.getReferenceById(opportunityId));
            entry.setPosition(position++);
            created.add(entry);
        }
        if (!created.isEmpty()) {
            dailyRepository.saveAll(created);
        }

        List<ForYouDailyEntry> allToday = todayEntries(user.getId(), today);
        return toResponse(today, false, created.size(), allToday, notices, user);
    }

    private SearchDtos.ForYouResponse toResponse(LocalDate today, boolean cached, int addedCount,
                                                 List<ForYouDailyEntry> entries, List<String> notices,
                                                 com.dbu.opportunityseeker.domain.model.User user) {
        List<SearchDtos.SearchResultView> results = new ArrayList<>();
        for (ForYouDailyEntry entry : entries) {
            if (OpportunityUrlFilter.isProfileOrPersonPage(entry.getOpportunity().getCanonicalUrl())) {
                // Old record from before profile pages were filtered out; do not show it.
                continue;
            }
            if (entry.getOpportunity().getOpportunityType() == OpportunityType.OTHER) {
                // Other-type records are profile pages and other non-opportunity pages; never show them.
                continue;
            }
            if (!OrganizationTypes.allows(user, entry.getOpportunity().getOpportunityType())) {
                // Organization accounts only see partnership, event, grant and research records.
                continue;
            }
            try {
                results.add(resultAssembler.toSearchResult(entry.getOpportunity().getId(), user));
            } catch (ApiException ignored) {
                // The record was removed; skip it.
            }
        }
        return new SearchDtos.ForYouResponse(today, cached, addedCount, results, notices, Instant.now());
    }

    private List<ForYouDailyEntry> todayEntries(Long userId, LocalDate today) {
        return dailyRepository.findByUserIdAndForDateOrderByPositionAscIdAsc(userId, today);
    }

    private SearchDtos.SearchRequest buildRequest(ProfileDtos.ProfileResponse profile,
                                                  com.dbu.opportunityseeker.domain.model.User user) {
        if (profile == null) {
            return null;
        }
        List<String> terms = new ArrayList<>();
        if (profile.skills() != null) {
            profile.skills().forEach(skill -> {
                if (skill != null && skill.name() != null) {
                    terms.add(skill.name());
                }
            });
        }
        if (profile.interests() != null) {
            profile.interests().forEach(interest -> {
                if (interest != null) {
                    terms.add(interest);
                }
            });
        }
        if (profile.fieldOfStudy() != null) {
            terms.add(profile.fieldOfStudy());
        }
        if (profile.careerGoals() != null) {
            terms.add(profile.careerGoals());
        }
        Set<String> seen = new HashSet<>();
        List<String> unique = new ArrayList<>();
        for (String term : terms) {
            String key = term.trim().toLowerCase(Locale.ROOT);
            if (key.isEmpty() || !seen.add(key)) {
                continue;
            }
            unique.add(term.trim());
            if (unique.size() >= 8) {
                break;
            }
        }
        String query = String.join(" ", unique).trim();
        if (query.isEmpty()) {
            return null;
        }
        if (query.length() > MAX_QUERY_LENGTH) {
            query = query.substring(0, MAX_QUERY_LENGTH).trim();
        }
        OpportunityType type = null;
        if (profile.preferredTypes() != null) {
            type = profile.preferredTypes().stream()
                    .filter(candidate -> OrganizationTypes.allows(user, candidate))
                    .findFirst()
                    .orElse(null);
        }
        return new SearchDtos.SearchRequest(query, type, profile.preferredLocation(),
                profile.preferredMode(), null, 0, RESULT_LIMIT);
    }

    private Object lockFor(Long userId) {
        return locks.computeIfAbsent(userId, ignored -> new Object());
    }
}
