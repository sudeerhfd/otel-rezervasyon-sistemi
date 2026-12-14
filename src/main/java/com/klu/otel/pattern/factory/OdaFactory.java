package com.klu.otel.pattern.factory;

import com.klu.otel.exception.IsKuraliIhlaliException;
import com.klu.otel.model.BaseRoom;
import com.klu.otel.model.DeluxeOda;
import com.klu.otel.model.StandartOda;
import com.klu.otel.model.SuitOda;
import com.klu.otel.model.enums.OdaTipi;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.Map;

/**
 * FACTORY TASARIM DESENI
 * Oda tipine gore uygun BaseRoom alt sinifini (StandartOda, DeluxeOda, SuitOda)
 * varsayilan donanimlari ve dogrulamalariyla olusturur.
 */
@Component
public class OdaFactory {

    @FunctionalInterface
    private interface OdaOlusturucu {
        BaseRoom olustur(String odaNumarasi, int kapasite, BigDecimal gecelikFiyat,
                          String ozellikler, int kat);
    }

    private final Map<OdaTipi, OdaOlusturucu> olusturucular = new EnumMap<>(OdaTipi.class);

    public OdaFactory() {
        olusturucular.put(OdaTipi.STANDART, (no, kap, fiyat, ozellik, kat) ->
                new StandartOda(
                        no,
                        kap > 0 ? kap : 2,
                        fiyat,
                        (ozellik == null || ozellik.isBlank()) ? "Wi-Fi, Klima, LED TV, Calisma Masasi" : ozellik,
                        kat > 0 ? kat : 1
                ));

        olusturucular.put(OdaTipi.DELUXE, (no, kap, fiyat, ozellik, kat) ->
                new DeluxeOda(
                        no,
                        kap > 0 ? kap : 3,
                        fiyat,
                        (ozellik == null || ozellik.isBlank()) ? "Wi-Fi, Smart TV, Balkon, Kahve Makinesi, Minibar" : ozellik,
                        kat > 0 ? kat : 2,
                        true,
                        "Deniz ve Sehir Manzarasi"
                ));

        olusturucular.put(OdaTipi.SUIT, (no, kap, fiyat, ozellik, kat) ->
                new SuitOda(
                        no,
                        kap > 0 ? kap : 4,
                        fiyat,
                        (ozellik == null || ozellik.isBlank()) ? "Wi-Fi, Jakuzi, Ayri Oturma Odasi, VIP Ikram, Panoramik Manzara" : ozellik,
                        kat > 0 ? kat : 3,
                        true,
                        true
                ));
    }

    public BaseRoom odaOlustur(OdaTipi odaTipi, String odaNumarasi, int kapasite,
                               BigDecimal gecelikFiyat, String ozellikler, int kat) {
        return odaOlustur(odaTipi, odaNumarasi, kapasite, gecelikFiyat, ozellikler, kat, null);
    }

    public BaseRoom odaOlustur(OdaTipi odaTipi, String odaNumarasi, int kapasite,
                               BigDecimal gecelikFiyat, String ozellikler, int kat, String resimUrl) {
        if (odaTipi == null) {
            throw new IsKuraliIhlaliException("Oda tipi bos olamaz.");
        }
        if (odaNumarasi == null || odaNumarasi.isBlank()) {
            throw new IsKuraliIhlaliException("Oda numarasi bos olamaz.");
        }
        if (gecelikFiyat == null || gecelikFiyat.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IsKuraliIhlaliException("Gecelik fiyat sifirdan buyuk olmalidir.");
        }
        OdaOlusturucu olusturucu = olusturucular.get(odaTipi);
        if (olusturucu == null) {
            throw new IsKuraliIhlaliException("Desteklenmeyen oda tipi: " + odaTipi);
        }
        BaseRoom oda = olusturucu.olustur(odaNumarasi.trim().toUpperCase(), kapasite, gecelikFiyat, ozellikler, kat);
        oda.setResimUrl((resimUrl == null || resimUrl.isBlank()) ? varsayilanResimUrl(odaTipi) : resimUrl.trim());
        return oda;
    }

    public static String varsayilanResimUrl(OdaTipi odaTipi) {
        if (odaTipi == null) {
            return "/images/rooms/standart-1.jpg";
        }
        return switch (odaTipi) {
            case STANDART -> "/images/rooms/standart-1.jpg";
            case DELUXE -> "/images/rooms/deluxe-1.jpg";
            case SUIT -> "/images/rooms/suit-1.jpg";
        };
    }
}
