package com.dbu.opportunityseeker.web;

import com.dbu.opportunityseeker.domain.enums.ApplicationStatus;
import com.dbu.opportunityseeker.domain.enums.ExperienceLevel;
import com.dbu.opportunityseeker.domain.enums.OpportunityMode;
import com.dbu.opportunityseeker.domain.enums.OpportunityType;
import com.dbu.opportunityseeker.domain.repository.InterestRepository;
import com.dbu.opportunityseeker.domain.repository.SkillRepository;
import com.dbu.opportunityseeker.web.dto.CommonDtos;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api/vocabulary")
public class VocabularyController {

    private final SkillRepository skillRepository;
    private final InterestRepository interestRepository;

    public VocabularyController(SkillRepository skillRepository, InterestRepository interestRepository) {
        this.skillRepository = skillRepository;
        this.interestRepository = interestRepository;
    }

    @GetMapping
    public CommonDtos.VocabularyResponse vocabulary() {
        return new CommonDtos.VocabularyResponse(
                skillRepository.findAll().stream().map(skill -> skill.getName()).sorted().toList(),
                interestRepository.findAll().stream().map(interest -> interest.getName()).sorted().toList(),
                Arrays.stream(OpportunityType.values())
                        .filter(type -> type != OpportunityType.OTHER)
                        .map(Enum::name).toList(),
                Arrays.stream(OpportunityMode.values()).map(Enum::name).toList(),
                List.of("High school / diploma", "Bachelor's degree", "Master's degree", "Doctorate", "Other"),
                Arrays.stream(ExperienceLevel.values()).map(Enum::name).toList(),
                Arrays.stream(ApplicationStatus.values()).map(Enum::name).toList());
    }
}
