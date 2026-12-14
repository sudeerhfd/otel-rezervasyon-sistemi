package com.klu.otel.controller;

import com.klu.otel.dto.*;
import com.klu.otel.model.enums.OdaTipi;
import com.klu.otel.model.enums.RezervasyonDurum;
import com.klu.otel.security.KullaniciPrincipal;
import com.klu.otel.service.RezervasyonService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/rezervasyonlar")
public class RezervasyonController {

    private final RezervasyonService rezervasyonService;

    public RezervasyonController(RezervasyonService rezervasyonService) {
        this.rezervasyonService = rezervasyonService;
    }

    @PostMapping("/onizleme")
    @PreAuthorize("hasAnyRole('ADMIN','RESEPSIYONIST','MUSTERI')")
    public ResponseEntity<FiyatOnizlemeYaniti> fiyatOnizle(@Valid @RequestBody FiyatOnizlemeIstegi istek) {
        return ResponseEntity.ok(rezervasyonService.fiyatOnizle(istek));
    }

    @PostMapping
    @PreAuthorize("hasRole('MUSTERI')")
    public ResponseEntity<RezervasyonYaniti> musteriRezervasyonOlustur(
            @AuthenticationPrincipal KullaniciPrincipal caller,
            @Valid @RequestBody RezervasyonOlusturIstegi istek) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(rezervasyonService.musteriRezervasyonOlustur(caller.getId(), istek));
    }

    @PostMapping("/personel")
    @PreAuthorize("hasAnyRole('ADMIN','RESEPSIYONIST')")
    public ResponseEntity<RezervasyonYaniti> personelRezervasyonOlustur(
            @Valid @RequestBody PersonelRezervasyonIstegi istek) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(rezervasyonService.personelRezervasyonOlustur(istek));
    }

    @GetMapping("/benim")
    @PreAuthorize("hasRole('MUSTERI')")
    public ResponseEntity<List<RezervasyonYaniti>> kendiRezervasyonlarim(
            @AuthenticationPrincipal KullaniciPrincipal caller) {
        return ResponseEntity.ok(rezervasyonService.musteriRezervasyonlari(caller.getId()));
    }

    @GetMapping("/gecmis-konaklamalar")
    @PreAuthorize("hasRole('MUSTERI')")
    public ResponseEntity<List<RezervasyonYaniti>> gecmisKonaklamalarim(
            @AuthenticationPrincipal KullaniciPrincipal caller) {
        return ResponseEntity.ok(rezervasyonService.musteriGecmisKonaklamalari(caller.getId()));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','RESEPSIYONIST','MUHASEBE')")
    public ResponseEntity<List<RezervasyonYaniti>> filtrele(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate baslangic,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate bitis,
            @RequestParam(required = false) String musteriArama,
            @RequestParam(required = false) String odaNumarasi,
            @RequestParam(required = false) OdaTipi odaTipi,
            @RequestParam(required = false) RezervasyonDurum durum) {
        return ResponseEntity.ok(rezervasyonService.filtrele(baslangic, bitis, musteriArama, odaNumarasi, odaTipi, durum));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','RESEPSIYONIST','MUHASEBE','MUSTERI')")
    public ResponseEntity<RezervasyonYaniti> detay(
            @PathVariable Long id,
            @AuthenticationPrincipal KullaniciPrincipal caller) {
        return ResponseEntity.ok(rezervasyonService.detayGetir(id, caller));
    }

    @PostMapping("/{id}/onayla")
    @PreAuthorize("hasAnyRole('ADMIN','RESEPSIYONIST')")
    public ResponseEntity<RezervasyonYaniti> onayla(@PathVariable Long id) {
        return ResponseEntity.ok(rezervasyonService.onayla(id));
    }

    @PostMapping("/{id}/iptal")
    @PreAuthorize("hasAnyRole('ADMIN','RESEPSIYONIST','MUSTERI')")
    public ResponseEntity<RezervasyonYaniti> iptalEt(
            @PathVariable Long id,
            @AuthenticationPrincipal KullaniciPrincipal caller) {
        return ResponseEntity.ok(rezervasyonService.iptalEt(id, caller));
    }

    @PostMapping("/{id}/check-in")
    @PreAuthorize("hasAnyRole('ADMIN','RESEPSIYONIST')")
    public ResponseEntity<RezervasyonYaniti> checkIn(@PathVariable Long id) {
        return ResponseEntity.ok(rezervasyonService.checkInYap(id));
    }

    @PostMapping("/{id}/check-out")
    @PreAuthorize("hasAnyRole('ADMIN','RESEPSIYONIST')")
    public ResponseEntity<RezervasyonYaniti> checkOut(@PathVariable Long id) {
        return ResponseEntity.ok(rezervasyonService.checkOutYap(id));
    }
}
