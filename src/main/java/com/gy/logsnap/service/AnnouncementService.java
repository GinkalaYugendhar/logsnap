package com.gy.logsnap.service;

import com.gy.logsnap.dto.AnnouncementDtos.AnnouncementDto;
import com.gy.logsnap.dto.AnnouncementDtos.AnnouncementRequest;
import com.gy.logsnap.entity.Announcement;
import com.gy.logsnap.entity.Employee;
import com.gy.logsnap.exception.ResourceNotFoundException;
import com.gy.logsnap.repository.AnnouncementRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Company announcements: everybody reads them, only HR administrators write them. */
@Service
@RequiredArgsConstructor
public class AnnouncementService {

    private final AnnouncementRepository repository;
    private final EmployeeService employeeService;

    @Transactional(readOnly = true)
    public List<AnnouncementDto> list() {
        return repository.findAllByOrderByPinnedDescCreatedAtDescIdDesc().stream().map(AnnouncementService::toDto).toList();
    }

    @Transactional(readOnly = true)
    public List<AnnouncementDto> latest() {
        return repository.findTop3ByOrderByPinnedDescCreatedAtDescIdDesc().stream().map(AnnouncementService::toDto).toList();
    }

    @Transactional
    public AnnouncementDto create(Long adminUserId, AnnouncementRequest request) {
        Employee author = employeeService.requireByUserId(adminUserId);
        Announcement saved = repository.save(Announcement.builder()
                .title(request.title().trim())
                .body(request.body().trim())
                .pinned(request.pinned())
                .authorName(author.getFullName())
                .build());
        return toDto(saved);
    }

    @Transactional
    public AnnouncementDto update(Long id, AnnouncementRequest request) {
        Announcement a = find(id);
        a.setTitle(request.title().trim());
        a.setBody(request.body().trim());
        a.setPinned(request.pinned());
        return toDto(a);
    }

    @Transactional
    public void delete(Long id) {
        repository.delete(find(id));
    }

    private Announcement find(Long id) {
        return repository.findById(id).orElseThrow(() -> ResourceNotFoundException.of("Announcement", id));
    }

    private static AnnouncementDto toDto(Announcement a) {
        return new AnnouncementDto(a.getId(), a.getTitle(), a.getBody(), a.getAuthorName(), a.isPinned(), a.getCreatedAt());
    }
}
