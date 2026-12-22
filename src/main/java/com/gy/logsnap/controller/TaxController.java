package com.gy.logsnap.controller;

import com.gy.logsnap.dto.CommonDtos.Message;
import com.gy.logsnap.dto.TaxDtos.DeclarationDto;
import com.gy.logsnap.dto.TaxDtos.DeclarationRequest;
import com.gy.logsnap.dto.TaxDtos.ProofRequest;
import com.gy.logsnap.dto.TaxDtos.Statement;
import com.gy.logsnap.security.model.AppUserPrincipal;
import com.gy.logsnap.service.TaxService;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/tax")
@RequiredArgsConstructor
@Tag(name = "Tax declarations")
public class TaxController {

    private final TaxService taxService;

    @GetMapping("/declarations")
    public List<DeclarationDto> list(@AuthenticationPrincipal AppUserPrincipal me,
                                     @RequestParam(required = false) String fy) {
        return taxService.mine(me.getId(), fy);
    }

    @PostMapping("/declarations")
    public ResponseEntity<DeclarationDto> create(@AuthenticationPrincipal AppUserPrincipal me,
                                                 @Valid @RequestBody DeclarationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(taxService.create(me.getId(), request));
    }

    @PutMapping("/declarations/{id}")
    public DeclarationDto update(@AuthenticationPrincipal AppUserPrincipal me, @PathVariable Long id,
                                 @Valid @RequestBody DeclarationRequest request) {
        return taxService.update(me.getId(), id, request);
    }

    @DeleteMapping("/declarations/{id}")
    public Message delete(@AuthenticationPrincipal AppUserPrincipal me, @PathVariable Long id) {
        taxService.delete(me.getId(), id);
        return new Message("Declaration removed");
    }

    @PostMapping("/declarations/submit")
    public List<DeclarationDto> submit(@AuthenticationPrincipal AppUserPrincipal me, @RequestParam String fy) {
        return taxService.submit(me.getId(), fy);
    }

    @PutMapping("/declarations/{id}/proof")
    public DeclarationDto proof(@AuthenticationPrincipal AppUserPrincipal me, @PathVariable Long id,
                                @Valid @RequestBody ProofRequest request) {
        return taxService.attachProof(me.getId(), id, request.proofReference());
    }

    @GetMapping("/statement")
    public Statement statement(@AuthenticationPrincipal AppUserPrincipal me,
                               @RequestParam(required = false) String fy) {
        return taxService.statement(me.getId(), fy);
    }
}
