package com.klu.otel.repository;

import com.klu.otel.model.Rezervasyon;
import com.klu.otel.model.enums.OdaTipi;
import com.klu.otel.model.enums.RezervasyonDurum;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface RezervasyonRepository extends JpaRepository<Rezervasyon, Long> {

    Optional<Rezervasyon> findByRezervasyonKoduIgnoreCase(String rezervasyonKodu);

    /** Rezervasyon satirini PESSIMISTIC_WRITE ile kilitler; ayni rezervasyona es zamanli odemeler sirayla islenir. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Rezervasyon r WHERE r.id = :id")
    Optional<Rezervasyon> findByIdForUpdate(@Param("id") Long id);

    @Query("""
            SELECT r FROM Rezervasyon r
            JOIN FETCH r.musteri m
            JOIN FETCH r.oda o
            WHERE m.id = :musteriId
            ORDER BY r.olusturmaTarihi DESC
            """)
    List<Rezervasyon> findByMusteriIdDetayli(@Param("musteriId") Long musteriId);

    boolean existsByOdaId(Long odaId);

    @Query("""
            SELECT COUNT(r) > 0 FROM Rezervasyon r
            WHERE r.oda.id = :odaId
              AND r.durum NOT IN :haricDurumlar
              AND r.girisTarihi < :cikisTarihi
              AND r.cikisTarihi > :girisTarihi
            """)
    boolean cakisanRezervasyonVarMi(
            @Param("odaId") Long odaId,
            @Param("girisTarihi") LocalDate girisTarihi,
            @Param("cikisTarihi") LocalDate cikisTarihi,
            @Param("haricDurumlar") Collection<RezervasyonDurum> haricDurumlar
    );

    @Query("""
            SELECT COUNT(r) > 0 FROM Rezervasyon r
            WHERE r.oda.id = :odaId
              AND r.durum IN :aktifDurumlar
            """)
    boolean odadaAktifRezervasyonVarMi(
            @Param("odaId") Long odaId,
            @Param("aktifDurumlar") Collection<RezervasyonDurum> aktifDurumlar
    );

    @Query("""
            SELECT COALESCE(MAX(r.kisiSayisi), 0) FROM Rezervasyon r
            WHERE r.oda.id = :odaId
              AND r.durum IN :aktifDurumlar
            """)
    int odadakiEnYuksekAktifKisiSayisi(
            @Param("odaId") Long odaId,
            @Param("aktifDurumlar") Collection<RezervasyonDurum> aktifDurumlar
    );

    @Query("""
            SELECT r FROM Rezervasyon r
            JOIN FETCH r.musteri m
            JOIN FETCH r.oda o
            WHERE (:baslangic IS NULL OR r.cikisTarihi >= :baslangic)
              AND (:bitis IS NULL OR r.girisTarihi <= :bitis)
              AND (:musteriArama IS NULL OR LOWER(m.ad) LIKE LOWER(CONCAT('%', :musteriArama, '%'))
                   OR LOWER(m.soyad) LIKE LOWER(CONCAT('%', :musteriArama, '%'))
                   OR LOWER(m.musteriNo) LIKE LOWER(CONCAT('%', :musteriArama, '%')))
              AND (:odaNumarasi IS NULL OR LOWER(o.odaNumarasi) LIKE LOWER(CONCAT('%', :odaNumarasi, '%')))
              AND (:odaTipi IS NULL OR o.odaTipi = :odaTipi)
              AND (:durum IS NULL OR r.durum = :durum)
            ORDER BY r.olusturmaTarihi DESC
            """)
    List<Rezervasyon> filtreleRezervasyonlar(
            @Param("baslangic") LocalDate baslangic,
            @Param("bitis") LocalDate bitis,
            @Param("musteriArama") String musteriArama,
            @Param("odaNumarasi") String odaNumarasi,
            @Param("odaTipi") OdaTipi odaTipi,
            @Param("durum") RezervasyonDurum durum
    );
}
