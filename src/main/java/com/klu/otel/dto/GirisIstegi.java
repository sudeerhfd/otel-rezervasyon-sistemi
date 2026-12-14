package com.klu.otel.dto;

import jakarta.validation.constraints.NotBlank;

public record GirisIstegi(
        @NotBlank(message = "Kullanici adi, e-posta veya musteri/personel no giriniz.") String kimlik,
        @NotBlank(message = "Sifre bos olamaz.") String sifre
) {}
