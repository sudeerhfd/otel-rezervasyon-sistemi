package com.klu.otel.pattern.builder;

import com.klu.otel.exception.IsKuraliIhlaliException;
import com.klu.otel.model.BaseRoom;
import com.klu.otel.model.Musteri;
import com.klu.otel.model.Rezervasyon;
import com.klu.otel.model.RezervasyonEkHizmet;
import com.klu.otel.model.enums.FiyatStratejiTipi;
import com.klu.otel.model.enums.RezervasyonDurum;
import com.klu.otel.pattern.decorator.EkHizmetDecoratorFabrikasi;
import com.klu.otel.pattern.decorator.OdaHizmetBileseni;
import com.klu.otel.pattern.decorator.TemelOdaBileseni;
import com.klu.otel.pattern.strategy.FiyatlandirmaStratejisi;
import com.klu.otel.pattern.strategy.StandartFiyatStratejisi;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * BUILDER TASARIM DESENI
 * Cok bilesenli Rezervasyon nesnesini tarih, kapasite, strateji ve ek hizmet
 * dogrulamalariyla adim adim ve tutarli sekilde insa eder.
 */
public class RezervasyonBuilder {

    private Musteri musteri;
    private BaseRoom oda;
    private LocalDate girisTarihi;
    private LocalDate cikisTarihi;
    private int kisiSayisi = 1;
    private FiyatlandirmaStratejisi fiyatStratejisi = new StandartFiyatStratejisi();
    private List<String> ekHizmetKodlari = new ArrayList<>();
    private String ozelNotlar;
    private RezervasyonDurum baslangicDurumu = RezervasyonDurum.ONAYLANDI;
    private String rezervasyonKodu;

    public static RezervasyonBuilder yeni() {
        return new RezervasyonBuilder();
    }

    public RezervasyonBuilder musteri(Musteri musteri) {
        this.musteri = musteri;
        return this;
    }

    public RezervasyonBuilder oda(BaseRoom oda) {
        this.oda = oda;
        return this;
    }

    public RezervasyonBuilder tarihler(LocalDate girisTarihi, LocalDate cikisTarihi) {
        this.girisTarihi = girisTarihi;
        this.cikisTarihi = cikisTarihi;
        return this;
    }

    public RezervasyonBuilder kisiSayisi(int kisiSayisi) {
        this.kisiSayisi = kisiSayisi;
        return this;
    }

    public RezervasyonBuilder fiyatStratejisi(FiyatlandirmaStratejisi fiyatStratejisi) {
        if (fiyatStratejisi != null) {
            this.fiyatStratejisi = fiyatStratejisi;
        }
        return this;
    }

    public RezervasyonBuilder ekHizmetKodlari(List<String> ekHizmetKodlari) {
        if (ekHizmetKodlari != null) {
            this.ekHizmetKodlari = new ArrayList<>(ekHizmetKodlari);
        }
        return this;
    }

    public RezervasyonBuilder ozelNotlar(String ozelNotlar) {
        this.ozelNotlar = ozelNotlar;
        return this;
    }

    public RezervasyonBuilder baslangicDurumu(RezervasyonDurum baslangicDurumu) {
        if (baslangicDurumu != null) {
            this.baslangicDurumu = baslangicDurumu;
        }
        return this;
    }

    public RezervasyonBuilder rezervasyonKodu(String rezervasyonKodu) {
        this.rezervasyonKodu = rezervasyonKodu;
        return this;
    }

    public Rezervasyon build() {
        if (musteri == null) {
            throw new IsKuraliIhlaliException("Rezervasyon icin musteri secilmelidir.");
        }
        if (oda == null) {
            throw new IsKuraliIhlaliException("Rezervasyon icin oda secilmelidir.");
        }
        if (!oda.rezervasyonaUygunFizikselDurumdaMi()) {
            throw new IsKuraliIhlaliException("Secilen oda su anda bakimda oldugu icin rezerve edilemez.");
        }
        if (girisTarihi == null || cikisTarihi == null) {
            throw new IsKuraliIhlaliException("Giris ve cikis tarihleri zorunludur.");
        }
        if (!cikisTarihi.isAfter(girisTarihi)) {
            throw new IsKuraliIhlaliException("Cikis tarihi giris tarihinden sonra olmalidir.");
        }
        if (!oda.kapasiteUygunMu(kisiSayisi)) {
            throw new IsKuraliIhlaliException("Kisi sayisi (" + kisiSayisi + ") oda kapasitesini ("
                    + oda.getKapasite() + ") asamaz.");
        }

        long geceSayisi = ChronoUnit.DAYS.between(girisTarihi, cikisTarihi);
        BigDecimal temelTutar = fiyatStratejisi.hesapla(oda, girisTarihi, cikisTarihi)
                .setScale(2, RoundingMode.HALF_UP);

        OdaHizmetBileseni temelBilesen = new TemelOdaBileseni(
                temelTutar,
                oda.getOdaTipi().name() + " Oda #" + oda.getOdaNumarasi()
        );
        OdaHizmetBileseni dekoreBilesen = EkHizmetDecoratorFabrikasi.uygula(
                temelBilesen, ekHizmetKodlari, geceSayisi, kisiSayisi
        );

        BigDecimal toplamTutar = dekoreBilesen.getToplamFiyat().setScale(2, RoundingMode.HALF_UP);
        BigDecimal ekHizmetTutari = toplamTutar.subtract(temelTutar).setScale(2, RoundingMode.HALF_UP);

        Rezervasyon rezervasyon = new Rezervasyon();
        rezervasyon.setRezervasyonKodu(
                (rezervasyonKodu != null && !rezervasyonKodu.isBlank())
                        ? rezervasyonKodu
                        : "REZ-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase()
        );
        rezervasyon.setMusteri(musteri);
        rezervasyon.setOda(oda);
        rezervasyon.setGirisTarihi(girisTarihi);
        rezervasyon.setCikisTarihi(cikisTarihi);
        rezervasyon.setKisiSayisi(kisiSayisi);
        rezervasyon.setGeceSayisi(geceSayisi);
        rezervasyon.setTemelTutar(temelTutar);
        rezervasyon.setEkHizmetTutari(ekHizmetTutari);
        rezervasyon.setToplamTutar(toplamTutar);
        rezervasyon.setDurum(baslangicDurumu);
        rezervasyon.setFiyatStratejisi(
                fiyatStratejisi.getTip() != null ? fiyatStratejisi.getTip() : FiyatStratejiTipi.STANDART
        );
        rezervasyon.setOzelNotlar(ozelNotlar);
        rezervasyon.setOlusturmaTarihi(LocalDateTime.now());

        for (RezervasyonEkHizmet ekHizmet : dekoreBilesen.getEkHizmetler()) {
            rezervasyon.ekHizmetEkle(ekHizmet);
        }

        return rezervasyon;
    }
}
