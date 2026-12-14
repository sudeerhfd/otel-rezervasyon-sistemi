package com.klu.otel.model;

import com.klu.otel.model.enums.KullaniciRol;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Sistemdeki tum kullanicilar (Musteri ve Personel) icin ortak alanlari ve
 * davranislari tanimlayan Abstract Class.
 */
@Entity
@Table(name = "kullanicilar")
@Inheritance(strategy = InheritanceType.JOINED)
public abstract class BaseUser {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 80)
    private String ad;

    @Column(nullable = false, length = 80)
    private String soyad;

    @Column(nullable = false, unique = true, length = 120)
    private String eposta;

    @Column(nullable = false, length = 25)
    private String telefon;

    @Column(name = "kullanici_adi", nullable = false, unique = true, length = 60)
    private String kullaniciAdi;

    @Column(name = "sifre_hash", nullable = false, length = 255)
    private String sifreHash;

    @Enumerated(EnumType.STRING)
    @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private KullaniciRol rol;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @Column(nullable = false)
    private boolean aktif = true;

    protected BaseUser() {
        this.olusturmaTarihi = LocalDateTime.now();
    }

    protected BaseUser(String ad, String soyad, String eposta, String telefon,
                       String kullaniciAdi, String sifreHash, KullaniciRol rol) {
        this.ad = ad;
        this.soyad = soyad;
        this.eposta = eposta;
        this.telefon = telefon;
        this.kullaniciAdi = kullaniciAdi;
        this.sifreHash = sifreHash;
        this.rol = rol;
        this.olusturmaTarihi = LocalDateTime.now();
        this.aktif = true;
    }

    public String tamAdGetir() {
        return ad + " " + soyad;
    }

    public void iletisimBilgisiGuncelle(String ad, String soyad, String eposta, String telefon) {
        if (ad != null && !ad.isBlank()) {
            this.ad = ad.trim();
        }
        if (soyad != null && !soyad.isBlank()) {
            this.soyad = soyad.trim();
        }
        if (eposta != null && !eposta.isBlank()) {
            this.eposta = eposta.trim().toLowerCase();
        }
        if (telefon != null && !telefon.isBlank()) {
            this.telefon = telefon.trim();
        }
    }

    public void sifreGuncelle(String yeniSifreHash) {
        this.sifreHash = yeniSifreHash;
    }

    /** Alt siniflar kendi rol yetkilerini tanimlar. */
    public abstract List<String> getYetkiler();

    /** Alt siniflar kendi kullanici kodunu (Musteri No / Personel No) dondurur. */
    public abstract String getKullaniciKodu();

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getAd() {
        return ad;
    }

    public void setAd(String ad) {
        this.ad = ad;
    }

    public String getSoyad() {
        return soyad;
    }

    public void setSoyad(String soyad) {
        this.soyad = soyad;
    }

    public String getEposta() {
        return eposta;
    }

    public void setEposta(String eposta) {
        this.eposta = eposta;
    }

    public String getTelefon() {
        return telefon;
    }

    public void setTelefon(String telefon) {
        this.telefon = telefon;
    }

    public String getKullaniciAdi() {
        return kullaniciAdi;
    }

    public void setKullaniciAdi(String kullaniciAdi) {
        this.kullaniciAdi = kullaniciAdi;
    }

    public String getSifreHash() {
        return sifreHash;
    }

    public void setSifreHash(String sifreHash) {
        this.sifreHash = sifreHash;
    }

    public KullaniciRol getRol() {
        return rol;
    }

    public void setRol(KullaniciRol rol) {
        this.rol = rol;
    }

    public LocalDateTime getOlusturmaTarihi() {
        return olusturmaTarihi;
    }

    public void setOlusturmaTarihi(LocalDateTime olusturmaTarihi) {
        this.olusturmaTarihi = olusturmaTarihi;
    }

    public boolean isAktif() {
        return aktif;
    }

    public void setAktif(boolean aktif) {
        this.aktif = aktif;
    }
}
