package com.dbu.opportunityseeker.service;

import com.dbu.opportunityseeker.domain.enums.ApplicationStatus;
import com.dbu.opportunityseeker.domain.enums.OpportunityType;
import com.dbu.opportunityseeker.domain.model.ApplicationNote;
import com.dbu.opportunityseeker.domain.model.Opportunity;
import com.dbu.opportunityseeker.domain.model.SavedOpportunity;
import com.dbu.opportunityseeker.domain.model.User;
import com.dbu.opportunityseeker.domain.repository.ApplicationNoteRepository;
import com.dbu.opportunityseeker.domain.repository.SavedOpportunityRepository;
import com.dbu.opportunityseeker.error.ApiException;
import com.dbu.opportunityseeker.web.dto.SavedDtos;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

@Service
public class SavedOpportunityService {

    private final SavedOpportunityRepository savedRepository;
    private final ApplicationNoteRepository noteRepository;
    private final OpportunityQueryService opportunityQueryService;
    private final OpportunityMapper mapper;

    public SavedOpportunityService(SavedOpportunityRepository savedRepository,
                                   ApplicationNoteRepository noteRepository,
                                   OpportunityQueryService opportunityQueryService,
                                   OpportunityMapper mapper) {
        this.savedRepository = savedRepository;
        this.noteRepository = noteRepository;
        this.opportunityQueryService = opportunityQueryService;
        this.mapper = mapper;
    }

    @Transactional
    public SavedDtos.SavedView save(User user, Long opportunityId) {
        Opportunity opportunity = opportunityQueryService.requireOpportunity(opportunityId);
        SavedOpportunity saved = savedRepository.findByUserIdAndOpportunityId(user.getId(), opportunityId)
                .orElseGet(() -> {
                    SavedOpportunity created = new SavedOpportunity();
                    created.setUser(user);
                    created.setOpportunity(opportunity);
                    created.setApplicationStatus(ApplicationStatus.SAVED);
                    return savedRepository.save(created);
                });
        return toView(saved);
    }

    @Transactional(readOnly = true)
    public List<SavedDtos.SavedView> list(User user) {
        return savedRepository.findByUserIdOrderBySavedAtDesc(user.getId()).stream()
                .filter(saved -> saved.getOpportunity().getOpportunityType() != OpportunityType.OTHER)
                .map(this::toView)
                .sorted(Comparator.comparing(SavedDtos.SavedView::savedAt).reversed())
                .toList();
    }

    @Transactional(readOnly = true)
    public SavedDtos.SavedView get(User user, Long savedId) {
        return toView(requireOwned(user, savedId));
    }

    @Transactional
    public SavedDtos.SavedView updateStatus(User user, Long savedId, ApplicationStatus status) {
        SavedOpportunity saved = requireOwned(user, savedId);
        saved.setApplicationStatus(status);
        return toView(savedRepository.save(saved));
    }

    @Transactional
    public void remove(User user, Long savedId) {
        savedRepository.delete(requireOwned(user, savedId));
    }

    @Transactional
    public SavedDtos.NoteView addNote(User user, Long savedId, String noteText) {
        SavedOpportunity saved = requireOwned(user, savedId);
        ApplicationNote note = new ApplicationNote();
        note.setSavedOpportunity(saved);
        note.setNoteText(noteText.trim());
        return toNoteView(noteRepository.save(note));
    }

    @Transactional
    public SavedDtos.NoteView updateNote(User user, Long savedId, Long noteId, String noteText) {
        requireOwned(user, savedId);
        ApplicationNote note = noteRepository.findByIdAndSavedOpportunityUserId(noteId, user.getId())
                .filter(value -> value.getSavedOpportunity().getId().equals(savedId))
                .orElseThrow(() -> ApiException.notFound("This note does not exist."));
        note.setNoteText(noteText.trim());
        return toNoteView(noteRepository.save(note));
    }

    @Transactional
    public void deleteNote(User user, Long savedId, Long noteId) {
        requireOwned(user, savedId);
        ApplicationNote note = noteRepository.findByIdAndSavedOpportunityUserId(noteId, user.getId())
                .filter(value -> value.getSavedOpportunity().getId().equals(savedId))
                .orElseThrow(() -> ApiException.notFound("This note does not exist."));
        noteRepository.delete(note);
    }

    /** Every read is scoped to the signed-in user (NFR-02, business rule 7). */
    private SavedOpportunity requireOwned(User user, Long savedId) {
        return savedRepository.findByIdAndUserId(savedId, user.getId())
                .orElseThrow(() -> ApiException.notFound("This saved opportunity does not exist."));
    }

    private SavedDtos.SavedView toView(SavedOpportunity saved) {
        LocalDate today = LocalDate.now();
        List<SavedDtos.NoteView> notes = saved.getNotes().stream()
                .map(this::toNoteView)
                .toList();
        return new SavedDtos.SavedView(
                saved.getId(),
                saved.getApplicationStatus(),
                saved.getSavedAt(),
                saved.getUpdatedAt(),
                mapper.toSummary(saved.getOpportunity(), today),
                notes);
    }

    private SavedDtos.NoteView toNoteView(ApplicationNote note) {
        return new SavedDtos.NoteView(note.getId(), note.getNoteText(), note.getCreatedAt(), note.getUpdatedAt());
    }
}
