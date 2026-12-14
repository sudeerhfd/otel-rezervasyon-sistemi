package com.klu.otel.model;

import com.klu.otel.model.enums.FiyatStratejiTipi;
import com.klu.otel.model.enums.RezervasyonDurum;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Musteri, oda, tarih araligi, tutar ve durum bilgilerini tutan ana Rezervasyon varligi.
 */
@Entity
@Table(name = "rezervasyonlar")
public class Rezervasyon {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "rezervasyon_kodu", nullable = false, unique = true, length = 30)
    private String rezervasyonKodu;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "musteri_id", nullable = false)
    private Musteri musteri;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "oda_id", nullable = false)
    private BaseRoom oda;

    @Column(name = "giris_tarihi", nullable = false)
    private LocalDate girisTarihi;

    @Column(name = "cikis_tarihi", nullable = false)
    private LocalDate cikisTarihi;

    @Column(name = "kisi_sayisi", nullable = false)
    private int kisiSayisi;

    @Column(name = "gece_sayisi", nullable = false)
    private long geceSayisi;

    @Column(name = "temel_tutar", nullable = false, precision = 10, scale = 2)
    private BigDecimal temelTutar;

    @Column(name = "ek_hizmet_tutari", nullable = false, precision = 10, scale = 2)
    private BigDecimal ekHizmetTutari = BigDecimal.ZERO;

    @Column(name = "toplam_tutar", nullable = false, precision = 10, scale = 2)
    private BigDecimal toplamTutar;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private RezervasyonDurum durum = RezervasyonDurum.ONAYLANDI;

    @Enumerated(EnumType.STRING)
    @Column(name = "fiyat_stratejisi", nullable = false, length = 30)
    private FiyatStratejiTipi fiyatStratejisi = FiyatStratejiTipi.STANDART;

    @Column(name = "ozel_notlar", length = 500)
    private String ozelNotlar;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi = LocalDateTime.now();

    @Column(name = "check_in_tarihi")
    private LocalDateTime checkInTarihi;

    @Column(name = "check_out_tarihi")
    private LocalDateTime checkOutTarihi;

    @OneToMany(mappedBy = "rezervasyon", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<RezervasyonEkHizmet> ekHizmetler = new ArrayList<>();

    @OneToMany(mappedBy = "rezervasyon", cascade = CascadeType.ALL)
    private List<Odeme> odemeler = new ArrayList<>();

    public Rezervasyon() {
    }

    public void ekHizmetEkle(RezervasyonEkHizmet hizmet) {
        hizmet.setRezervasyon(this);
        this.ekHizmetler.add(hizmet);
    }

    public boolean tarihiGecmisMi(LocalDate bugun) {
        return cikisTarihi != null && !bugun.isBefore(cikisTarihi);
    }

    public boolean checkInYapildiMi() {
        return durum == RezervasyonDurum.KONAKLAMADA
                || durum == RezervasyonDurum.TAMAMLANDI
                || checkInTarihi != null;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getRezervasyonKodu() {
        return rezervasyonKodu;
    }

    public void setRezervasyonKodu(String rezervasyonKodu) {
        this.rezervasyonKodu = rezervasyonKodu;
    }

    public Musteri getMusteri() {
        return musteri;
    }

    public void setMusteri(Musteri musteri) {
        this.musteri = musteri;
    }

    public BaseRoom getOda() {
        return oda;
    }

    public void setOda(BaseRoom oda) {
        this.oda = oda;
    }

    public LocalDate getGirisTarihi() {
        return girisTarihi;
    }

    public void setGirisTarihi(LocalDate girisTarihi) {
        this.girisTarihi = girisTarihi;
    }

    public LocalDate getCikisTarihi() {
        return cikisTarihi;
    }

    public void setCikisTarihi(LocalDate cikisTarihi) {
        this.cikisTarihi = cikisTarihi;
    }

    public int getKisiSayisi() {
        return kisiSayisi;
    }

    public void setKisiSayisi(int kisiSayisi) {
        this.kisiSayisi = kisiSayisi;
    }

    public long getGeceSayisi() {
        return geceSayisi;
    }

    public void setGeceSayisi(long geceSayisi) {
        this.geceSayisi = geceSayisi;
    }

    public BigDecimal getTemelTutar() {
        return temelTutar;
    }

    public void setTemelTutar(BigDecimal temelTutar) {
        this.temelTutar = temelTutar;
    }

    public BigDecimal getEkHizmetTutari() {
        return ekHizmetTutari;
    }

    public void setEkHizmetTutari(BigDecimal ekHizmetTutari) {
        this.ekHizmetTutari = ekHizmetTutari;
    }

    public BigDecimal getToplamTutar() {
        return toplamTutar;
    }

    public void setToplamTutar(BigDecimal toplamTutar) {
        this.toplamTutar = toplamTutar;
    }

    public RezervasyonDurum getDurum() {
        return durum;
    }

    public void setDurum(RezervasyonDurum durum) {
        this.durum = durum;
    }

    public FiyatStratejiTipi getFiyatStratejisi() {
        return fiyatStratejisi;
    }

    public void setFiyatStratejisi(FiyatStratejiTipi fiyatStratejisi) {
        this.fiyatStratejisi = fiyatStratejisi;
    }

    public String getOzelNotlar() {
        return ozelNotlar;
    }

    public void setOzelNotlar(String ozelNotlar) {
        this.ozelNotlar = ozelNotlar;
    }

    public LocalDateTime getOlusturmaTarihi() {
        return olusturmaTarihi;
    }

    public void setOlusturmaTarihi(LocalDateTime olusturmaTarihi) {
        this.olusturmaTarihi = olusturmaTarihi;
    }

    public LocalDateTime getCheckInTarihi() {
        return checkInTarihi;
    }

    public void setCheckInTarihi(LocalDateTime checkInTarihi) {
        this.checkInTarihi = checkInTarihi;
    }

    public LocalDateTime getCheckOutTarihi() {
        return checkOutTarihi;
    }

    public void setCheckOutTarihi(LocalDateTime checkOutTarihi) {
        this.checkOutTarihi = checkOutTarihi;
    }

    public List<RezervasyonEkHizmet> getEkHizmetler() {
        return ekHizmetler;
    }

    public void setEkHizmetler(List<RezervasyonEkHizmet> ekHizmetler) {
        this.ekHizmetler = ekHizmetler;
    }

    public List<Odeme> getOdemeler() {
        return odemeler;
    }

    public void setOdemeler(List<Odeme> odemeler) {
        this.odemeler = odemeler;
    }
}
