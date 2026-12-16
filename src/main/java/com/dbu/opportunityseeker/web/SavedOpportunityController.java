package com.dbu.opportunityseeker.web;

import com.dbu.opportunityseeker.domain.model.User;
import com.dbu.opportunityseeker.security.CurrentUserProvider;
import com.dbu.opportunityseeker.service.SavedOpportunityService;
import com.dbu.opportunityseeker.web.dto.CommonDtos;
import com.dbu.opportunityseeker.web.dto.SavedDtos;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/saved-opportunities")
public class SavedOpportunityController {

    private final SavedOpportunityService savedService;
    private final CurrentUserProvider currentUserProvider;

    public SavedOpportunityController(SavedOpportunityService savedService,
                                      CurrentUserProvider currentUserProvider) {
        this.savedService = savedService;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping
    public List<SavedDtos.SavedView> list() {
        return savedService.list(currentUserProvider.requireUser());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SavedDtos.SavedView save(@Valid @RequestBody SavedDtos.SaveRequest request) {
        return savedService.save(currentUserProvider.requireUser(), request.opportunityId());
    }

    @GetMapping("/{id}")
    public SavedDtos.SavedView get(@PathVariable Long id) {
        return savedService.get(currentUserProvider.requireUser(), id);
    }

    @PatchMapping("/{id}")
    public SavedDtos.SavedView updateStatus(@PathVariable Long id,
                                            @Valid @RequestBody SavedDtos.StatusRequest request) {
        return savedService.updateStatus(currentUserProvider.requireUser(), id, request.applicationStatus());
    }

    @DeleteMapping("/{id}")
    public CommonDtos.MessageResponse remove(@PathVariable Long id) {
        User user = currentUserProvider.requireUser();
        savedService.remove(user, id);
        return new CommonDtos.MessageResponse("The opportunity was removed from your list.");
    }

    @PostMapping("/{id}/notes")
    @ResponseStatus(HttpStatus.CREATED)
    public SavedDtos.NoteView addNote(@PathVariable Long id, @Valid @RequestBody SavedDtos.NoteRequest request) {
        return savedService.addNote(currentUserProvider.requireUser(), id, request.noteText());
    }

    @PatchMapping("/{id}/notes/{noteId}")
    public SavedDtos.NoteView updateNote(@PathVariable Long id, @PathVariable Long noteId,
                                         @Valid @RequestBody SavedDtos.NoteRequest request) {
        return savedService.updateNote(currentUserProvider.requireUser(), id, noteId, request.noteText());
    }

    @DeleteMapping("/{id}/notes/{noteId}")
    public CommonDtos.MessageResponse deleteNote(@PathVariable Long id, @PathVariable Long noteId) {
        savedService.deleteNote(currentUserProvider.requireUser(), id, noteId);
        return new CommonDtos.MessageResponse("The note was deleted.");
    }
}
