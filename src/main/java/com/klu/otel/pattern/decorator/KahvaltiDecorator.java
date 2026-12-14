package com.klu.otel.pattern.decorator;

import java.math.BigDecimal;

public class KahvaltiDecorator extends OdaFiyatDecorator {

    private static final BigDecimal KISI_BASI_GUNLUK_KAHVALTI = new BigDecimal("250.00");
    private final long geceSayisi;
    private final int kisiSayisi;

    public KahvaltiDecorator(OdaHizmetBileseni sarilanBilesen, long geceSayisi, int kisiSayisi) {
        super(sarilanBilesen);
        this.geceSayisi = geceSayisi;
        this.kisiSayisi = kisiSayisi;
    }

    @Override
    protected String getHizmetKodu() {
        return "KAHVALTI";
    }

    @Override
    protected String getHizmetAdi() {
        return "Acik Bufe Kahvalti (" + kisiSayisi + " kisi x " + geceSayisi + " gun)";
    }

    @Override
    protected BigDecimal getEkUcret() {
        return KISI_BASI_GUNLUK_KAHVALTI
                .multiply(BigDecimal.valueOf(geceSayisi))
                .multiply(BigDecimal.valueOf(kisiSayisi));
    }
}
