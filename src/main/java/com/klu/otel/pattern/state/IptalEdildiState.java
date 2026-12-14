package com.klu.otel.pattern.state;

import com.klu.otel.exception.IsKuraliIhlaliException;
import com.klu.otel.model.Rezervasyon;
import com.klu.otel.model.enums.RezervasyonDurum;
import org.springframework.stereotype.Component;

@Component
public class IptalEdildiState implements RezervasyonState {

    @Override
    public RezervasyonDurum getDurum() {
        return RezervasyonDurum.IPTAL_EDILDI;
    }

    @Override
    public void onayla(Rezervasyon rezervasyon) {
        throw new IsKuraliIhlaliException("Iptal edilmis rezervasyon onaylanamaz.");
    }

    @Override
    public void iptalEt(Rezervasyon rezervasyon, IptalPolitikasi politika) {
        throw new IsKuraliIhlaliException("Rezervasyon zaten iptal edilmistir.");
    }

    @Override
    public void checkInYap(Rezervasyon rezervasyon) {
        throw new IsKuraliIhlaliException("Iptal edilmis rezervasyon icin check-in yapilamaz.");
    }

    @Override
    public void checkOutYap(Rezervasyon rezervasyon) {
        throw new IsKuraliIhlaliException("Iptal edilmis rezervasyon icin check-out yapilamaz.");
    }
}
