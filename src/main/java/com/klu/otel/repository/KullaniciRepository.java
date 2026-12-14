package com.klu.otel.repository;

import com.klu.otel.model.BaseUser;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface KullaniciRepository extends JpaRepository<BaseUser, Long> {
    Optional<BaseUser> findByKullaniciAdiIgnoreCase(String kullaniciAdi);
    Optional<BaseUser> findByEpostaIgnoreCase(String eposta);
    boolean existsByEpostaIgnoreCase(String eposta);
    boolean existsByKullaniciAdiIgnoreCase(String kullaniciAdi);
}
