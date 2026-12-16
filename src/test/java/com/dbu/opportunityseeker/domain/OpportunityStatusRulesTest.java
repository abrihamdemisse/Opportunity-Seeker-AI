package com.dbu.opportunityseeker.domain;

import com.dbu.opportunityseeker.domain.enums.OpportunityStatus;
import com.dbu.opportunityseeker.domain.model.Opportunity;
import com.dbu.opportunityseeker.service.DeadlineStates;
import com.dbu.opportunityseeker.util.UrlNormalizer;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class OpportunityStatusRulesTest {

    @Test
    void opportunityWithoutDeadlineIsNeverExpired() {
        Opportunity opportunity = new Opportunity();
        opportunity.setDeadline(null);

        assertThat(opportunity.effectiveStatus(LocalDate.now())).isEqualTo(OpportunityStatus.UNKNOWN);
        assertThat(DeadlineStates.of(null, LocalDate.now())).isEqualTo("NO_DEADLINE");
    }

    @Test
    void pastDeadlineIsExpiredAndNearDeadlineIsDueSoon() {
        Opportunity opportunity = new Opportunity();
        opportunity.setDeadline(LocalDate.now().minusDays(1));

        assertThat(opportunity.effectiveStatus(LocalDate.now())).isEqualTo(OpportunityStatus.EXPIRED);
        assertThat(DeadlineStates.of(LocalDate.now().plusDays(3), LocalDate.now())).isEqualTo("DUE_SOON");
        assertThat(DeadlineStates.of(LocalDate.now().plusDays(30), LocalDate.now())).isEqualTo("OPEN");
    }

    @Test
    void canonicalUrlRemovesTrackingAndFragments() {
        String first = UrlNormalizer.canonicalize(
                "https://www.example.org/opportunities/java/?utm_source=news&id=7#apply");
        String second = UrlNormalizer.canonicalize("http://example.org/opportunities/java?id=7");

        assertThat(first).isEqualTo("https://example.org/opportunities/java?id=7");
        assertThat(second).isEqualTo(first);
    }

    @Test
    void invalidUrlsAreRejected() {
        assertThat(UrlNormalizer.canonicalize("javascript:alert(1)")).isNull();
        assertThat(UrlNormalizer.canonicalize("not a url")).isNull();
        assertThat(UrlNormalizer.isHttpUrl("ftp://example.org")).isFalse();
    }
}
