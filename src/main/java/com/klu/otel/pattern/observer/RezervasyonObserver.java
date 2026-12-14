package com.klu.otel.pattern.observer;

/**
 * OBSERVER TASARIM DESENI
 * Rezervasyon olaylarinda bilgilendirilen gozlemci bilesenlerin ortak arayuzu.
 */
public interface RezervasyonObserver {
    void olayGerceklesti(RezervasyonOlayi olay);
}
