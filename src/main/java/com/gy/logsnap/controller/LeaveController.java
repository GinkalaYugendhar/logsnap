package com.gy.logsnap.controller;

import com.gy.logsnap.dto.LeaveDtos.Apply;
import com.gy.logsnap.dto.LeaveDtos.Balance;
import com.gy.logsnap.dto.LeaveDtos.Response;
import com.gy.logsnap.security.model.AppUserPrincipal;
import com.gy.logsnap.service.LeaveService;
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
@RequestMapping("/api/leaves")
@RequiredArgsConstructor
@Tag(name = "Leave")
public class LeaveController {

    private final LeaveService leaveService;

    @PostMapping
    public ResponseEntity<Response> apply(@AuthenticationPrincipal AppUserPrincipal me,
                                          @Valid @RequestBody Apply request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(leaveService.apply(me.getId(), request));
    }

    @GetMapping
    public List<Response> mine(@AuthenticationPrincipal AppUserPrincipal me) {
        return leaveService.mine(me.getId());
    }

    @GetMapping("/balances")
    public List<Balance> balances(@AuthenticationPrincipal AppUserPrincipal me,
                                  @RequestParam(required = false) Integer year) {
        return leaveService.balances(me.getId(), year);
    }

    @PostMapping("/{id}/cancel")
    public Response cancel(@AuthenticationPrincipal AppUserPrincipal me, @PathVariable Long id) {
        return leaveService.cancel(me.getId(), id);
    }
}
