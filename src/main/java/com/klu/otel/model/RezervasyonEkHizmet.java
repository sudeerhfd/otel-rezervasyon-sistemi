package com.klu.otel.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

/**
 * Rezervasyona Decorator deseni ile eklenen ek hizmet kaydi (Kahvalti, SPA, Gec Cikis vb.).
 */
@Entity
@Table(name = "rezervasyon_ek_hizmetleri")
public class RezervasyonEkHizmet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rezervasyon_id", nullable = false)
    private Rezervasyon rezervasyon;

    @Column(name = "hizmet_kodu", nullable = false, length = 40)
    private String hizmetKodu;

    @Column(name = "hizmet_adi", nullable = false, length = 100)
    private String hizmetAdi;

    @Column(name = "ek_ucret", nullable = false, precision = 10, scale = 2)
    private BigDecimal ekUcret;

    public RezervasyonEkHizmet() {
    }

    public RezervasyonEkHizmet(String hizmetKodu, String hizmetAdi, BigDecimal ekUcret) {
        this.hizmetKodu = hizmetKodu;
        this.hizmetAdi = hizmetAdi;
        this.ekUcret = ekUcret;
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

    public String getHizmetKodu() {
        return hizmetKodu;
    }

    public void setHizmetKodu(String hizmetKodu) {
        this.hizmetKodu = hizmetKodu;
    }

    public String getHizmetAdi() {
        return hizmetAdi;
    }

    public void setHizmetAdi(String hizmetAdi) {
        this.hizmetAdi = hizmetAdi;
    }

    public BigDecimal getEkUcret() {
        return ekUcret;
    }

    public void setEkUcret(BigDecimal ekUcret) {
        this.ekUcret = ekUcret;
    }
}
