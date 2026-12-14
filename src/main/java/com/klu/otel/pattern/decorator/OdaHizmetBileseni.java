package com.klu.otel.pattern.decorator;

import com.klu.otel.model.RezervasyonEkHizmet;
import java.math.BigDecimal;
import java.util.List;

/**
 * DECORATOR TASARIM DESENI
 * Oda konaklama bileseni ve uzerine dinamik olarak eklenebilen ek hizmetler icin ortak arayuz.
 */
public interface OdaHizmetBileseni {
    BigDecimal getToplamFiyat();
    String getAciklama();
    List<RezervasyonEkHizmet> getEkHizmetler();
}
