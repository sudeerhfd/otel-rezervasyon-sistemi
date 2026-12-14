package com.klu.otel.pattern.strategy;

import com.klu.otel.model.BaseRoom;
import com.klu.otel.model.enums.FiyatStratejiTipi;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;

@Component
public class HaftaSonuFiyatStratejisi implements FiyatlandirmaStratejisi {

    private static final BigDecimal HAFTA_SONU_CARPANI = new BigDecimal("1.15");

    @Override
    public FiyatStratejiTipi getTip() {
        return FiyatStratejiTipi.HAFTA_SONU;
    }

    @Override
    public String getAciklama() {
        return "Hafta sonu tarifesi (Cuma ve Cumartesi geceleri %15 farkli)";
    }

    @Override
    public BigDecimal hesapla(BaseRoom oda, LocalDate girisTarihi, LocalDate cikisTarihi) {
        BigDecimal toplam = BigDecimal.ZERO;
        LocalDate gun = girisTarihi;
        while (gun.isBefore(cikisTarihi)) {
            DayOfWeek haftaninGunu = gun.getDayOfWeek();
            boolean haftaSonu = haftaninGunu == DayOfWeek.FRIDAY || haftaninGunu == DayOfWeek.SATURDAY;
            BigDecimal gunluk = haftaSonu
                    ? oda.getGecelikFiyat().multiply(HAFTA_SONU_CARPANI)
                    : oda.getGecelikFiyat();
            toplam = toplam.add(gunluk);
            gun = gun.plusDays(1);
        }
        return toplam.setScale(2, RoundingMode.HALF_UP);
    }
}
