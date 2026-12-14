package com.dbu.opportunityseeker.domain.model;

import com.dbu.opportunityseeker.domain.enums.DataOrigin;
import com.dbu.opportunityseeker.domain.enums.OpportunityMode;
import com.dbu.opportunityseeker.domain.enums.OpportunityStatus;
import com.dbu.opportunityseeker.domain.enums.OpportunityType;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "opportunities")
@Getter
@Setter
@NoArgsConstructor
public class Opportunity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "canonical_url", nullable = false, unique = true, length = 1024)
    private String canonicalUrl;

    @Column(nullable = false, length = 300)
    private String title;

    @Column(name = "organization_name", length = 200)
    private String organizationName;

    @Enumerated(EnumType.STRING)
    @Column(name = "opportunity_type", nullable = false, length = 40)
    private OpportunityType opportunityType = OpportunityType.OTHER;

    @Column(columnDefinition = "text")
    private String description;

    @Column(length = 160)
    private String location;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OpportunityMode mode = OpportunityMode.UNKNOWN;

    private LocalDate deadline;

    @Column(name = "application_url", length = 1024)
    private String applicationUrl;

    @Column(name = "eligibility_summary", columnDefinition = "text")
    private String eligibilitySummary;

    @Column(name = "education_level", length = 80)
    private String educationLevel;

    @Column(name = "field_of_study", length = 120)
    private String fieldOfStudy;

    @Column(name = "min_years_experience")
    private Integer minYearsExperience;

    @Column(name = "experience_level", length = 20)
    private String experienceLevel;

    @Column(name = "weekly_hours")
    private Integer weeklyHours;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OpportunityStatus status = OpportunityStatus.UNKNOWN;

    @Enumerated(EnumType.STRING)
    @Column(name = "data_origin", nullable = false, length = 10)
    private DataOrigin dataOrigin = DataOrigin.LIVE;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @OneToMany(mappedBy = "opportunity", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("id ASC")
    private List<OpportunitySource> sources = new ArrayList<>();

    @OneToMany(mappedBy = "opportunity", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("id ASC")
    private List<OpportunityRequirement> requirements = new ArrayList<>();

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public void addSource(OpportunitySource source) {
        sources.add(source);
        source.setOpportunity(this);
    }

    public void addRequirement(OpportunityRequirement requirement) {
        requirements.add(requirement);
        requirement.setOpportunity(this);
    }

    /**
     * Business rule 2: an opportunity without a confirmed deadline is never labelled expired,
     * and a deadline in the past marks the record expired.
     */
    public OpportunityStatus effectiveStatus(LocalDate today) {
        if (deadline == null) {
            return status == OpportunityStatus.CLOSED ? OpportunityStatus.CLOSED : OpportunityStatus.UNKNOWN;
        }
        if (deadline.isBefore(today)) {
            return OpportunityStatus.EXPIRED;
        }
        return status == OpportunityStatus.CLOSED ? OpportunityStatus.CLOSED : OpportunityStatus.ACTIVE;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Opportunity opportunity) || id == null) {
            return false;
        }
        return id.equals(opportunity.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
