package com.dbu.opportunityseeker.domain.repository;

import com.dbu.opportunityseeker.domain.model.Skill;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface SkillRepository extends JpaRepository<Skill, Long> {

    Optional<Skill> findByNormalizedName(String normalizedName);

    List<Skill> findByNormalizedNameIn(Collection<String> normalizedNames);
}
