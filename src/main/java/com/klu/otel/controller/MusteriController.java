package com.klu.otel.controller;

import com.klu.otel.dto.*;
import com.klu.otel.security.KullaniciPrincipal;
import com.klu.otel.service.MusteriService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/musteriler")
public class MusteriController {

    private final MusteriService musteriService;

    public MusteriController(MusteriService musteriService) {
        this.musteriService = musteriService;
    }

    @GetMapping("/profil")
    @PreAuthorize("hasRole('MUSTERI')")
    public ResponseEntity<MusteriYaniti> profilGetir(@AuthenticationPrincipal KullaniciPrincipal caller) {
        return ResponseEntity.ok(musteriService.profilGetir(caller.getId()));
    }

    @PutMapping("/profil")
    @PreAuthorize("hasRole('MUSTERI')")
    public ResponseEntity<MusteriYaniti> profilGuncelle(
            @AuthenticationPrincipal KullaniciPrincipal caller,
            @Valid @RequestBody ProfilGuncelleIstegi istek) {
        return ResponseEntity.ok(musteriService.profilGuncelle(caller.getId(), istek));
    }

    @PutMapping("/sifre")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, String>> sifreDegistir(
            @AuthenticationPrincipal KullaniciPrincipal caller,
            @Valid @RequestBody SifreDegistirIstegi istek) {
        musteriService.sifreDegistir(caller.getId(), istek);
        return ResponseEntity.ok(Map.of("mesaj", "Sifreniz basariyla guncellendi."));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','RESEPSIYONIST')")
    public ResponseEntity<MusteriYaniti> personelMusteriEkle(@Valid @RequestBody KayitIstegi istek) {
        return ResponseEntity.status(HttpStatus.CREATED).body(musteriService.personelIcinMusteriOlustur(istek));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','RESEPSIYONIST')")
    public ResponseEntity<List<MusteriYaniti>> musteriListele(@RequestParam(required = false) String q) {
        return ResponseEntity.ok(musteriService.musteriAra(q));
    }

    @GetMapping("/{id}/detay")
    @PreAuthorize("hasAnyRole('ADMIN','RESEPSIYONIST')")
    public ResponseEntity<MusteriDetayYaniti> musteriDetay(@PathVariable Long id) {
        return ResponseEntity.ok(musteriService.musteriDetayGetir(id));
    }
}
