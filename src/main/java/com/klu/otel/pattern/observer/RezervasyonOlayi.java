package com.klu.otel.pattern.observer;

import com.klu.otel.model.Rezervasyon;
import java.time.LocalDateTime;

public record RezervasyonOlayi(
        RezervasyonOlayTipi olayTipi,
        Rezervasyon rezervasyon,
        String detay,
        LocalDateTime zaman
) {
    public static RezervasyonOlayi of(RezervasyonOlayTipi tip, Rezervasyon rezervasyon, String detay) {
        return new RezervasyonOlayi(tip, rezervasyon, detay, LocalDateTime.now());
    }
}
