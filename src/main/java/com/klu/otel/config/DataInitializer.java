package com.klu.otel.config;

import com.klu.otel.model.*;
import com.klu.otel.model.enums.*;
import com.klu.otel.pattern.builder.RezervasyonBuilder;
import com.klu.otel.pattern.factory.OdaFactory;
import com.klu.otel.pattern.observer.RezervasyonOlayTipi;
import com.klu.otel.pattern.observer.RezervasyonOlayYoneticisi;
import com.klu.otel.pattern.observer.RezervasyonOlayi;
import com.klu.otel.pattern.strategy.StandartFiyatStratejisi;
import com.klu.otel.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Veritabani bos oldugunda ornek personel, musteri, oda ve rezervasyon verilerini yukler.
 * Mevcut veriler varken calismaz, boylece uygulama yeniden baslatildiginda veriler korunur.
 */
@Component
@Profile("!test")
@org.springframework.core.annotation.Order(1)
public class DataInitializer implements CommandLineRunner {

    private final KullaniciRepository kullaniciRepository;
    private final MusteriRepository musteriRepository;
    private final PersonelRepository personelRepository;
    private final OdaRepository odaRepository;
    private final RezervasyonRepository rezervasyonRepository;
    private final OdemeRepository odemeRepository;
    private final OdaFactory odaFactory;
    private final PasswordEncoder passwordEncoder;
    private final RezervasyonOlayYoneticisi olayYoneticisi;

