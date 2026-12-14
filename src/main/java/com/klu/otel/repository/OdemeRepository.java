package com.klu.otel.repository;

import com.klu.otel.model.Odeme;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface OdemeRepository extends JpaRepository<Odeme, Long> {
    List<Odeme> findByRezervasyonIdOrderByIslemTarihiDesc(Long rezervasyonId);
    List<Odeme> findByRezervasyonMusteriIdOrderByIslemTarihiDesc(Long musteriId);
    List<Odeme> findAllByOrderByIslemTarihiDesc();

    /** Odeme varligini yuklemeden bagli rezervasyonun ID'sini dondurur (iade oncesi kilit icin). */
    @Query("SELECT o.rezervasyon.id FROM Odeme o WHERE o.id = :id")
    Optional<Long> findRezervasyonIdByOdemeId(@Param("id") Long id);
}
