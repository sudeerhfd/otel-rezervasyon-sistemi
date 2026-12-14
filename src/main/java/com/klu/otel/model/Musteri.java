package com.klu.otel.model;

import com.klu.otel.model.enums.KullaniciRol;
import jakarta.persistence.*;
import java.util.List;

/**
 * Otel musterilerini temsil eden somut kullanici sinifi.
 */
@Entity
@Table(name = "musteriler")
@PrimaryKeyJoinColumn(name = "id")
public class Musteri extends BaseUser {

    @Column(name = "musteri_no", nullable = false, unique = true, length = 30)
    private String musteriNo;

    @Column(name = "toplam_konaklama", nullable = false)
    private int toplamKonaklama = 0;

    @Column(length = 255)
    private String adres;

    public Musteri() {
        super();
        setRol(KullaniciRol.MUSTERI);
    }

    public Musteri(String ad, String soyad, String eposta, String telefon,
                   String kullaniciAdi, String sifreHash, String musteriNo, String adres) {
        super(ad, soyad, eposta, telefon, kullaniciAdi, sifreHash, KullaniciRol.MUSTERI);
        this.musteriNo = musteriNo;
        this.adres = adres;
    }

    @Override
    public List<String> getYetkiler() {
        return List.of(
                "MUSAIT_ODA_ARAMA",
                "REZERVASYON_OLUSTURMA",
                "KENDI_REZERVASYON_GORUNTULEME_IPTAL",
                "PROFIL_VE_SIFRE_GUNCELLEME",
                "GECMIS_KONAKLAMA_GORUNTULEME"
        );
    }

    @Override
    public String getKullaniciKodu() {
        return musteriNo;
    }

    public void konaklamaSayisiniArtir() {
        this.toplamKonaklama++;
    }

    public String getMusteriNo() {
        return musteriNo;
    }

    public void setMusteriNo(String musteriNo) {
        this.musteriNo = musteriNo;
    }

    public int getToplamKonaklama() {
        return toplamKonaklama;
    }

    public void setToplamKonaklama(int toplamKonaklama) {
        this.toplamKonaklama = toplamKonaklama;
    }

    public String getAdres() {
        return adres;
    }

    public void setAdres(String adres) {
        this.adres = adres;
    }
}
