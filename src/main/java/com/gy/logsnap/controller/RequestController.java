package com.gy.logsnap.controller;

import com.gy.logsnap.dto.RequestDtos.Create;
import com.gy.logsnap.dto.RequestDtos.Response;
import com.gy.logsnap.entity.RequestType;
import com.gy.logsnap.security.model.AppUserPrincipal;
import com.gy.logsnap.service.RequestService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/requests")
@RequiredArgsConstructor
@Tag(name = "Requests and help desk")
public class RequestController {

    private final RequestService requestService;

    @PostMapping
    public ResponseEntity<Response> create(@AuthenticationPrincipal AppUserPrincipal me,
                                           @Valid @RequestBody Create request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(requestService.create(me.getId(), request));
    }

    @GetMapping
    public List<Response> mine(@AuthenticationPrincipal AppUserPrincipal me,
                               @RequestParam(required = false) RequestType type) {
        return requestService.mine(me.getId(), type);
    }
}
