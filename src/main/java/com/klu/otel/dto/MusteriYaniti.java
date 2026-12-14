package com.klu.otel.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record MusteriYaniti(
        Long id,
        String musteriNo,
        String ad,
        String soyad,
        String eposta,
        String telefon,
        String kullaniciAdi,
        String adres,
        int toplamKonaklama,
        LocalDateTime olusturmaTarihi
) {}
