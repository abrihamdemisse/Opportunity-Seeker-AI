package com.dbu.opportunityseeker.domain.repository;

import com.dbu.opportunityseeker.domain.model.SearchHistory;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SearchHistoryRepository extends JpaRepository<SearchHistory, Long> {
}
