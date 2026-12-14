package com.klu.otel.pattern.decorator;

import java.math.BigDecimal;

public class SpaDecorator extends OdaFiyatDecorator {

    private static final BigDecimal GUNLUK_SPA_UCRETI = new BigDecimal("400.00");
    private final long geceSayisi;

    public SpaDecorator(OdaHizmetBileseni sarilanBilesen, long geceSayisi) {
        super(sarilanBilesen);
        this.geceSayisi = geceSayisi;
    }

    @Override
    protected String getHizmetKodu() {
        return "SPA";
    }

    @Override
    protected String getHizmetAdi() {
        return "SPA ve Termal Havuz Erisimi (" + geceSayisi + " gun)";
    }

    @Override
    protected BigDecimal getEkUcret() {
        return GUNLUK_SPA_UCRETI.multiply(BigDecimal.valueOf(geceSayisi));
    }
}
