package com.klu.otel.model;

import com.klu.otel.model.enums.KullaniciRol;
import jakarta.persistence.*;
import java.util.List;

/**
 * Otel personelini temsil eden somut kullanici sinifi.
 */
@Entity
@Table(name = "personeller")
@PrimaryKeyJoinColumn(name = "id")
public class Personel extends BaseUser {

    @Column(name = "personel_no", nullable = false, unique = true, length = 30)
    private String personelNo;

    @Column(nullable = false, length = 80)
    private String departman;

    @Column(length = 80)
    private String unvan;

    public Personel() {
        super();
        setRol(KullaniciRol.RESEPSIYONIST);
    }

    public Personel(String ad, String soyad, String eposta, String telefon,
                    String kullaniciAdi, String sifreHash, String personelNo,
                    String departman, String unvan) {
        super(ad, soyad, eposta, telefon, kullaniciAdi, sifreHash, KullaniciRol.RESEPSIYONIST);
        this.personelNo = personelNo;
        this.departman = departman;
        this.unvan = unvan;
    }

    @Override
    public List<String> getYetkiler() {
        return switch (getRol()) {
            case ADMIN -> List.of("TUM_YONETIM");
            case RESEPSIYONIST -> List.of("MUSTERI", "REZERVASYON", "CHECK_IN_CHECK_OUT", "ODEME_GORUNTULEME");
            case MUHASEBE -> List.of("ODEME", "IADE", "ODEME_RAPORU");
            case KAT_GOREVLISI -> List.of("ODA_LISTESI", "TEMIZLIK_DURUMU");
            default -> List.of();
        };
    }

    @Override
    public String getKullaniciKodu() {
        return personelNo;
    }

    public String getPersonelNo() {
        return personelNo;
    }

    public void setPersonelNo(String personelNo) {
        this.personelNo = personelNo;
    }

    public String getDepartman() {
        return departman;
    }

    public void setDepartman(String departman) {
        this.departman = departman;
    }

    public String getUnvan() {
        return unvan;
    }

    public void setUnvan(String unvan) {
        this.unvan = unvan;
    }
}
