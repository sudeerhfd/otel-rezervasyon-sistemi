package com.klu.otel.dto;

import com.klu.otel.model.enums.KullaniciRol;
import java.util.List;

public record GirisYaniti(
        String token,
        Long id,
        String ad,
        String soyad,
        String eposta,
        String telefon,
        String kullaniciAdi,
        String kullaniciKodu,
        KullaniciRol rol,
        List<String> yetkiler
) {}
