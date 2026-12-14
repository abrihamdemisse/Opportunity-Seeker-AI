package com.dbu.opportunityseeker.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Objects;

@Entity
@Table(name = "organization_capabilities")
@Getter
@Setter
@NoArgsConstructor
public class OrganizationCapability {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organization_profile_id", nullable = false)
    private OrganizationProfile organizationProfile;

    @Column(name = "capability_name", nullable = false, length = 120)
    private String capabilityName;

    @Column(columnDefinition = "text")
    private String description;

    public OrganizationCapability(OrganizationProfile organizationProfile, String capabilityName) {
        this.organizationProfile = organizationProfile;
        this.capabilityName = capabilityName;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof OrganizationCapability capability) || id == null) {
            return false;
        }
        return id.equals(capability.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
