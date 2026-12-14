package com.dbu.opportunityseeker.domain.repository;

import com.dbu.opportunityseeker.domain.model.ApplicationNote;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ApplicationNoteRepository extends JpaRepository<ApplicationNote, Long> {

    Optional<ApplicationNote> findByIdAndSavedOpportunityUserId(Long id, Long userId);
}
