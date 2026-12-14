package com.klu.otel.controller;

import com.klu.otel.dto.BildirimYaniti;
import com.klu.otel.dto.SistemKurallariYaniti;
import com.klu.otel.exception.KaynakBulunamadiException;
import com.klu.otel.model.Bildirim;
import com.klu.otel.model.IslemLog;
import com.klu.otel.pattern.singleton.OtelKurallariYoneticisi;
import com.klu.otel.repository.BildirimRepository;
import com.klu.otel.repository.IslemLogRepository;
import com.klu.otel.security.KullaniciPrincipal;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/sistem")
public class SistemController {

    private final BildirimRepository bildirimRepository;
    private final IslemLogRepository islemLogRepository;

    public SistemController(BildirimRepository bildirimRepository,
                            IslemLogRepository islemLogRepository) {
        this.bildirimRepository = bildirimRepository;
        this.islemLogRepository = islemLogRepository;
    }

    @GetMapping("/kurallar")
    public ResponseEntity<SistemKurallariYaniti> kurallar() {
        OtelKurallariYoneticisi kural = OtelKurallariYoneticisi.getInstance();
        return ResponseEntity.ok(new SistemKurallariYaniti(
                kural.getOtelAdi(),
                kural.getKdvOrani(),
                kural.getCheckInSaati(),
                kural.getCheckOutSaati(),
                kural.getParaBirimi(),
                kural.getUzunKonaklamaEsigi(),
                kural.getIptalSuresiSaat()
        ));
    }

    @GetMapping("/bildirimler")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<BildirimYaniti>> bildirimlerim(@AuthenticationPrincipal KullaniciPrincipal caller) {
        return ResponseEntity.ok(bildirimRepository.findByKullaniciIdOrderByTarihDesc(caller.getId())
                .stream()
                .map(b -> new BildirimYaniti(b.getId(), b.getBaslik(), b.getMesaj(), b.isOkundu(), b.getTarih()))
                .toList());
    }

    @PatchMapping("/bildirimler/{id}/okundu")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> bildirimOkundu(
            @PathVariable Long id,
            @AuthenticationPrincipal KullaniciPrincipal caller) {
        Bildirim bildirim = bildirimRepository.findById(id)
                .orElseThrow(() -> new KaynakBulunamadiException("Bildirim bulunamadi."));
        if (!bildirim.getKullanici().getId().equals(caller.getId())) {
            throw new AccessDeniedException("Baska bir kullanicinin bildirimini guncelleyemezsiniz.");
        }
        bildirim.setOkundu(true);
        bildirimRepository.save(bildirim);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/loglar")
    @PreAuthorize("hasAnyRole('ADMIN')")
    public ResponseEntity<List<IslemLog>> islemLoglari() {
        return ResponseEntity.ok(islemLogRepository.findTop50ByOrderByOlusturmaTarihiDesc());
    }
}
