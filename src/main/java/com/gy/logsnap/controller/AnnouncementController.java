package com.gy.logsnap.controller;

import com.gy.logsnap.dto.AnnouncementDtos.AnnouncementDto;
import com.gy.logsnap.dto.AnnouncementDtos.AnnouncementRequest;
import com.gy.logsnap.security.model.AppUserPrincipal;
import com.gy.logsnap.service.AnnouncementService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Read access for every signed-in user ({@code /api/announcements}); writes live under {@code /api/admin/...},
 * which SecurityConfig restricts to the ADMIN role.
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "Announcements")
public class AnnouncementController {

    private final AnnouncementService service;

    @GetMapping("/api/announcements")
    public List<AnnouncementDto> list() {
        return service.list();
    }

    @PostMapping("/api/admin/announcements")
    public ResponseEntity<AnnouncementDto> create(@AuthenticationPrincipal AppUserPrincipal me,
                                                  @Valid @RequestBody AnnouncementRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(me.getId(), request));
    }

    @PutMapping("/api/admin/announcements/{id}")
    public AnnouncementDto update(@PathVariable Long id, @Valid @RequestBody AnnouncementRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/api/admin/announcements/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
