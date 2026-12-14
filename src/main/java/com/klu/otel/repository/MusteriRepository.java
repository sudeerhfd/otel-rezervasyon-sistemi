package com.klu.otel.repository;

import com.klu.otel.model.Musteri;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface MusteriRepository extends JpaRepository<Musteri, Long> {
    Optional<Musteri> findByMusteriNoIgnoreCase(String musteriNo);
    boolean existsByMusteriNoIgnoreCase(String musteriNo);

    @Query("""
            SELECT m FROM Musteri m
            WHERE LOWER(m.ad) LIKE LOWER(CONCAT('%', :q, '%'))
               OR LOWER(m.soyad) LIKE LOWER(CONCAT('%', :q, '%'))
               OR m.telefon LIKE CONCAT('%', :q, '%')
               OR LOWER(m.musteriNo) LIKE LOWER(CONCAT('%', :q, '%'))
               OR LOWER(m.eposta) LIKE LOWER(CONCAT('%', :q, '%'))
            ORDER BY m.olusturmaTarihi DESC
            """)
    List<Musteri> araMusteri(@Param("q") String q);
}
