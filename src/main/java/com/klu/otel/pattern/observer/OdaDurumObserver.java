package com.klu.otel.pattern.observer;

import com.klu.otel.model.BaseRoom;
import com.klu.otel.model.enums.OdaDurum;
import com.klu.otel.model.enums.RezervasyonDurum;
import com.klu.otel.pattern.state.OdaStateBaglami;
import com.klu.otel.repository.OdaRepository;
import com.klu.otel.repository.RezervasyonRepository;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Rezervasyon yasam dongusu olaylarinda ilgili odanin durumunu otomatik guncelleyen Observer.
 */
@Component
@Order(1)
public class OdaDurumObserver implements RezervasyonObserver {

    private final OdaRepository odaRepository;
    private final RezervasyonRepository rezervasyonRepository;
    private final OdaStateBaglami odaStateBaglami;
    private final Map<RezervasyonOlayTipi, Consumer<RezervasyonOlayi>> isleyiciler =
            new EnumMap<>(RezervasyonOlayTipi.class);

    public OdaDurumObserver(OdaRepository odaRepository,
                            RezervasyonRepository rezervasyonRepository,
                            OdaStateBaglami odaStateBaglami) {
        this.odaRepository = odaRepository;
        this.rezervasyonRepository = rezervasyonRepository;
        this.odaStateBaglami = odaStateBaglami;

        isleyiciler.put(RezervasyonOlayTipi.OLUSTURULDU, this::rezerveIsaretle);
        isleyiciler.put(RezervasyonOlayTipi.ONAYLANDI, this::rezerveIsaretle);
        isleyiciler.put(RezervasyonOlayTipi.CHECK_IN, olay -> {
            BaseRoom oda = olay.rezervasyon().getOda();
            odaStateBaglami.durumDegistir(oda, OdaDurum.DOLU);
            odaRepository.save(oda);
        });
        isleyiciler.put(RezervasyonOlayTipi.CHECK_OUT, olay -> {
            BaseRoom oda = olay.rezervasyon().getOda();
            odaStateBaglami.durumDegistir(oda, OdaDurum.TEMIZLIKTE);
            odaRepository.save(oda);
        });
        isleyiciler.put(RezervasyonOlayTipi.IPTAL_EDILDI, this::iptalSonrasiMusaitlikGuncelle);
    }

    private void rezerveIsaretle(RezervasyonOlayi olay) {
        BaseRoom oda = olay.rezervasyon().getOda();
        if (oda.getDurum() == OdaDurum.MUSAIT) {
            odaStateBaglami.durumDegistir(oda, OdaDurum.REZERVE);
            odaRepository.save(oda);
        }
    }

    private void iptalSonrasiMusaitlikGuncelle(RezervasyonOlayi olay) {
        BaseRoom oda = olay.rezervasyon().getOda();
        boolean baskaAktifVar = rezervasyonRepository.odadaAktifRezervasyonVarMi(
                oda.getId(),
                List.of(RezervasyonDurum.BEKLEMEDE, RezervasyonDurum.ONAYLANDI, RezervasyonDurum.KONAKLAMADA)
        );
        if (!baskaAktifVar && oda.getDurum() == OdaDurum.REZERVE) {
            odaStateBaglami.durumDegistir(oda, OdaDurum.MUSAIT);
            odaRepository.save(oda);
        }
    }

    @Override
    public void olayGerceklesti(RezervasyonOlayi olay) {
        Consumer<RezervasyonOlayi> isleyici = isleyiciler.get(olay.olayTipi());
        if (isleyici != null) {
            isleyici.accept(olay);
        }
    }
}
