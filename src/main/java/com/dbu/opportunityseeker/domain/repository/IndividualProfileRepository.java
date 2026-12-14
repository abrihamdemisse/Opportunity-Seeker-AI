package com.dbu.opportunityseeker.domain.repository;

import com.dbu.opportunityseeker.domain.model.IndividualProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface IndividualProfileRepository extends JpaRepository<IndividualProfile, Long> {

    Optional<IndividualProfile> findByUserId(Long userId);
}
