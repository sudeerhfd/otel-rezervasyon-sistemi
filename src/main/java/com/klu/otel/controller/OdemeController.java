package com.klu.otel.controller;

import com.klu.otel.dto.KartOdemeIstegi;
import com.klu.otel.dto.OdemeOlusturIstegi;
import com.klu.otel.dto.OdemeYaniti;
import com.klu.otel.security.KullaniciPrincipal;
import com.klu.otel.service.OdemeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/odemeler")
public class OdemeController {

    private final OdemeService odemeService;

    public OdemeController(OdemeService odemeService) {
        this.odemeService = odemeService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','MUHASEBE')")
    public ResponseEntity<OdemeYaniti> odemeKaydet(@Valid @RequestBody OdemeOlusturIstegi istek) {
        return ResponseEntity.status(HttpStatus.CREATED).body(odemeService.odemeKaydet(istek));
    }

    @PostMapping("/kart")
    @PreAuthorize("hasRole('MUSTERI')")
    public ResponseEntity<OdemeYaniti> kartlaOde(@Valid @RequestBody KartOdemeIstegi istek,
                                                 @AuthenticationPrincipal KullaniciPrincipal caller) {
        return ResponseEntity.status(HttpStatus.CREATED).body(odemeService.kartlaOde(istek, caller));
    }

    @GetMapping("/rezervasyon/{rezervasyonId}")
    @PreAuthorize("hasAnyRole('ADMIN','MUHASEBE','RESEPSIYONIST','MUSTERI')")
    public ResponseEntity<List<OdemeYaniti>> rezervasyonOdemeleri(
            @PathVariable Long rezervasyonId,
            @AuthenticationPrincipal KullaniciPrincipal caller) {
        return ResponseEntity.ok(odemeService.rezervasyonOdemeleri(rezervasyonId, caller));
    }

    @PostMapping("/{id}/iade")
    @PreAuthorize("hasAnyRole('ADMIN','MUHASEBE')")
    public ResponseEntity<OdemeYaniti> odemeIadeEt(
            @PathVariable Long id,
            @RequestParam(required = false) String aciklama) {
        return ResponseEntity.ok(odemeService.odemeIadeEt(id, aciklama));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','MUHASEBE')")
    public ResponseEntity<List<OdemeYaniti>> tumOdemeler() {
        return ResponseEntity.ok(odemeService.tumOdemeler());
    }
}
