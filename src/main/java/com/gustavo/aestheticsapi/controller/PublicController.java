package com.gustavo.aestheticsapi.controller;

import com.gustavo.aestheticsapi.dto.AestheticServiceResponseDTO;
import com.gustavo.aestheticsapi.dto.PublicEstablishmentResponseDTO;
import com.gustavo.aestheticsapi.service.AestheticServiceService;
import com.gustavo.aestheticsapi.service.EstablishmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class PublicController {

    private final EstablishmentService establishmentService;
    private final AestheticServiceService aestheticServiceService;

    @GetMapping("/{slug}/home")
    public ResponseEntity<PublicEstablishmentResponseDTO> getEstablishment(@PathVariable String slug) {
        return ResponseEntity.ok(establishmentService.findPublicBySlug(slug));
    }

    @GetMapping("/{slug}/services/active")
    public ResponseEntity<List<AestheticServiceResponseDTO>> getActiveServices(@PathVariable String slug) {
        return ResponseEntity.ok(aestheticServiceService.findActiveBySlug(slug));
    }
}
