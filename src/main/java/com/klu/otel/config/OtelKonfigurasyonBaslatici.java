package com.klu.otel.config;

import com.klu.otel.pattern.singleton.OtelKurallariYoneticisi;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;

@Configuration
public class OtelKonfigurasyonBaslatici {

    @Value("${app.otel.adi:KLU Grand Palace Hotel}")
    private String otelAdi;

    @Value("${app.otel.kdv-orani:0.10}")
    private BigDecimal kdvOrani;

    @Value("${app.otel.check-in-saati:14:00}")
    private String checkInSaati;

    @Value("${app.otel.check-out-saati:12:00}")
    private String checkOutSaati;

    @Value("${app.otel.iptal-suresi-saat:6}")
    private int iptalSuresiSaat;

    @PostConstruct
    public void init() {
        OtelKurallariYoneticisi.getInstance().yapilandir(otelAdi, kdvOrani, checkInSaati, checkOutSaati);
        OtelKurallariYoneticisi.getInstance().iptalSuresiSaatAyarla(iptalSuresiSaat);
    }
}
