package com.klu.otel.dto;

import java.math.BigDecimal;
import java.util.List;

public record MusteriDetayYaniti(
        MusteriYaniti musteri,
        List<RezervasyonYaniti> rezervasyonlar,
        List<RezervasyonYaniti> gecmisKonaklamalar,
        List<OdemeYaniti> odemeler,
        BigDecimal toplamOdenen
) {}
