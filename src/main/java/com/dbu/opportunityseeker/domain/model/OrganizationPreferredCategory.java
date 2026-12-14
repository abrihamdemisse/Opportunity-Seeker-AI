package com.dbu.opportunityseeker.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.util.Objects;

@Entity
@Table(name = "organization_preferred_categories")
@Getter
@Setter
@NoArgsConstructor
public class OrganizationPreferredCategory {

    @EmbeddedId
    private PreferredCategoryId id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("organizationProfileId")
    @JoinColumn(name = "organization_profile_id")
    private OrganizationProfile organizationProfile;

    public OrganizationPreferredCategory(OrganizationProfile organizationProfile, String opportunityType) {
        this.id = new PreferredCategoryId(organizationProfile.getId(), opportunityType);
        this.organizationProfile = organizationProfile;
    }

    @Embeddable
    @Getter
    @Setter
    @NoArgsConstructor
    public static class PreferredCategoryId implements Serializable {

        @Column(name = "organization_profile_id")
        private Long organizationProfileId;

        @Column(name = "opportunity_type", length = 40)
        private String opportunityType;

        public PreferredCategoryId(Long organizationProfileId, String opportunityType) {
            this.organizationProfileId = organizationProfileId;
            this.opportunityType = opportunityType;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof PreferredCategoryId that)) {
                return false;
            }
            return Objects.equals(organizationProfileId, that.organizationProfileId)
                    && Objects.equals(opportunityType, that.opportunityType);
        }

        @Override
        public int hashCode() {
            return Objects.hash(organizationProfileId, opportunityType);
        }
    }
}
