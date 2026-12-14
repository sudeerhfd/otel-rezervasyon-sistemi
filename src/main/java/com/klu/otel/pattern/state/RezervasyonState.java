package com.klu.otel.pattern.state;

import com.klu.otel.model.Rezervasyon;
import com.klu.otel.model.enums.RezervasyonDurum;

/**
 * STATE TASARIM DESENI
 * Rezervasyonun mevcut durumuna gore izin verilen davranislari ve durum gecislerini tanimlar.
 */
public interface RezervasyonState {
    RezervasyonDurum getDurum();
    void onayla(Rezervasyon rezervasyon);
    void iptalEt(Rezervasyon rezervasyon, IptalPolitikasi politika);
    void checkInYap(Rezervasyon rezervasyon);
    void checkOutYap(Rezervasyon rezervasyon);
}
