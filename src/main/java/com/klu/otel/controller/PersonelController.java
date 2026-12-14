package com.klu.otel.controller;

import com.klu.otel.model.Personel;
import com.klu.otel.model.enums.KullaniciRol;
import com.klu.otel.repository.PersonelRepository;
import com.klu.otel.repository.KullaniciRepository;
import com.klu.otel.exception.*;
import com.klu.otel.security.KullaniciPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/personeller")
@PreAuthorize("hasRole('ADMIN')")
public class PersonelController {
    record Istek(String ad, String soyad, String eposta, String telefon, String kullaniciAdi, String sifre, KullaniciRol rol) {}
    record Yanit(Long id, String adSoyad, String kullaniciAdi, KullaniciRol rol, boolean aktif) {
        static Yanit of(Personel p) { return new Yanit(p.getId(), p.tamAdGetir(), p.getKullaniciAdi(), p.getRol(), p.isAktif()); }
    }
    private final PersonelRepository repo;
    private final KullaniciRepository users;
    private final PasswordEncoder encoder;

    public PersonelController(PersonelRepository repo, KullaniciRepository users, PasswordEncoder encoder) {
        this.repo = repo; this.users = users; this.encoder = encoder;
    }

    @GetMapping
    public List<Yanit> liste() { return repo.findAll().stream().map(Yanit::of).toList(); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Yanit ekle(@RequestBody Istek i) {
        if (i.rol() == null || i.rol() == KullaniciRol.MUSTERI || i.sifre() == null || i.sifre().length() < 8
                || i.ad() == null || i.soyad() == null || i.eposta() == null || i.telefon() == null || i.kullaniciAdi() == null
                || users.existsByEpostaIgnoreCase(i.eposta()) || users.existsByKullaniciAdiIgnoreCase(i.kullaniciAdi())) {
            throw new IsKuraliIhlaliException("Gecersiz veya tekrar eden personel bilgisi (sifre en az 8 karakter).");
        }
        Personel p = new Personel(i.ad(), i.soyad(), i.eposta().toLowerCase(), i.telefon(), i.kullaniciAdi(),
                encoder.encode(i.sifre()), "PRS-" + UUID.randomUUID().toString().substring(0, 8), i.rol().name(), i.rol().name());
        p.setRol(i.rol());
        return Yanit.of(repo.save(p));
    }

    @PutMapping("/{id}")
    public Yanit guncelle(@PathVariable Long id, @RequestBody Istek i, @AuthenticationPrincipal KullaniciPrincipal ben) {
        Personel p = bul(id);
        if (i.rol() != null && i.rol() != p.getRol()) {
            if (i.rol() == KullaniciRol.MUSTERI || id.equals(ben.getId())) throw new IsKuraliIhlaliException("Bu rol atanamaz.");
            p.setRol(i.rol());
        }
        p.iletisimBilgisiGuncelle(i.ad(), i.soyad(), i.eposta(), i.telefon());
        return Yanit.of(repo.save(p));
    }

    /** Gecmis kayitlar korunsun diye hesap pasiflestirilir. */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void sil(@PathVariable Long id, @AuthenticationPrincipal KullaniciPrincipal ben) {
        if (id.equals(ben.getId())) throw new IsKuraliIhlaliException("Kendi hesabinizi silemezsiniz.");
        Personel p = bul(id);
        p.setAktif(false);
        repo.save(p);
    }

    private Personel bul(Long id) {
        return repo.findById(id).orElseThrow(() -> new KaynakBulunamadiException("Personel bulunamadi."));
    }
}
