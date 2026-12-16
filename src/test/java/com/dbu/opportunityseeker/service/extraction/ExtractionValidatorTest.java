package com.dbu.opportunityseeker.service.extraction;

import com.dbu.opportunityseeker.domain.enums.OpportunityMode;
import com.dbu.opportunityseeker.domain.enums.OpportunityType;
import com.dbu.opportunityseeker.domain.enums.RequirementType;
import com.dbu.opportunityseeker.integration.ai.ExtractedOpportunity;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ExtractionValidatorTest {

    private final ExtractionValidator validator = new ExtractionValidator();

    @Test
    void keepsUnknownValuesNullInsteadOfInventingThem() {
        ExtractedOpportunity raw = new ExtractedOpportunity(
                "Java Internship", null, "internship", "Short description.", List.of(), List.of(), List.of(),
                null, null, null, null, null, "remote", null, null, null, null);

        ValidatedExtraction extraction = validator.validate(raw, "Fallback title");

        assertThat(extraction.organizationName()).isNull();
        assertThat(extraction.deadline()).isNull();
        assertThat(extraction.applicationUrl()).isNull();
        assertThat(extraction.opportunityType()).isEqualTo(OpportunityType.INTERNSHIP);
        assertThat(extraction.mode()).isEqualTo(OpportunityMode.REMOTE);
    }

    @Test
    void dropsInvalidDeadlineAndReportsIt() {
        ExtractedOpportunity raw = new ExtractedOpportunity(
                "Fellowship", "Org", "FELLOWSHIP", null, List.of(), List.of(), List.of(),
                null, null, null, null, null, null, "sometime next year", null, null, null);

        ValidatedExtraction extraction = validator.validate(raw, null);

        assertThat(extraction.deadline()).isNull();
        assertThat(extraction.notes()).anyMatch(note -> note.contains("deadline"));
    }

    @Test
    void acceptsValidValuesAndMarksMandatoryRequirements() {
        ExtractedOpportunity raw = new ExtractedOpportunity(
                "Graduate Scholarship", "Sample Foundation", "scholarship", "Description", List.of(
                "Applicants must hold a bachelor's degree.",
                "Portfolio is preferred."),
                List.of("Applicants must hold a bachelor's degree."),
                List.of("Data Analysis", "data analysis", "Python"),
                "Bachelor's degree", "Data Science", 0, "ENTRY", "Remote", "REMOTE",
                "2027-03-31", "https://example.org/apply", 20, "Open to graduates.");

        ValidatedExtraction extraction = validator.validate(raw, null);

        assertThat(extraction.deadline()).isEqualTo(LocalDate.of(2027, 3, 31));
        assertThat(extraction.applicationUrl()).isEqualTo("https://example.org/apply");
        assertThat(extraction.skills()).hasSize(2);
        assertThat(extraction.requirements()).hasSize(2);
        assertThat(extraction.requirements())
                .filteredOn(requirement -> requirement.mandatory())
                .hasSize(1);
        assertThat(extraction.requirements().get(0).type()).isEqualTo(RequirementType.EDUCATION);
    }

    @Test
    void rejectsNonHttpApplicationLinks() {
        ExtractedOpportunity raw = new ExtractedOpportunity(
                "Training", null, "training", null, List.of(), List.of(), List.of(),
                null, null, null, null, null, null, null, "javascript:alert(1)", null, null);

        ValidatedExtraction extraction = validator.validate(raw, null);

        assertThat(extraction.applicationUrl()).isNull();
        assertThat(extraction.notes()).anyMatch(note -> note.contains("application link"));
    }
}
