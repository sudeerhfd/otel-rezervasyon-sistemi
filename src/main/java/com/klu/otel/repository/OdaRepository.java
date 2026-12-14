package com.klu.otel.repository;

import com.klu.otel.model.BaseRoom;
import com.klu.otel.model.enums.OdaDurum;
import com.klu.otel.model.enums.OdaTipi;
import com.klu.otel.model.enums.RezervasyonDurum;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface OdaRepository extends JpaRepository<BaseRoom, Long> {
    Optional<BaseRoom> findByOdaNumarasiIgnoreCase(String odaNumarasi);
    boolean existsByOdaNumarasiIgnoreCase(String odaNumarasi);
    List<BaseRoom> findAllByOrderByOdaNumarasiAsc();

    /** Oda satirini PESSIMISTIC_WRITE ile kilitler; ayni odaya es zamanli rezervasyonlar sirayla islenir. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM BaseRoom r WHERE r.id = :id")
    Optional<BaseRoom> findByIdForUpdate(@Param("id") Long id);

    @Query("""
            SELECT r FROM BaseRoom r
            WHERE (:odaNumarasi IS NULL OR LOWER(r.odaNumarasi) LIKE LOWER(CONCAT('%', :odaNumarasi, '%')))
              AND (:odaTipi IS NULL OR r.odaTipi = :odaTipi)
              AND (:minKapasite IS NULL OR r.kapasite >= :minKapasite)
              AND (:durum IS NULL OR r.durum = :durum)
            ORDER BY r.odaNumarasi ASC
            """)
    List<BaseRoom> filtreleOdalar(
            @Param("odaNumarasi") String odaNumarasi,
            @Param("odaTipi") OdaTipi odaTipi,
            @Param("minKapasite") Integer minKapasite,
            @Param("durum") OdaDurum durum
    );

    @Query("""
            SELECT r FROM BaseRoom r
            WHERE r.durum <> com.klu.otel.model.enums.OdaDurum.BAKIMDA
              AND r.kapasite >= :kisiSayisi
              AND (:odaTipi IS NULL OR r.odaTipi = :odaTipi)
              AND r.id NOT IN (
                  SELECT rez.oda.id FROM Rezervasyon rez
                  WHERE rez.durum NOT IN :haricDurumlar
                    AND rez.girisTarihi < :cikisTarihi
                    AND rez.cikisTarihi > :girisTarihi
              )
            ORDER BY r.gecelikFiyat ASC
            """)
    List<BaseRoom> musaitOdalariBul(
            @Param("girisTarihi") LocalDate girisTarihi,
            @Param("cikisTarihi") LocalDate cikisTarihi,
            @Param("kisiSayisi") int kisiSayisi,
            @Param("odaTipi") OdaTipi odaTipi,
            @Param("haricDurumlar") List<RezervasyonDurum> haricDurumlar
    );
}
