package com.klu.otel.config;

import com.klu.otel.model.Personel;
import com.klu.otel.model.enums.KullaniciRol;
import com.klu.otel.repository.PersonelRepository;
import com.klu.otel.repository.KullaniciRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Eski PERSONEL kayitlarini tasir ve her rol icin demo hesap olusturur. */
@Component
@Profile("!test")
@Order(100)
public class RolGocu implements CommandLineRunner {
    private final JdbcTemplate jdbc;
    private final PersonelRepository repo;
    private final KullaniciRepository users;
    private final PasswordEncoder encoder;

    public RolGocu(JdbcTemplate jdbc, PersonelRepository repo, KullaniciRepository users, PasswordEncoder encoder) {
        this.jdbc = jdbc; this.repo = repo; this.users = users; this.encoder = encoder;
    }

    @Override
    public void run(String... args) {
        jdbc.execute("ALTER TABLE kullanicilar MODIFY rol VARCHAR(20) NOT NULL");
        jdbc.update("UPDATE kullanicilar SET rol='RESEPSIYONIST' WHERE rol='PERSONEL'");
        ekle("admin", KullaniciRol.ADMIN);
        ekle("resepsiyon", KullaniciRol.RESEPSIYONIST);
        ekle("muhasebe", KullaniciRol.MUHASEBE);
        ekle("katgorevlisi", KullaniciRol.KAT_GOREVLISI);
    }

    private void ekle(String ad, KullaniciRol rol) {
        if (users.existsByKullaniciAdiIgnoreCase(ad)) return;
        Personel p = new Personel(ad, "Demo", ad + "@demo.kluotel.com", "05000000000", ad,
                encoder.encode("Demo#" + ad + "2026"), "DEMO-" + rol.ordinal(), rol.name(), rol.name());
        p.setRol(rol);
        repo.save(p);
    }
}
