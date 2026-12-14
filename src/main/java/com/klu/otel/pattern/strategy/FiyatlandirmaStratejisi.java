package com.klu.otel.pattern.strategy;

import com.klu.otel.model.BaseRoom;
import com.klu.otel.model.enums.FiyatStratejiTipi;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * STRATEGY TASARIM DESENI
 * Konaklama fiyatini secilen fiyatlandirma politikasina gore dinamik hesaplar.
 */
public interface FiyatlandirmaStratejisi {
    FiyatStratejiTipi getTip();
    String getAciklama();
    BigDecimal hesapla(BaseRoom oda, LocalDate girisTarihi, LocalDate cikisTarihi);
}
