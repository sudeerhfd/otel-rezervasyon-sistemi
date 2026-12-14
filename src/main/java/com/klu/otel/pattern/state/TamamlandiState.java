package com.klu.otel.pattern.state;

import com.klu.otel.exception.IsKuraliIhlaliException;
import com.klu.otel.model.Rezervasyon;
import com.klu.otel.model.enums.RezervasyonDurum;
import org.springframework.stereotype.Component;

@Component
public class TamamlandiState implements RezervasyonState {

    @Override
    public RezervasyonDurum getDurum() {
        return RezervasyonDurum.TAMAMLANDI;
    }

    @Override
    public void onayla(Rezervasyon rezervasyon) {
        throw new IsKuraliIhlaliException("Tamamlanmis rezervasyon onaylanamaz.");
    }

    @Override
    public void iptalEt(Rezervasyon rezervasyon, IptalPolitikasi politika) {
        throw new IsKuraliIhlaliException("Tamamlanmis rezervasyon iptal edilemez.");
    }

    @Override
    public void checkInYap(Rezervasyon rezervasyon) {
        throw new IsKuraliIhlaliException("Tamamlanmis rezervasyon icin tekrar check-in yapilamaz.");
    }

    @Override
    public void checkOutYap(Rezervasyon rezervasyon) {
        throw new IsKuraliIhlaliException("Bu rezervasyon zaten check-out ile tamamlanmistir.");
    }
}
