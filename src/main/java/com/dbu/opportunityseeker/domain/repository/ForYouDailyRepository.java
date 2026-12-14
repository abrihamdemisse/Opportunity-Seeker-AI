package com.dbu.opportunityseeker.domain.repository;

import com.dbu.opportunityseeker.domain.model.ForYouDailyEntry;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface ForYouDailyRepository extends JpaRepository<ForYouDailyEntry, Long> {

    /** Loads each entry with its opportunity so callers can read opportunity fields outside a transaction. */
    @EntityGraph(attributePaths = {"opportunity"})
    List<ForYouDailyEntry> findByUserIdAndForDateOrderByPositionAscIdAsc(Long userId, LocalDate forDate);
}
