package com.klu.otel.repository;

import com.klu.otel.model.Personel;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface PersonelRepository extends JpaRepository<Personel, Long> {
    Optional<Personel> findByPersonelNoIgnoreCase(String personelNo);
}
