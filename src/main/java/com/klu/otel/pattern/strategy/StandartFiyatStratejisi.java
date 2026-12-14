package com.klu.otel.pattern.strategy;

import com.klu.otel.model.BaseRoom;
import com.klu.otel.model.enums.FiyatStratejiTipi;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

@Component
public class StandartFiyatStratejisi implements FiyatlandirmaStratejisi {

    @Override
    public FiyatStratejiTipi getTip() {
        return FiyatStratejiTipi.STANDART;
    }

    @Override
    public String getAciklama() {
        return "Standart tarife (gece sayisi x oda gecelik fiyati)";
    }

    @Override
    public BigDecimal hesapla(BaseRoom oda, LocalDate girisTarihi, LocalDate cikisTarihi) {
        long geceSayisi = ChronoUnit.DAYS.between(girisTarihi, cikisTarihi);
        return oda.getGecelikFiyat()
                .multiply(BigDecimal.valueOf(geceSayisi))
                .setScale(2, RoundingMode.HALF_UP);
    }
}
