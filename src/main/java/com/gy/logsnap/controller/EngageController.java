package com.gy.logsnap.controller;

import com.gy.logsnap.dto.EngageDtos.KudosDto;
import com.gy.logsnap.dto.EngageDtos.KudosRequest;
import com.gy.logsnap.dto.EngageDtos.KudosSummary;
import com.gy.logsnap.dto.EngageDtos.PostDto;
import com.gy.logsnap.dto.EngageDtos.PostRequest;
import com.gy.logsnap.dto.PageResponse;
import com.gy.logsnap.security.model.AppUserPrincipal;
import com.gy.logsnap.service.EngageService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/engage")
@RequiredArgsConstructor
@Tag(name = "Engage")
public class EngageController {

    private final EngageService engageService;

    @GetMapping("/posts")
    public PageResponse<PostDto> feed(@AuthenticationPrincipal AppUserPrincipal me,
                                      @RequestParam(defaultValue = "0") int page,
                                      @RequestParam(defaultValue = "10") int size) {
        return engageService.feed(me.getId(), page, size);
    }

    @PostMapping("/posts")
    public ResponseEntity<PostDto> post(@AuthenticationPrincipal AppUserPrincipal me,
                                        @Valid @RequestBody PostRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(engageService.createPost(me.getId(), request.content()));
    }

    @PostMapping("/posts/{id}/like")
    public PostDto like(@AuthenticationPrincipal AppUserPrincipal me, @PathVariable Long id) {
        return engageService.toggleLike(me.getId(), id);
    }

    @GetMapping("/kudos")
    public List<KudosDto> kudos() {
        return engageService.recentKudos();
    }

    @GetMapping("/kudos/summary")
    public KudosSummary summary(@AuthenticationPrincipal AppUserPrincipal me) {
        return engageService.kudosSummary(me.getId());
    }

    @PostMapping("/kudos")
    public ResponseEntity<KudosDto> sendKudos(@AuthenticationPrincipal AppUserPrincipal me,
                                              @Valid @RequestBody KudosRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(engageService.sendKudos(me.getId(), request));
    }
}
