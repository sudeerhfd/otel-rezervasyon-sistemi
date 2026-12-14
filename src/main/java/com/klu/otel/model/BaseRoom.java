package com.klu.otel.model;

import com.klu.otel.model.enums.OdaDurum;
import com.klu.otel.model.enums.OdaTipi;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Otel odalari icin ortak alanlari, kapasite kontrolunu ve konfor/fiyat
 * davranislarini tanimlayan ikinci Abstract Class.
 */
@Entity
@Table(name = "odalar")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "oda_tipi_sinifi", discriminatorType = DiscriminatorType.STRING)
public abstract class BaseRoom {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "oda_numarasi", nullable = false, unique = true, length = 20)
    private String odaNumarasi;

    @Enumerated(EnumType.STRING)
    @Column(name = "oda_tipi", nullable = false, length = 20)
    private OdaTipi odaTipi;

    @Column(nullable = false)
    private int kapasite;

    @Column(name = "gecelik_fiyat", nullable = false, precision = 10, scale = 2)
    private BigDecimal gecelikFiyat;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OdaDurum durum = OdaDurum.MUSAIT;

    @Column(columnDefinition = "TEXT")
    private String ozellikler;

    @Column(nullable = false)
    private int kat = 1;

    @Column(name = "resim_url", length = 500)
    private String resimUrl;

    protected BaseRoom() {
    }

    protected BaseRoom(String odaNumarasi, OdaTipi odaTipi, int kapasite,
                       BigDecimal gecelikFiyat, String ozellikler, int kat) {
        this.odaNumarasi = odaNumarasi;
        this.odaTipi = odaTipi;
        this.kapasite = kapasite;
        this.gecelikFiyat = gecelikFiyat;
        this.durum = OdaDurum.MUSAIT;
        this.ozellikler = ozellikler;
        this.kat = kat;
    }

    public boolean kapasiteUygunMu(int kisiSayisi) {
        return kisiSayisi >= 1 && kisiSayisi <= this.kapasite;
    }

    public BigDecimal hesaplaTemelTutar(long geceSayisi) {
        if (geceSayisi <= 0) {
            throw new IllegalArgumentException("Konaklama suresi en az 1 gece olmalidir.");
        }
        return gecelikFiyat.multiply(BigDecimal.valueOf(geceSayisi))
                .setScale(2, RoundingMode.HALF_UP);
    }

    public boolean rezervasyonaUygunFizikselDurumdaMi() {
        return this.durum != OdaDurum.BAKIMDA;
    }

    public abstract OdaTipi getSinifOdaTipi();

    public abstract double getTipKonforCarpani();

    public abstract List<String> getVarsayilanDonanimlar();

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getOdaNumarasi() {
        return odaNumarasi;
    }

    public void setOdaNumarasi(String odaNumarasi) {
        this.odaNumarasi = odaNumarasi;
    }

    public OdaTipi getOdaTipi() {
        return odaTipi;
    }

    public void setOdaTipi(OdaTipi odaTipi) {
        this.odaTipi = odaTipi;
    }

    public int getKapasite() {
        return kapasite;
    }

    public void setKapasite(int kapasite) {
        this.kapasite = kapasite;
    }

    public BigDecimal getGecelikFiyat() {
        return gecelikFiyat;
    }

    public void setGecelikFiyat(BigDecimal gecelikFiyat) {
        this.gecelikFiyat = gecelikFiyat;
    }

    public OdaDurum getDurum() {
        return durum;
    }

    public void setDurum(OdaDurum durum) {
        this.durum = durum;
    }

    public String getOzellikler() {
        return ozellikler;
    }

    public void setOzellikler(String ozellikler) {
        this.ozellikler = ozellikler;
    }

    public int getKat() {
        return kat;
    }

    public void setKat(int kat) {
        this.kat = kat;
    }

    public String getResimUrl() {
        return resimUrl;
    }

    public void setResimUrl(String resimUrl) {
        this.resimUrl = resimUrl;
    }
}
