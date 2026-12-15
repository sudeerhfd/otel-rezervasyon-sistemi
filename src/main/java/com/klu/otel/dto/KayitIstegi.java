package com.klu.otel.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record KayitIstegi(
        @NotBlank(message = "Ad bos olamaz.") String ad,
        @NotBlank(message = "Soyad bos olamaz.") String soyad,
        @NotBlank(message = "E-posta bos olamaz.") @Email(message = "Gecerli bir e-posta adresi giriniz.") String eposta,
        @NotBlank(message = "Telefon bos olamaz.") String telefon,
        @NotBlank(message = "Kullanici adi bos olamaz.") @Size(min = 3, max = 50, message = "Kullanici adi 3-50 karakter olmalidir.") String kullaniciAdi,
        @NotBlank(message = "Sifre bos olamaz.") @Size(min = 6, message = "Sifre en az 6 karakter olmalidir.") String sifre,
        String adres
) {}
