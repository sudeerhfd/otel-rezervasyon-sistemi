package com.klu.otel.pattern.decorator;

import java.math.BigDecimal;

public class GecCikisDecorator extends OdaFiyatDecorator {

    private static final BigDecimal GEC_CIKIS_UCRETI = new BigDecimal("500.00");

    public GecCikisDecorator(OdaHizmetBileseni sarilanBilesen) {
        super(sarilanBilesen);
    }

    @Override
    protected String getHizmetKodu() {
        return "GEC_CIKIS";
    }

    @Override
    protected String getHizmetAdi() {
        return "Gec Check-Out (16:00'a kadar)";
    }

    @Override
    protected BigDecimal getEkUcret() {
        return GEC_CIKIS_UCRETI;
    }
}
