package com.klu.otel.pattern.state;

import com.klu.otel.exception.IsKuraliIhlaliException;
import com.klu.otel.model.Rezervasyon;
import com.klu.otel.model.enums.RezervasyonDurum;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class KonaklamadaState implements RezervasyonState {

    @Override
    public RezervasyonDurum getDurum() {
        return RezervasyonDurum.KONAKLAMADA;
    }

    @Override
    public void onayla(Rezervasyon rezervasyon) {
        throw new IsKuraliIhlaliException("Aktif konaklamadaki rezervasyon tekrar onaylanamaz.");
    }

    @Override
    public void iptalEt(Rezervasyon rezervasyon, IptalPolitikasi politika) {
        throw new IsKuraliIhlaliException("Check-in yapilmis aktif konaklama iptal edilemez; check-out islemi uygulanmalidir.");
    }

    @Override
    public void checkInYap(Rezervasyon rezervasyon) {
        throw new IsKuraliIhlaliException("Bu rezervasyon icin check-in zaten yapilmistir.");
    }

    @Override
    public void checkOutYap(Rezervasyon rezervasyon) {
        rezervasyon.setDurum(RezervasyonDurum.TAMAMLANDI);
        rezervasyon.setCheckOutTarihi(LocalDateTime.now());
        rezervasyon.getMusteri().konaklamaSayisiniArtir();
    }
}
