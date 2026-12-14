package com.klu.otel.pattern.observer;

import com.klu.otel.model.IslemLog;
import com.klu.otel.repository.IslemLogRepository;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Tum rezervasyon ve odeme olaylarini denetim tablosuna yazan Observer.
 */
@Component
@Order(3)
public class IslemLogObserver implements RezervasyonObserver {

    private final IslemLogRepository islemLogRepository;

    public IslemLogObserver(IslemLogRepository islemLogRepository) {
        this.islemLogRepository = islemLogRepository;
    }

    @Override
    public void olayGerceklesti(RezervasyonOlayi olay) {
        islemLogRepository.save(new IslemLog(
                olay.olayTipi().name(),
                olay.rezervasyon().getRezervasyonKodu(),
                olay.detay()
        ));
    }
}
