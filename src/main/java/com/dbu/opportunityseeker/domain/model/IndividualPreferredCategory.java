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
@Table(name = "individual_preferred_categories")
@Getter
@Setter
@NoArgsConstructor
public class IndividualPreferredCategory {

    @EmbeddedId
    private IndividualPreferredCategoryId id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("individualProfileId")
    @JoinColumn(name = "individual_profile_id")
    private IndividualProfile individualProfile;

    public IndividualPreferredCategory(IndividualProfile individualProfile, String opportunityType) {
        this.id = new IndividualPreferredCategoryId(individualProfile.getId(), opportunityType);
        this.individualProfile = individualProfile;
    }

    @Embeddable
    @Getter
    @Setter
    @NoArgsConstructor
    public static class IndividualPreferredCategoryId implements Serializable {

        @Column(name = "individual_profile_id")
        private Long individualProfileId;

        @Column(name = "opportunity_type", length = 40)
        private String opportunityType;

        public IndividualPreferredCategoryId(Long individualProfileId, String opportunityType) {
            this.individualProfileId = individualProfileId;
            this.opportunityType = opportunityType;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof IndividualPreferredCategoryId that)) {
                return false;
            }
            return Objects.equals(individualProfileId, that.individualProfileId)
                    && Objects.equals(opportunityType, that.opportunityType);
        }

        @Override
        public int hashCode() {
            return Objects.hash(individualProfileId, opportunityType);
        }
    }
}
