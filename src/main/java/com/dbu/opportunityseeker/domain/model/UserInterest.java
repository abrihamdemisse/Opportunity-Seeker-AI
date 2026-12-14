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
@Table(name = "user_interests")
@Getter
@Setter
@NoArgsConstructor
public class UserInterest {

    @EmbeddedId
    private UserInterestId id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("userId")
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("interestId")
    @JoinColumn(name = "interest_id")
    private Interest interest;

    public UserInterest(User user, Interest interest) {
        this.id = new UserInterestId(user.getId(), interest.getId());
        this.user = user;
        this.interest = interest;
    }

    @Embeddable
    @Getter
    @Setter
    @NoArgsConstructor
    public static class UserInterestId implements Serializable {

        @Column(name = "user_id")
        private Long userId;

        @Column(name = "interest_id")
        private Long interestId;

        public UserInterestId(Long userId, Long interestId) {
            this.userId = userId;
            this.interestId = interestId;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof UserInterestId that)) {
                return false;
            }
            return Objects.equals(userId, that.userId) && Objects.equals(interestId, that.interestId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(userId, interestId);
        }
    }
}
