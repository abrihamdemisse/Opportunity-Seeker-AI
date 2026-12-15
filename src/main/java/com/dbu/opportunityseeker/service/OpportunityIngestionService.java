package com.dbu.opportunityseeker.service;

import com.dbu.opportunityseeker.domain.enums.AccessStatus;
import com.dbu.opportunityseeker.domain.enums.DataOrigin;
import com.dbu.opportunityseeker.domain.enums.ExtractionStatus;
import com.dbu.opportunityseeker.domain.enums.OpportunityStatus;
import com.dbu.opportunityseeker.domain.enums.OpportunityType;
import com.dbu.opportunityseeker.domain.model.Opportunity;
import com.dbu.opportunityseeker.domain.model.OpportunityRequirement;
import com.dbu.opportunityseeker.domain.model.OpportunitySkill;
import com.dbu.opportunityseeker.domain.model.OpportunitySource;
import com.dbu.opportunityseeker.domain.model.Skill;
import com.dbu.opportunityseeker.domain.repository.OpportunityRepository;
import com.dbu.opportunityseeker.domain.repository.OpportunityRequirementRepository;
import com.dbu.opportunityseeker.domain.repository.OpportunitySkillRepository;
import com.dbu.opportunityseeker.domain.repository.OpportunitySourceRepository;
import com.dbu.opportunityseeker.domain.repository.SkillRepository;
import com.dbu.opportunityseeker.integration.fetch.FetchedPage;
import com.dbu.opportunityseeker.integration.search.SearchHit;
import com.dbu.opportunityseeker.service.extraction.ExtractionOutcome;
import com.dbu.opportunityseeker.service.extraction.ValidatedExtraction;
import com.dbu.opportunityseeker.util.Texts;
import com.dbu.opportunityseeker.util.UrlNormalizer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Stores validated opportunities and source provenance (FR-09, FR-10, FR-12).
 * Known values are never overwritten with null, and every stored record keeps at least one source URL.
 */
@Service
public class OpportunityIngestionService {

    private final OpportunityRepository opportunityRepository;
    private final OpportunitySourceRepository sourceRepository;
    private final OpportunitySkillRepository opportunitySkillRepository;
    private final OpportunityRequirementRepository requirementRepository;
    private final SkillRepository skillRepository;

    public OpportunityIngestionService(OpportunityRepository opportunityRepository,
                                       OpportunitySourceRepository sourceRepository,
                                       OpportunitySkillRepository opportunitySkillRepository,
                                       OpportunityRequirementRepository requirementRepository,
                                       SkillRepository skillRepository) {
        this.opportunityRepository = opportunityRepository;
        this.sourceRepository = sourceRepository;
        this.opportunitySkillRepository = opportunitySkillRepository;
        this.requirementRepository = requirementRepository;
        this.skillRepository = skillRepository;
    }

    @Transactional
    public Opportunity store(SearchHit hit, FetchedPage page, ExtractionOutcome outcome) {
        String canonical = requireCanonical(hit, page);
        Opportunity opportunity = opportunityRepository.findByCanonicalUrl(canonical)
                .orElseGet(() -> newOpportunity(canonical, hit, page));

        if (outcome.extraction() != null) {
            apply(opportunity, outcome.extraction());
        }
        attachSource(opportunity, hit, page, outcome.status(), page == null ? null : page.error());
        return opportunityRepository.save(opportunity);
    }

    /** A page that could not be read is still stored with its snippet and marked partial (FR-07). */
    @Transactional
    public Opportunity storeWithoutPage(SearchHit hit, String reason) {
        String canonical = requireCanonical(hit, null);
        Opportunity opportunity = opportunityRepository.findByCanonicalUrl(canonical)
                .orElseGet(() -> newOpportunity(canonical, hit, null));
        attachSource(opportunity, hit, null, ExtractionStatus.PARTIAL, reason);
        return opportunityRepository.save(opportunity);
    }

    @Transactional
    public Opportunity attachAdditionalSource(Opportunity opportunity, SearchHit hit, FetchedPage page,
                                              ExtractionStatus status) {
        // Reload inside this transaction so the lazy sources collection is managed.
        Opportunity managed = opportunity.getId() == null
                ? opportunity
                : opportunityRepository.findById(opportunity.getId()).orElse(opportunity);
        attachSource(managed, hit, page, status, page == null ? null : page.error());
        return opportunityRepository.save(managed);
    }

    @Transactional(readOnly = true)
    public Optional<Opportunity> findLikelyDuplicate(ValidatedExtraction extraction) {
        if (extraction.title() == null || extraction.organizationName() == null) {
            return Optional.empty();
        }
        return opportunityRepository
                .findByTitleIgnoreCaseAndOrganizationNameIgnoreCase(extraction.title(), extraction.organizationName())
                .stream()
                // Business rule 10: only merge when the deadline does not indicate a distinct listing.
                .filter(existing -> Objects.equals(existing.getDeadline(), extraction.deadline()))
                .findFirst();
    }

