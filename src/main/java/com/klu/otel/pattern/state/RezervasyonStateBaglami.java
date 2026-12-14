package com.klu.otel.pattern.state;

import com.klu.otel.exception.IsKuraliIhlaliException;
import com.klu.otel.model.Rezervasyon;
import com.klu.otel.model.enums.RezervasyonDurum;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * State Context: Rezervasyonun mevcut durumuna karsilik gelen State nesnesini
 * EnumMap uzerinden cozerek islemi ilgili durum sinifina devreder.
 */
@Component
public class RezervasyonStateBaglami {

    private final Map<RezervasyonDurum, RezervasyonState> durumHaritasi =
            new EnumMap<>(RezervasyonDurum.class);

    public RezervasyonStateBaglami(List<RezervasyonState> durumlar) {
        for (RezervasyonState durum : durumlar) {
            durumHaritasi.put(durum.getDurum(), durum);
        }
    }

    private RezervasyonState durumGetir(Rezervasyon rezervasyon) {
        RezervasyonState state = durumHaritasi.get(rezervasyon.getDurum());
        if (state == null) {
            throw new IsKuraliIhlaliException("Tanimsiz rezervasyon durumu: " + rezervasyon.getDurum());
        }
        return state;
    }

    public void onayla(Rezervasyon rezervasyon) {
        durumGetir(rezervasyon).onayla(rezervasyon);
    }

    public void iptalEt(Rezervasyon rezervasyon, IptalPolitikasi politika) {
        durumGetir(rezervasyon).iptalEt(rezervasyon, politika);
    }

    public void checkInYap(Rezervasyon rezervasyon) {
        durumGetir(rezervasyon).checkInYap(rezervasyon);
    }

    public void checkOutYap(Rezervasyon rezervasyon) {
        durumGetir(rezervasyon).checkOutYap(rezervasyon);
    }
}
