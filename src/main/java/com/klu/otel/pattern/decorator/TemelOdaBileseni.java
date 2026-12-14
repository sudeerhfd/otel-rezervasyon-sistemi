package com.klu.otel.pattern.decorator;

import com.klu.otel.model.RezervasyonEkHizmet;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Decorator zincirinin temel (sarilan) konaklama bileseni.
 */
public class TemelOdaBileseni implements OdaHizmetBileseni {

    private final BigDecimal temelKonaklamaTutari;
    private final String odaTanimi;

    public TemelOdaBileseni(BigDecimal temelKonaklamaTutari, String odaTanimi) {
        this.temelKonaklamaTutari = temelKonaklamaTutari;
        this.odaTanimi = odaTanimi;
    }

    @Override
    public BigDecimal getToplamFiyat() {
        return temelKonaklamaTutari;
    }

    @Override
    public String getAciklama() {
        return odaTanimi;
    }

    @Override
    public List<RezervasyonEkHizmet> getEkHizmetler() {
        return new ArrayList<>();
    }
}
