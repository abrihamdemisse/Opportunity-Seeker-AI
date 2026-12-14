package com.dbu.opportunityseeker.domain.repository;

import com.dbu.opportunityseeker.domain.model.Interest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface InterestRepository extends JpaRepository<Interest, Long> {

    Optional<Interest> findByNameIgnoreCase(String name);
}
