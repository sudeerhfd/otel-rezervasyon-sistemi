package com.klu.otel;

import com.klu.otel.exception.IsKuraliIhlaliException;
import com.klu.otel.model.*;
import com.klu.otel.model.enums.OdaDurum;
import com.klu.otel.model.enums.OdaTipi;
import com.klu.otel.model.enums.RezervasyonDurum;
import com.klu.otel.pattern.builder.RezervasyonBuilder;
import com.klu.otel.pattern.decorator.*;
import com.klu.otel.pattern.factory.OdaFactory;
import com.klu.otel.pattern.singleton.OtelKurallariYoneticisi;
import com.klu.otel.pattern.state.*;
import com.klu.otel.pattern.strategy.HaftaSonuFiyatStratejisi;
import com.klu.otel.pattern.strategy.StandartFiyatStratejisi;
import com.klu.otel.pattern.strategy.UzunKonaklamaIndirimStratejisi;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TasarimDesenleriTest {

    @Test
    void singletonAyniOrnegiDondurmeli() {
        OtelKurallariYoneticisi ref1 = OtelKurallariYoneticisi.getInstance();
        OtelKurallariYoneticisi ref2 = OtelKurallariYoneticisi.getInstance();
        assertSame(ref1, ref2);
    }

    @Test
    void factoryVeAbstractClassDogruAltSiniflariUretmeli() {
        OdaFactory factory = new OdaFactory();
        BaseRoom standart = factory.odaOlustur(OdaTipi.STANDART, "105", 2, new BigDecimal("1500"), null, 1);
        BaseRoom deluxe = factory.odaOlustur(OdaTipi.DELUXE, "205", 3, new BigDecimal("2500"), null, 2);
        BaseRoom suit = factory.odaOlustur(OdaTipi.SUIT, "305", 4, new BigDecimal("4500"), null, 3);

        assertInstanceOf(StandartOda.class, standart);
        assertInstanceOf(DeluxeOda.class, deluxe);
        assertInstanceOf(SuitOda.class, suit);
        assertEquals(1.60, suit.getTipKonforCarpani());
        assertTrue(suit.kapasiteUygunMu(4));
        assertFalse(standart.kapasiteUygunMu(3));
    }

    @Test
    void strategyVeDecoratorDogruFiyatHesaplamali() {
        OdaFactory factory = new OdaFactory();
        BaseRoom oda = factory.odaOlustur(OdaTipi.STANDART, "101", 2, new BigDecimal("1000.00"), null, 1);

        LocalDate cuma = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.FRIDAY));
        LocalDate pazar = cuma.plusDays(2); // Cuma + Cumartesi (2 hafta sonu gecesi)

        BigDecimal standartTutar = new StandartFiyatStratejisi().hesapla(oda, cuma, pazar);
        BigDecimal haftaSonuTutar = new HaftaSonuFiyatStratejisi().hesapla(oda, cuma, pazar);
        BigDecimal uzunTutar = new UzunKonaklamaIndirimStratejisi().hesapla(oda, cuma, cuma.plusDays(5));

        assertEquals(0, new BigDecimal("2000.00").compareTo(standartTutar));
        assertEquals(0, new BigDecimal("2300.00").compareTo(haftaSonuTutar)); // 2 x 1000 x 1.15
        assertEquals(0, new BigDecimal("4400.00").compareTo(uzunTutar)); // 5 x 1000 x 0.88

        OdaHizmetBileseni dekore = EkHizmetDecoratorFabrikasi.uygula(
                new TemelOdaBileseni(standartTutar, "Oda 101"),
                List.of("KAHVALTI", "GEC_CIKIS"),
                2,
                2
        );
        // 2000 + (250*2*2 = 1000) + 500 = 3500
        assertEquals(0, new BigDecimal("3500.00").compareTo(dekore.getToplamFiyat()));
        assertEquals(2, dekore.getEkHizmetler().size());
    }

    @Test
    void builderGecersizTarihVeKapasiteyiEngellemeli() {
        Musteri musteri = new Musteri("Ali", "Veli", "ali@test.com", "0500", "ali", "hash", "MUS-1", "");
        BaseRoom oda = new StandartOda("101", 2, new BigDecimal("1000"), "", 1);
        LocalDate yarin = LocalDate.now().plusDays(1);

        assertThrows(IsKuraliIhlaliException.class, () -> RezervasyonBuilder.yeni()
                .musteri(musteri)
                .oda(oda)
                .tarihler(yarin.plusDays(2), yarin)
                .kisiSayisi(1)
                .build());

        assertThrows(IsKuraliIhlaliException.class, () -> RezervasyonBuilder.yeni()
                .musteri(musteri)
                .oda(oda)
                .tarihler(yarin, yarin.plusDays(2))
                .kisiSayisi(5)
                .build());
    }

    @Test
    void stateDeseniGecerliVeGecersizGecisleriYonetmeli() {
        RezervasyonStateBaglami rezBaglami = new RezervasyonStateBaglami(List.of(
                new BeklemedeState(), new OnaylandiState(), new KonaklamadaState(),
                new TamamlandiState(), new IptalEdildiState()
        ));
        OdaStateBaglami odaBaglami = new OdaStateBaglami(List.of(
                new MusaitOdaState(), new RezerveOdaState(), new DoluOdaState(),
                new TemizlikteOdaState(), new BakimdaOdaState()
        ));

        Musteri musteri = new Musteri("Ayse", "Can", "ayse@test.com", "0500", "ayse", "hash", "MUS-2", "");
        BaseRoom oda = new DeluxeOda("201", 3, new BigDecimal("2000"), "", 2, true, "Deniz");

        Rezervasyon rez = RezervasyonBuilder.yeni()
                .musteri(musteri)
                .oda(oda)
                .tarihler(LocalDate.now(), LocalDate.now().plusDays(2))
                .kisiSayisi(2)
                .baslangicDurumu(RezervasyonDurum.BEKLEMEDE)
                .build();

        assertThrows(IsKuraliIhlaliException.class, () -> rezBaglami.checkInYap(rez));
        rezBaglami.onayla(rez);
        assertEquals(RezervasyonDurum.ONAYLANDI, rez.getDurum());

        rezBaglami.checkInYap(rez);
        assertEquals(RezervasyonDurum.KONAKLAMADA, rez.getDurum());
        assertThrows(IsKuraliIhlaliException.class, () -> rezBaglami.iptalEt(rez, IptalPolitikasi.personel()));

        rezBaglami.checkOutYap(rez);
        assertEquals(RezervasyonDurum.TAMAMLANDI, rez.getDurum());
        assertEquals(1, musteri.getToplamKonaklama());

        odaBaglami.durumDegistir(oda, OdaDurum.DOLU);
        assertThrows(IsKuraliIhlaliException.class, () -> odaBaglami.durumDegistir(oda, OdaDurum.BAKIMDA));
    }

    // ---- Yonerge duzeltmeleri: check-in tarihi ve iptal suresi kurallari ----

    private RezervasyonStateBaglami stateBaglami() {
        return new RezervasyonStateBaglami(List.of(
                new BeklemedeState(), new OnaylandiState(), new KonaklamadaState(),
                new TamamlandiState(), new IptalEdildiState()
        ));
    }

    private Rezervasyon onayliRezervasyon(LocalDate giris, LocalDate cikis) {
        Musteri musteri = new Musteri("Deniz", "Kaya", "deniz@test.com", "0500", "deniz", "hash", "MUS-9", "");
        BaseRoom oda = new StandartOda("301", 2, new BigDecimal("1000"), "", 3);
        return RezervasyonBuilder.yeni()
                .musteri(musteri)
                .oda(oda)
                .tarihler(giris, cikis)
                .kisiSayisi(2)
                .baslangicDurumu(RezervasyonDurum.ONAYLANDI)
                .build();
    }

    @Test
    void checkInGirisTarihindenOnceYapilamamali() {
        Rezervasyon gelecek = onayliRezervasyon(LocalDate.now().plusDays(3), LocalDate.now().plusDays(5));
        assertThrows(IsKuraliIhlaliException.class, () -> stateBaglami().checkInYap(gelecek));
        assertEquals(RezervasyonDurum.ONAYLANDI, gelecek.getDurum());
    }

    @Test
    void checkInGirisGunuYapilabilmeli() {
        Rezervasyon bugun = onayliRezervasyon(LocalDate.now(), LocalDate.now().plusDays(2));
        stateBaglami().checkInYap(bugun);
        assertEquals(RezervasyonDurum.KONAKLAMADA, bugun.getDurum());
    }

    @Test
    void musteriIptaliSureKuraliniUygulamali() {
        // Kural: check-in saatinden (14:00) en az 6 saat once (en gec 08:00)
        LocalDate giris = LocalDate.now().plusDays(1);
        LocalTime checkInSaati = LocalTime.of(14, 0);

        Rezervasyon tamAltiSaat = onayliRezervasyon(giris, giris.plusDays(2));
        LocalDateTime tamSinir = giris.atTime(8, 0);
        stateBaglami().iptalEt(tamAltiSaat, IptalPolitikasi.musteri(tamSinir, checkInSaati, 6));
        assertEquals(RezervasyonDurum.IPTAL_EDILDI, tamAltiSaat.getDurum());

        Rezervasyon altiSaattenAz = onayliRezervasyon(giris, giris.plusDays(2));
        LocalDateTime gecZaman = giris.atTime(8, 1);
        assertThrows(IsKuraliIhlaliException.class,
                () -> stateBaglami().iptalEt(altiSaattenAz, IptalPolitikasi.musteri(gecZaman, checkInSaati, 6)));
        assertEquals(RezervasyonDurum.ONAYLANDI, altiSaattenAz.getDurum());
    }

    @Test
    void personelIptaliSureKuraliinaTakilmamali() {
        Rezervasyon bugun = onayliRezervasyon(LocalDate.now(), LocalDate.now().plusDays(2));
        stateBaglami().iptalEt(bugun, IptalPolitikasi.personel());
        assertEquals(RezervasyonDurum.IPTAL_EDILDI, bugun.getDurum());
    }

    @Test
    void bekleyenRezervasyonHerZamanMusteriTarafindanIptalEdilebilmeli() {
        Rezervasyon bekleyen = onayliRezervasyon(LocalDate.now(), LocalDate.now().plusDays(2));
        bekleyen.setDurum(RezervasyonDurum.BEKLEMEDE);
        stateBaglami().iptalEt(bekleyen, IptalPolitikasi.musteri(LocalTime.of(14, 0), 6));
        assertEquals(RezervasyonDurum.IPTAL_EDILDI, bekleyen.getDurum());
    }

    @Test
    void odaFactoryVarsayilanVeOzelResimUrlAtamali() {
        OdaFactory factory = new OdaFactory();
        BaseRoom standart = factory.odaOlustur(OdaTipi.STANDART, "111", 2, new BigDecimal("1500"), null, 1);
        BaseRoom deluxe = factory.odaOlustur(OdaTipi.DELUXE, "211", 3, new BigDecimal("2500"), null, 2, "/images/rooms/deluxe-2.jpg");
        assertEquals("/images/rooms/standart-1.jpg", standart.getResimUrl());
        assertEquals("/images/rooms/deluxe-2.jpg", deluxe.getResimUrl());
    }

    @Test
    void tarihiGecmisRezervasyonIptalVeOnayEngellenmeli() {
        Rezervasyon gecmis = onayliRezervasyon(LocalDate.now().minusDays(5), LocalDate.now().minusDays(2));
        assertThrows(IsKuraliIhlaliException.class,
                () -> stateBaglami().iptalEt(gecmis, IptalPolitikasi.personel()));

        gecmis.setDurum(RezervasyonDurum.BEKLEMEDE);
        assertThrows(IsKuraliIhlaliException.class, () -> stateBaglami().onayla(gecmis));
        assertThrows(IsKuraliIhlaliException.class,
                () -> stateBaglami().iptalEt(gecmis, IptalPolitikasi.personel()));
    }
}
