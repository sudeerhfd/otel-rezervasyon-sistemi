package com.klu.otel.pattern.state;

import com.klu.otel.exception.IsKuraliIhlaliException;
import com.klu.otel.model.Rezervasyon;
import com.klu.otel.model.enums.RezervasyonDurum;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
public class BeklemedeState implements RezervasyonState {

    @Override
    public RezervasyonDurum getDurum() {
        return RezervasyonDurum.BEKLEMEDE;
    }

    @Override
    public void onayla(Rezervasyon rezervasyon) {
        if (rezervasyon.tarihiGecmisMi(LocalDate.now())) {
            throw new IsKuraliIhlaliException("Tarihi gecmis rezervasyon onaylanamaz.");
        }
        rezervasyon.setDurum(RezervasyonDurum.ONAYLANDI);
    }

    @Override
    public void iptalEt(Rezervasyon rezervasyon, IptalPolitikasi politika) {
        if (rezervasyon.tarihiGecmisMi(politika.simdi().toLocalDate())) {
            throw new IsKuraliIhlaliException("Tarihi gecmis rezervasyon iptal edilemez.");
        }
        rezervasyon.setDurum(RezervasyonDurum.IPTAL_EDILDI);
    }

    @Override
    public void checkInYap(Rezervasyon rezervasyon) {
        throw new IsKuraliIhlaliException("Beklemedeki rezervasyon once onaylanmalidir, dogrudan check-in yapilamaz.");
    }

    @Override
    public void checkOutYap(Rezervasyon rezervasyon) {
        throw new IsKuraliIhlaliException("Beklemedeki rezervasyon icin check-out yapilamaz.");
    }
}
