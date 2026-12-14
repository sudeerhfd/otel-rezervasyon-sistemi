package com.klu.otel.pattern.singleton;

import java.math.BigDecimal;
import java.time.LocalTime;

/**
 * SINGLETON TASARIM DESENI
 * Otel genelindeki merkezi sistem kurallarini (check-in/out saatleri, KDV orani,
 * para birimi, otel adi) uygulama boyunca tek bir thread-safe ornek uzerinden yonetir.
 */
public final class OtelKurallariYoneticisi {

    private static volatile OtelKurallariYoneticisi instance;

    private volatile String otelAdi = "KLU Grand Palace Hotel";
    private volatile BigDecimal kdvOrani = new BigDecimal("0.10");
    private volatile String checkInSaati = "14:00";
    private volatile String checkOutSaati = "12:00";
    private volatile String paraBirimi = "TRY";
    private volatile int minKonaklamaGunu = 1;
    private volatile int uzunKonaklamaEsigi = 5;
    private volatile int iptalSuresiSaat = 6;

    private OtelKurallariYoneticisi() {
    }

    public static OtelKurallariYoneticisi getInstance() {
        if (instance == null) {
            synchronized (OtelKurallariYoneticisi.class) {
                if (instance == null) {
                    instance = new OtelKurallariYoneticisi();
                }
            }
        }
        return instance;
    }

    public synchronized void yapilandir(String otelAdi, BigDecimal kdvOrani,
                                        String checkInSaati, String checkOutSaati) {
        if (otelAdi != null && !otelAdi.isBlank()) {
            this.otelAdi = otelAdi;
        }
        if (kdvOrani != null && kdvOrani.compareTo(BigDecimal.ZERO) >= 0) {
            this.kdvOrani = kdvOrani;
        }
        if (checkInSaati != null && !checkInSaati.isBlank()) {
            this.checkInSaati = checkInSaati;
        }
        if (checkOutSaati != null && !checkOutSaati.isBlank()) {
            this.checkOutSaati = checkOutSaati;
        }
    }

    public synchronized void iptalSuresiSaatAyarla(int saat) {
        if (saat >= 0 && saat <= 720) {
            this.iptalSuresiSaat = saat;
        }
    }

    public int getIptalSuresiSaat() {
        return iptalSuresiSaat;
    }

    public LocalTime getCheckInLocalTime() {
        try {
            return LocalTime.parse(checkInSaati);
        } catch (Exception e) {
            return LocalTime.of(14, 0);
        }
    }

    public String getOtelAdi() {
        return otelAdi;
    }

    public BigDecimal getKdvOrani() {
        return kdvOrani;
    }

    public String getCheckInSaati() {
        return checkInSaati;
    }

    public String getCheckOutSaati() {
        return checkOutSaati;
    }

    public String getParaBirimi() {
        return paraBirimi;
    }

    public int getMinKonaklamaGunu() {
        return minKonaklamaGunu;
    }

    public int getUzunKonaklamaEsigi() {
        return uzunKonaklamaEsigi;
    }
}
