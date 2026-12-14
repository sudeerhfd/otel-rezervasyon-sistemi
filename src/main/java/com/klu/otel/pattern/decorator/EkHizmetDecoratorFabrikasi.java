package com.klu.otel.pattern.decorator;

import com.klu.otel.exception.IsKuraliIhlaliException;
import java.util.List;
import java.util.Map;

/**
 * Secilen ek hizmet kodlarini harita uzerinden Decorator zincirine uygular.
 */
public final class EkHizmetDecoratorFabrikasi {

    @FunctionalInterface
    private interface DecoratorSarici {
        OdaHizmetBileseni sar(OdaHizmetBileseni mevcut, long geceSayisi, int kisiSayisi);
    }

    private static final Map<String, DecoratorSarici> SARICILAR = Map.of(
            "KAHVALTI", (bilesen, gece, kisi) -> new KahvaltiDecorator(bilesen, gece, kisi),
            "SPA", (bilesen, gece, kisi) -> new SpaDecorator(bilesen, gece),
            "GEC_CIKIS", (bilesen, gece, kisi) -> new GecCikisDecorator(bilesen)
    );

    private EkHizmetDecoratorFabrikasi() {
    }

    public static OdaHizmetBileseni uygula(OdaHizmetBileseni temel, List<String> hizmetKodlari,
                                            long geceSayisi, int kisiSayisi) {
        OdaHizmetBileseni guncel = temel;
        if (hizmetKodlari == null || hizmetKodlari.isEmpty()) {
            return guncel;
        }
        for (String kod : hizmetKodlari.stream().map(String::trim).map(String::toUpperCase).distinct().toList()) {
            DecoratorSarici sarici = SARICILAR.get(kod);
            if (sarici == null) {
                throw new IsKuraliIhlaliException("Gecersiz ek hizmet kodu: " + kod);
            }
            guncel = sarici.sar(guncel, geceSayisi, kisiSayisi);
        }
        return guncel;
    }
}