    public DataInitializer(KullaniciRepository kullaniciRepository,
                           MusteriRepository musteriRepository,
                           PersonelRepository personelRepository,
                           OdaRepository odaRepository,
                           RezervasyonRepository rezervasyonRepository,
                           OdemeRepository odemeRepository,
                           OdaFactory odaFactory,
                           PasswordEncoder passwordEncoder,
                           RezervasyonOlayYoneticisi olayYoneticisi) {
        this.kullaniciRepository = kullaniciRepository;
        this.musteriRepository = musteriRepository;
        this.personelRepository = personelRepository;
        this.odaRepository = odaRepository;
        this.rezervasyonRepository = rezervasyonRepository;
        this.odemeRepository = odemeRepository;
        this.odaFactory = odaFactory;
        this.passwordEncoder = passwordEncoder;
        this.olayYoneticisi = olayYoneticisi;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (kullaniciRepository.count() > 0) {
            return;
        }

        Personel p1 = personelRepository.save(new Personel(
                "Elif", "Yilmaz", "elif@kluotel.com", "05321001010",
                "personel1", passwordEncoder.encode("Klu#Resepsiyon2026!"),
                "PRS-101", "Resepsiyon", "Resepsiyon Sorumlusu"
        ));
        Personel mudur = new Personel(
                "Mert", "Kaya", "mert@kluotel.com", "05321001011",
                "yonetici", passwordEncoder.encode("Klu#Mudur2026!"),
                "PRS-102", "Yonetim", "Otel Muduru"
        );
        mudur.setRol(KullaniciRol.ADMIN);
        personelRepository.save(mudur);

        Musteri m1 = musteriRepository.save(new Musteri(
                "Ahmet", "Demir", "ahmet@ornek.com", "05421112233",
                "ahmet", passwordEncoder.encode("123456"),
                "MUS-1001", "Istanbul / Kadikoy"
        ));
        Musteri m2 = musteriRepository.save(new Musteri(
                "Zeynep", "Sahin", "zeynep@ornek.com", "05432223344",
                "zeynep", passwordEncoder.encode("123456"),
                "MUS-1002", "Kirklareli / Merkez"
        ));

        BaseRoom oda101 = odaRepository.save(odaFactory.odaOlustur(
                OdaTipi.STANDART, "101", 2, new BigDecimal("1800.00"),
                "Sehir Manzarali, Wi-Fi, Klima, LED TV", 1, "/images/rooms/standart-1.jpg"));
        BaseRoom oda102 = odaRepository.save(odaFactory.odaOlustur(
                OdaTipi.STANDART, "102", 2, new BigDecimal("1950.00"),
                "Cift Kisilik Yatak, Wi-Fi, Klima, Calisma Masasi", 1, "/images/rooms/standart-2.jpg"));
        odaRepository.save(odaFactory.odaOlustur(
                OdaTipi.STANDART, "103", 1, new BigDecimal("1500.00"),
                "Tek Kisilik Ekonomik Oda, Wi-Fi, Klima, Calisma Alani", 1, "/images/rooms/standart-1.jpg"));
        odaRepository.save(odaFactory.odaOlustur(
                OdaTipi.STANDART, "104", 3, new BigDecimal("2250.00"),
                "Aile Standart Oda, Bahce Manzarasi, Cift + Tek Yatak, Wi-Fi", 1, "/images/rooms/standart-2.jpg"));

        BaseRoom oda201 = odaRepository.save(odaFactory.odaOlustur(
                OdaTipi.DELUXE, "201", 3, new BigDecimal("3100.00"),
                "Deniz Manzarasi, Genis Balkon, Minibar, Espresso Makinesi", 2, "/images/rooms/deluxe-1.jpg"));
        odaRepository.save(odaFactory.odaOlustur(
                OdaTipi.DELUXE, "202", 3, new BigDecimal("3300.00"),
                "Kose Balkon, Smart TV, Minibar, Oturma Kosesi", 2, "/images/rooms/deluxe-2.jpg"));
        odaRepository.save(odaFactory.odaOlustur(
                OdaTipi.DELUXE, "203", 2, new BigDecimal("2950.00"),
                "King Yatak, Ozel Balkon, Yagmur Dusu, Kahve Kosesi", 2, "/images/rooms/deluxe-1.jpg"));
        odaRepository.save(odaFactory.odaOlustur(
                OdaTipi.DELUXE, "204", 4, new BigDecimal("3650.00"),
                "Aile Deluxe, Panoramik Kose Balkon, Genis Oturma Alani, Minibar", 2, "/images/rooms/deluxe-2.jpg"));

        odaRepository.save(odaFactory.odaOlustur(
                OdaTipi.SUIT, "301", 4, new BigDecimal("5400.00"),
                "Jakuzi, Ayri Oturma Odasi, VIP Ikram, Panoramik Manzara", 3, "/images/rooms/suit-1.jpg"));
        odaRepository.save(odaFactory.odaOlustur(
                OdaTipi.SUIT, "302", 5, new BigDecimal("6200.00"),
                "Kral Dairesi, Teras, Jakuzi, Mutfak Kosesi, VIP Servis", 3, "/images/rooms/suit-2.jpg"));
        odaRepository.save(odaFactory.odaOlustur(
                OdaTipi.SUIT, "401", 4, new BigDecimal("5800.00"),
                "Balayi Suiti, Ozel Jakuzi, Deniz Manzarali Teras, VIP Ikram", 4, "/images/rooms/suit-1.jpg"));
        odaRepository.save(odaFactory.odaOlustur(
                OdaTipi.SUIT, "402", 6, new BigDecimal("7400.00"),
                "Baskanlik Suiti, Cift Yatak Odasi, Ozel Teras, 360 Manzara", 4, "/images/rooms/suit-2.jpg"));

        // Gecmis tamamlanmis ornek konaklama (Musteri gecmis konaklamalari ekrani icin)
        Rezervasyon gecmisRez = RezervasyonBuilder.yeni()
                .rezervasyonKodu("REZ-2026GECMIS")
                .musteri(m1)
                .oda(oda101)
                .tarihler(LocalDate.now().minusDays(10), LocalDate.now().minusDays(7))
                .kisiSayisi(2)
                .fiyatStratejisi(new StandartFiyatStratejisi())
                .ekHizmetKodlari(List.of("KAHVALTI"))
                .ozelNotlar("Gecmis tamamlanmis ornek konaklama")
                .baslangicDurumu(RezervasyonDurum.TAMAMLANDI)
                .build();
        gecmisRez.setCheckInTarihi(LocalDateTime.now().minusDays(10));
        gecmisRez.setCheckOutTarihi(LocalDateTime.now().minusDays(7));
        m1.konaklamaSayisiniArtir();
        musteriRepository.save(m1);
        Rezervasyon kaydedilenGecmis = rezervasyonRepository.save(gecmisRez);

        odemeRepository.save(new Odeme(
                kaydedilenGecmis,
                kaydedilenGecmis.getToplamTutar(),
                OdemeYontemi.KREDI_KARTI,
                OdemeDurum.ODENDI,
                "PAY-20260001",
                "Tam odeme alindi"
        ));

        // Aktif yaklasan ornek rezervasyon
        Rezervasyon aktifRez = RezervasyonBuilder.yeni()
                .rezervasyonKodu("REZ-2026AKTIF")
                .musteri(m2)
                .oda(oda201)
                .tarihler(LocalDate.now().plusDays(2), LocalDate.now().plusDays(5))
                .kisiSayisi(2)
                .fiyatStratejisi(new StandartFiyatStratejisi())
                .ekHizmetKodlari(List.of("KAHVALTI", "SPA"))
                .ozelNotlar("Yuksek kat tercihi")
                .baslangicDurumu(RezervasyonDurum.ONAYLANDI)
                .build();
        Rezervasyon kaydedilenAktif = rezervasyonRepository.save(aktifRez);
        olayYoneticisi.olayYayinla(RezervasyonOlayi.of(
                RezervasyonOlayTipi.OLUSTURULDU,
                kaydedilenAktif,
                "Baslangic ornek rezervasyonu olusturuldu (" + p1.getPersonelNo() + ")."
        ));

        // Bugun giris yapilabilir ornek rezervasyon (Sunumda Check-In -> Odeme -> Check-Out akisi icin hazir)
        Rezervasyon bugunRez = RezervasyonBuilder.yeni()
                .rezervasyonKodu("REZ-2026BUGUN")
                .musteri(m1)
                .oda(oda102)
                .tarihler(LocalDate.now(), LocalDate.now().plusDays(2))
                .kisiSayisi(2)
                .fiyatStratejisi(new StandartFiyatStratejisi())
                .ekHizmetKodlari(List.of("KAHVALTI"))
                .ozelNotlar("Bugun check-in icin hazir ornek rezervasyon")
                .baslangicDurumu(RezervasyonDurum.ONAYLANDI)
                .build();
        Rezervasyon kaydedilenBugun = rezervasyonRepository.save(bugunRez);
        olayYoneticisi.olayYayinla(RezervasyonOlayi.of(
                RezervasyonOlayTipi.OLUSTURULDU,
                kaydedilenBugun,
                "Bugunku check-in ornek rezervasyonu olusturuldu (" + p1.getPersonelNo() + ")."
        ));
    }
}