    private Opportunity newOpportunity(String canonical, SearchHit hit, FetchedPage page) {
        Opportunity opportunity = new Opportunity();
        opportunity.setCanonicalUrl(canonical);
        String title = Texts.truncate(Texts.trimToNull(hit.title()), 300);
        if (title == null && page != null) {
            title = Texts.truncate(page.htmlTitle(), 300);
        }
        opportunity.setTitle(title == null ? "Untitled opportunity" : title);
        opportunity.setDataOrigin(DataOrigin.LIVE);
        opportunity.setOpportunityType(OpportunityType.OTHER);
        opportunity.setStatus(OpportunityStatus.UNKNOWN);
        return opportunityRepository.save(opportunity);
    }

    private void apply(Opportunity opportunity, ValidatedExtraction extraction) {
        if (extraction.title() != null) {
            opportunity.setTitle(extraction.title());
        }
        if (extraction.organizationName() != null) {
            opportunity.setOrganizationName(extraction.organizationName());
        }
        if (extraction.opportunityType() != null && extraction.opportunityType() != OpportunityType.OTHER) {
            opportunity.setOpportunityType(extraction.opportunityType());
        }
        if (extraction.description() != null) {
            opportunity.setDescription(extraction.description());
        }
        if (extraction.eligibilitySummary() != null) {
            opportunity.setEligibilitySummary(extraction.eligibilitySummary());
        }
        if (extraction.educationLevel() != null) {
            opportunity.setEducationLevel(extraction.educationLevel());
        }
        if (extraction.fieldOfStudy() != null) {
            opportunity.setFieldOfStudy(extraction.fieldOfStudy());
        }
        if (extraction.minYearsExperience() != null) {
            opportunity.setMinYearsExperience(extraction.minYearsExperience());
        }
        if (extraction.experienceLevel() != null) {
            opportunity.setExperienceLevel(extraction.experienceLevel());
        }
        if (extraction.location() != null) {
            opportunity.setLocation(extraction.location());
        }
        if (extraction.mode() != null) {
            opportunity.setMode(extraction.mode());
        }
        if (extraction.deadline() != null) {
            opportunity.setDeadline(extraction.deadline());
        }
        if (extraction.applicationUrl() != null) {
            opportunity.setApplicationUrl(extraction.applicationUrl());
        }
        if (extraction.weeklyHours() != null) {
            opportunity.setWeeklyHours(extraction.weeklyHours());
        }
        opportunity.setStatus(opportunity.getDeadline() == null
                ? OpportunityStatus.UNKNOWN
                : opportunity.getDeadline().isBefore(LocalDate.now())
                ? OpportunityStatus.EXPIRED : OpportunityStatus.ACTIVE);

        replaceSkills(opportunity, extraction.skills());
        replaceRequirements(opportunity, extraction.requirements());
    }

    private void replaceSkills(Opportunity opportunity, List<ValidatedExtraction.SkillSpec> specs) {
        opportunitySkillRepository.deleteByOpportunityId(opportunity.getId());
        for (ValidatedExtraction.SkillSpec spec : specs) {
            String token = Texts.normalizeToken(spec.name());
            if (token == null || token.isBlank()) {
                continue;
            }
            Skill skill = skillRepository.findByNormalizedName(token)
                    .orElseGet(() -> skillRepository.save(new Skill(Texts.truncate(spec.name(), 80), token)));
            opportunitySkillRepository.save(new OpportunitySkill(opportunity, skill, spec.level()));
        }
    }

    private void replaceRequirements(Opportunity opportunity, List<ValidatedExtraction.RequirementSpec> specs) {
        opportunity.getRequirements().clear();
        for (ValidatedExtraction.RequirementSpec spec : specs) {
            opportunity.addRequirement(new OpportunityRequirement(
                    opportunity, spec.text(), spec.type(), spec.mandatory()));
        }
    }

    private void attachSource(Opportunity opportunity, SearchHit hit, FetchedPage page,
                              ExtractionStatus status, String accessNote) {
        String sourceUrl = page != null && page.accessible() ? hit.url() : hit.url();
        OpportunitySource source = sourceRepository
                .findByOpportunityIdAndSourceUrl(opportunity.getId(), sourceUrl)
                .orElseGet(() -> {
                    OpportunitySource created = new OpportunitySource();
                    created.setOpportunity(opportunity);
                    created.setSourceUrl(sourceUrl);
                    return created;
                });
        source.setSourceName(hit.providerName() + " (" + (UrlNormalizer.hostOf(urlSafe(hit))) + ")");
        source.setSnippet(Texts.truncate(hit.snippet(), 1000));
        source.setAccessStatus(page == null ? AccessStatus.UNREACHABLE
                : page.accessible() ? AccessStatus.OK : AccessStatus.UNREACHABLE);
        source.setExtractionStatus(status);
        source.setLastCheckedAt(java.time.Instant.now());
        if (accessNote != null && !accessNote.isBlank()) {
            source.setSnippet(Texts.truncate(hit.snippet() + " — " + accessNote, 1000));
        }
        sourceRepository.save(source);
        if (!opportunity.getSources().contains(source)) {
            opportunity.getSources().add(source);
        }
    }

    private String urlSafe(SearchHit hit) {
        return Objects.toString(hit.url(), "");
    }

    private String requireCanonical(SearchHit hit, FetchedPage page) {
        String canonical = UrlNormalizer.canonicalize(hit.url());
        if (canonical == null) {
            canonical = page != null ? UrlNormalizer.canonicalize(page.url()) : null;
        }
        if (canonical == null) {
            throw new IllegalArgumentException("The search result has no valid URL.");
        }
        return canonical;
    }
}
