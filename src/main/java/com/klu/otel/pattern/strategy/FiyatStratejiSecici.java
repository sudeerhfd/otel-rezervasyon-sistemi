package com.klu.otel.pattern.strategy;

import com.klu.otel.model.enums.FiyatStratejiTipi;
import com.klu.otel.pattern.singleton.OtelKurallariYoneticisi;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Strateji siniflarini tip bazli haritalayan secici bilesen.
 */
@Component
public class FiyatStratejiSecici {

    private final Map<FiyatStratejiTipi, FiyatlandirmaStratejisi> stratejiler =
            new EnumMap<>(FiyatStratejiTipi.class);

    public FiyatStratejiSecici(List<FiyatlandirmaStratejisi> stratejiListesi) {
        for (FiyatlandirmaStratejisi strateji : stratejiListesi) {
            stratejiler.put(strateji.getTip(), strateji);
        }
    }

    public FiyatlandirmaStratejisi stratejiGetir(FiyatStratejiTipi tip,
                                                 LocalDate girisTarihi,
                                                 LocalDate cikisTarihi) {
        if (tip != null && stratejiler.containsKey(tip)) {
            return stratejiler.get(tip);
        }
        return otomatikSec(girisTarihi, cikisTarihi);
    }

    public FiyatlandirmaStratejisi otomatikSec(LocalDate girisTarihi, LocalDate cikisTarihi) {
        long gece = ChronoUnit.DAYS.between(girisTarihi, cikisTarihi);
        int esik = OtelKurallariYoneticisi.getInstance().getUzunKonaklamaEsigi();
        if (gece >= esik) {
            return stratejiler.get(FiyatStratejiTipi.UZUN_KONAKLAMA);
        }
        LocalDate gun = girisTarihi;
        while (gun.isBefore(cikisTarihi)) {
            if (gun.getDayOfWeek() == DayOfWeek.FRIDAY || gun.getDayOfWeek() == DayOfWeek.SATURDAY) {
                return stratejiler.get(FiyatStratejiTipi.HAFTA_SONU);
            }
            gun = gun.plusDays(1);
        }
        return stratejiler.get(FiyatStratejiTipi.STANDART);
    }
}
