package com.klu.otel.pattern.observer;

import org.springframework.stereotype.Component;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Observer Subject: Kayitli gozlemcileri tutar ve olay gerceklestiginde hepsini bilgilendirir.
 */
@Component
public class RezervasyonOlayYoneticisi {

    private final List<RezervasyonObserver> gozlemciler = new CopyOnWriteArrayList<>();

    public RezervasyonOlayYoneticisi(List<RezervasyonObserver> baslangicGozlemcileri) {
        if (baslangicGozlemcileri != null) {
            this.gozlemciler.addAll(baslangicGozlemcileri);
        }
    }

    public void gozlemciEkle(RezervasyonObserver observer) {
        if (observer != null && !gozlemciler.contains(observer)) {
            gozlemciler.add(observer);
        }
    }

    public void gozlemciCikar(RezervasyonObserver observer) {
        gozlemciler.remove(observer);
    }

    public void olayYayinla(RezervasyonOlayi olay) {
        for (RezervasyonObserver observer : gozlemciler) {
            observer.olayGerceklesti(olay);
        }
    }
}
