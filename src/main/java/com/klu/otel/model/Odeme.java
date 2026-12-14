package com.klu.otel.model;

import com.klu.otel.model.enums.OdemeDurum;
import com.klu.otel.model.enums.OdemeYontemi;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Rezervasyonlara ait odeme kaydi ve simule edilen odeme durumu.
 */
@Entity
@Table(name = "odemeler")
public class Odeme {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rezervasyon_id", nullable = false)
    private Rezervasyon rezervasyon;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal tutar;

    @Enumerated(EnumType.STRING)
    @Column(name = "odeme_yontemi", nullable = false, length = 30)
    private OdemeYontemi odemeYontemi;

    @Enumerated(EnumType.STRING)
    @Column(name = "odeme_durumu", nullable = false, length = 25)
    private OdemeDurum odemeDurumu;

    @Column(name = "referans_kodu", nullable = false, length = 50)
    private String referansKodu;

    @Column(length = 255)
    private String aciklama;

    @Column(name = "islem_tarihi", nullable = false)
    private LocalDateTime islemTarihi = LocalDateTime.now();

    public Odeme() {
    }

    public Odeme(Rezervasyon rezervasyon, BigDecimal tutar, OdemeYontemi odemeYontemi,
                 OdemeDurum odemeDurumu, String referansKodu, String aciklama) {
        this.rezervasyon = rezervasyon;
        this.tutar = tutar;
        this.odemeYontemi = odemeYontemi;
        this.odemeDurumu = odemeDurumu;
        this.referansKodu = referansKodu;
        this.aciklama = aciklama;
        this.islemTarihi = LocalDateTime.now();
    }

    public void iadeEt(String iadeNotu) {
        this.odemeDurumu = OdemeDurum.IADE_EDILDI;
        String not = (iadeNotu != null && !iadeNotu.isBlank()) ? iadeNotu.trim() : "Iade edildi";
        this.aciklama = (this.aciklama != null && !this.aciklama.isBlank() ? this.aciklama + " | " : "")
                + "IADE: " + not;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Rezervasyon getRezervasyon() {
        return rezervasyon;
    }

    public void setRezervasyon(Rezervasyon rezervasyon) {
        this.rezervasyon = rezervasyon;
    }

    public BigDecimal getTutar() {
        return tutar;
    }

    public void setTutar(BigDecimal tutar) {
        this.tutar = tutar;
    }

    public OdemeYontemi getOdemeYontemi() {
        return odemeYontemi;
    }

    public void setOdemeYontemi(OdemeYontemi odemeYontemi) {
        this.odemeYontemi = odemeYontemi;
    }

    public OdemeDurum getOdemeDurumu() {
        return odemeDurumu;
    }

    public void setOdemeDurumu(OdemeDurum odemeDurumu) {
        this.odemeDurumu = odemeDurumu;
    }

    public String getReferansKodu() {
        return referansKodu;
    }

    public void setReferansKodu(String referansKodu) {
        this.referansKodu = referansKodu;
    }

    public String getAciklama() {
        return aciklama;
    }

    public void setAciklama(String aciklama) {
        this.aciklama = aciklama;
    }

    public LocalDateTime getIslemTarihi() {
        return islemTarihi;
    }

    public void setIslemTarihi(LocalDateTime islemTarihi) {
        this.islemTarihi = islemTarihi;
    }
}
