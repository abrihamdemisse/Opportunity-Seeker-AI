package com.dbu.opportunityseeker.domain.model;

import com.dbu.opportunityseeker.domain.enums.ExperienceLevel;
import com.dbu.opportunityseeker.domain.enums.OpportunityMode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "individual_profiles")
@Getter
@Setter
@NoArgsConstructor
public class IndividualProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "education_level", length = 80)
    private String educationLevel;

    @Column(name = "field_of_study", length = 120)
    private String fieldOfStudy;

    @Column(length = 160)
    private String institution;

    @Column(name = "graduation_year")
    private Integer graduationYear;

    @Column(name = "years_experience")
    private Integer yearsExperience;

    @Enumerated(EnumType.STRING)
    @Column(name = "experience_level", length = 20)
    private ExperienceLevel experienceLevel;

    @Column(name = "career_goals", columnDefinition = "text")
    private String careerGoals;

    @Column(name = "preferred_location", length = 120)
    private String preferredLocation;

    @Enumerated(EnumType.STRING)
    @Column(name = "preferred_mode", length = 20)
    private OpportunityMode preferredMode;

    @Column(name = "available_hours_per_week")
    private Integer availableHoursPerWeek;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    @PreUpdate
    void touch() {
        updatedAt = Instant.now();
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof IndividualProfile profile) || id == null) {
            return false;
        }
        return id.equals(profile.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
