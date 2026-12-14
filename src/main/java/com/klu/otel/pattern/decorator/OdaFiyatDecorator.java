package com.klu.otel.pattern.decorator;

import com.klu.otel.model.RezervasyonEkHizmet;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Ek hizmet decorator'lari icin soyut taban sinif.
 */
public abstract class OdaFiyatDecorator implements OdaHizmetBileseni {

    protected final OdaHizmetBileseni sarilanBilesen;

    protected OdaFiyatDecorator(OdaHizmetBileseni sarilanBilesen) {
        this.sarilanBilesen = sarilanBilesen;
    }

    protected abstract String getHizmetKodu();
    protected abstract String getHizmetAdi();
    protected abstract BigDecimal getEkUcret();

    @Override
    public BigDecimal getToplamFiyat() {
        return sarilanBilesen.getToplamFiyat().add(getEkUcret());
    }

    @Override
    public String getAciklama() {
        return sarilanBilesen.getAciklama() + " + " + getHizmetAdi();
    }

    @Override
    public List<RezervasyonEkHizmet> getEkHizmetler() {
        List<RezervasyonEkHizmet> liste = new ArrayList<>(sarilanBilesen.getEkHizmetler());
        liste.add(new RezervasyonEkHizmet(getHizmetKodu(), getHizmetAdi(), getEkUcret()));
        return liste;
    }
}
