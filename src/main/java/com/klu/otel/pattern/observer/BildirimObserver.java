package com.klu.otel.pattern.observer;

import com.klu.otel.model.Bildirim;
import com.klu.otel.model.Rezervasyon;
import com.klu.otel.repository.BildirimRepository;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.Map;

/**
 * Rezervasyon olaylarinda musteriye sistem ici bildirim kaydeden Observer.
 */
@Component
@Order(2)
public class BildirimObserver implements RezervasyonObserver {

    private final BildirimRepository bildirimRepository;
    private final Map<RezervasyonOlayTipi, String> baslikHaritasi = new EnumMap<>(RezervasyonOlayTipi.class);

    public BildirimObserver(BildirimRepository bildirimRepository) {
        this.bildirimRepository = bildirimRepository;
        baslikHaritasi.put(RezervasyonOlayTipi.OLUSTURULDU, "Rezervasyon Olusturuldu");
        baslikHaritasi.put(RezervasyonOlayTipi.ONAYLANDI, "Rezervasyon Onaylandi");
        baslikHaritasi.put(RezervasyonOlayTipi.IPTAL_EDILDI, "Rezervasyon Iptal Edildi");
        baslikHaritasi.put(RezervasyonOlayTipi.CHECK_IN, "Check-In Tamamlandi");
        baslikHaritasi.put(RezervasyonOlayTipi.CHECK_OUT, "Check-Out Tamamlandi");
        baslikHaritasi.put(RezervasyonOlayTipi.ODEME_ALINDI, "Odeme Kaydi Alindi");
        baslikHaritasi.put(RezervasyonOlayTipi.ODEME_IADE_EDILDI, "Odeme Iade Edildi");
    }

    @Override
    public void olayGerceklesti(RezervasyonOlayi olay) {
        Rezervasyon rez = olay.rezervasyon();
        String baslik = baslikHaritasi.getOrDefault(olay.olayTipi(), "Rezervasyon Bildirimi");
        String mesaj = String.format("Rezervasyon %s (Oda %s): %s",
                rez.getRezervasyonKodu(),
                rez.getOda().getOdaNumarasi(),
                olay.detay());
        bildirimRepository.save(new Bildirim(rez.getMusteri(), baslik, mesaj));
    }
}
