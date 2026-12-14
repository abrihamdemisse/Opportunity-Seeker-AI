package com.dbu.opportunityseeker.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "search_history")
@Getter
@Setter
@NoArgsConstructor
public class SearchHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "query_text", nullable = false, length = 300)
    private String queryText;

    @Column(name = "category_filter", length = 40)
    private String categoryFilter;

    @Column(name = "location_filter", length = 160)
    private String locationFilter;

    @Column(name = "searched_at", nullable = false)
    private Instant searchedAt;

    @Column(name = "result_count", nullable = false)
    private int resultCount;

    @PrePersist
    void onCreate() {
        searchedAt = Instant.now();
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof SearchHistory history) || id == null) {
            return false;
        }
        return id.equals(history.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
