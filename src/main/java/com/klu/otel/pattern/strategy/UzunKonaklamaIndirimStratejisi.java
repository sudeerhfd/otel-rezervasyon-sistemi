package com.klu.otel.pattern.strategy;

import com.klu.otel.model.BaseRoom;
import com.klu.otel.model.enums.FiyatStratejiTipi;
import com.klu.otel.pattern.singleton.OtelKurallariYoneticisi;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

@Component
public class UzunKonaklamaIndirimStratejisi implements FiyatlandirmaStratejisi {

    private static final BigDecimal INDIRIM_CARPANI = new BigDecimal("0.88"); // %12 indirim

    @Override
    public FiyatStratejiTipi getTip() {
        return FiyatStratejiTipi.UZUN_KONAKLAMA;
    }

    @Override
    public String getAciklama() {
        return "Uzun konaklama tarifesi (5+ gece konaklamalarda %12 indirim)";
    }

    @Override
    public BigDecimal hesapla(BaseRoom oda, LocalDate girisTarihi, LocalDate cikisTarihi) {
        long geceSayisi = ChronoUnit.DAYS.between(girisTarihi, cikisTarihi);
        BigDecimal taban = oda.getGecelikFiyat().multiply(BigDecimal.valueOf(geceSayisi));
        int esik = OtelKurallariYoneticisi.getInstance().getUzunKonaklamaEsigi();
        if (geceSayisi >= esik) {
            taban = taban.multiply(INDIRIM_CARPANI);
        }
        return taban.setScale(2, RoundingMode.HALF_UP);
    }
}
