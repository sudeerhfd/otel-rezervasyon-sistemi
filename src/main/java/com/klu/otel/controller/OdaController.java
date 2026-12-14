package com.klu.otel.controller;

import com.klu.otel.dto.OdaDurumGuncelleIstegi;
import com.klu.otel.dto.OdaGuncelleIstegi;
import com.klu.otel.dto.OdaOlusturIstegi;
import com.klu.otel.dto.OdaYaniti;
import com.klu.otel.model.enums.OdaDurum;
import com.klu.otel.model.enums.OdaTipi;
import com.klu.otel.service.OdaService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/odalar")
public class OdaController {

    private final OdaService odaService;

    public OdaController(OdaService odaService) {
        this.odaService = odaService;
    }

    @GetMapping("/musait")
    public ResponseEntity<List<OdaYaniti>> musaitOdalar(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate girisTarihi,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate cikisTarihi,
            @RequestParam(defaultValue = "1") int kisiSayisi,
            @RequestParam(required = false) OdaTipi odaTipi) {
        return ResponseEntity.ok(odaService.musaitOdalariAra(girisTarihi, cikisTarihi, kisiSayisi, odaTipi));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','RESEPSIYONIST','KAT_GOREVLISI')")
    public ResponseEntity<List<OdaYaniti>> tumOdalar(
            @RequestParam(required = false) String odaNumarasi,
            @RequestParam(required = false) OdaTipi odaTipi,
            @RequestParam(required = false) Integer minKapasite,
            @RequestParam(required = false) OdaDurum durum) {
        return ResponseEntity.ok(odaService.odalariFiltrele(odaNumarasi, odaTipi, minKapasite, durum));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN')")
    public ResponseEntity<OdaYaniti> odaEkle(@Valid @RequestBody OdaOlusturIstegi istek) {
        return ResponseEntity.status(HttpStatus.CREATED).body(odaService.odaOlustur(istek));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN')")
    public ResponseEntity<OdaYaniti> odaGuncelle(
            @PathVariable Long id,
            @Valid @RequestBody OdaGuncelleIstegi istek) {
        return ResponseEntity.ok(odaService.odaGuncelle(id, istek));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN')")
    public ResponseEntity<Void> odaSil(@PathVariable Long id) {
        odaService.odaSil(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/durum")
    @PreAuthorize("hasAnyRole('ADMIN','KAT_GOREVLISI')")
    public ResponseEntity<OdaYaniti> odaDurumGuncelle(
            @PathVariable Long id,
            @Valid @RequestBody OdaDurumGuncelleIstegi istek) {
        return ResponseEntity.ok(odaService.odaDurumGuncelle(id, istek));
    }
}
