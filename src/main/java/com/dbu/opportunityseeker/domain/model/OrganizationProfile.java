package com.dbu.opportunityseeker.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
@Table(name = "organization_profiles")
@Getter
@Setter
@NoArgsConstructor
public class OrganizationProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "organization_name", nullable = false, length = 160)
    private String organizationName;

    @Column(length = 120)
    private String sector;

    @Column(columnDefinition = "text")
    private String description;

    @Column(columnDefinition = "text")
    private String goals;

    @Column(columnDefinition = "text")
    private String needs;

    @Column(length = 255)
    private String website;

    @Column(length = 120)
    private String location;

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
        if (!(other instanceof OrganizationProfile profile) || id == null) {
            return false;
        }
        return id.equals(profile.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
