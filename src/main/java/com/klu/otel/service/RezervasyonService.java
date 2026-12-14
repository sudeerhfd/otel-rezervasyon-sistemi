package com.klu.otel.service;

import com.klu.otel.dto.*;
import com.klu.otel.exception.IsKuraliIhlaliException;
import com.klu.otel.exception.KaynakBulunamadiException;
import com.klu.otel.model.BaseRoom;
import com.klu.otel.model.Musteri;
import com.klu.otel.model.Odeme;
import com.klu.otel.model.Rezervasyon;
import com.klu.otel.model.enums.*;
import com.klu.otel.pattern.builder.RezervasyonBuilder;
import com.klu.otel.pattern.decorator.EkHizmetDecoratorFabrikasi;
import com.klu.otel.pattern.decorator.OdaHizmetBileseni;
import com.klu.otel.pattern.decorator.TemelOdaBileseni;
import com.klu.otel.pattern.observer.RezervasyonOlayTipi;
import com.klu.otel.pattern.observer.RezervasyonOlayYoneticisi;
import com.klu.otel.pattern.observer.RezervasyonOlayi;
import com.klu.otel.pattern.singleton.OtelKurallariYoneticisi;
import com.klu.otel.pattern.state.IptalPolitikasi;
import com.klu.otel.pattern.state.RezervasyonStateBaglami;
import com.klu.otel.pattern.strategy.FiyatStratejiSecici;
import com.klu.otel.pattern.strategy.FiyatlandirmaStratejisi;
import com.klu.otel.repository.MusteriRepository;
import com.klu.otel.repository.OdemeRepository;
import com.klu.otel.repository.RezervasyonRepository;
import com.klu.otel.security.KullaniciPrincipal;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class RezervasyonService {

    private static final List<RezervasyonDurum> CAKISMA_HARIC_DURUMLAR = List.of(
            RezervasyonDurum.IPTAL_EDILDI,
            RezervasyonDurum.TAMAMLANDI
    );

    private final RezervasyonRepository rezervasyonRepository;
    private final MusteriService musteriService;
    private final OdaService odaService;
    private final MusteriRepository musteriRepository;
    private final OdemeRepository odemeRepository;
    private final FiyatStratejiSecici fiyatStratejiSecici;
    private final RezervasyonStateBaglami stateBaglami;
    private final RezervasyonOlayYoneticisi olayYoneticisi;
    private final DtoMapper dtoMapper;

    public RezervasyonService(RezervasyonRepository rezervasyonRepository,
                              MusteriService musteriService,
                              OdaService odaService,
                              MusteriRepository musteriRepository,
                              OdemeRepository odemeRepository,
                              FiyatStratejiSecici fiyatStratejiSecici,
                              RezervasyonStateBaglami stateBaglami,
                              RezervasyonOlayYoneticisi olayYoneticisi,
                              DtoMapper dtoMapper) {
        this.rezervasyonRepository = rezervasyonRepository;
        this.musteriService = musteriService;
        this.odaService = odaService;
        this.musteriRepository = musteriRepository;
        this.odemeRepository = odemeRepository;
        this.fiyatStratejiSecici = fiyatStratejiSecici;
        this.stateBaglami = stateBaglami;
        this.olayYoneticisi = olayYoneticisi;
        this.dtoMapper = dtoMapper;
    }

    @Transactional(readOnly = true)
    public FiyatOnizlemeYaniti fiyatOnizle(FiyatOnizlemeIstegi istek) {
        BaseRoom oda = odaService.odaBul(istek.odaId());
        tarihVeKapasiteDogrula(oda, istek.girisTarihi(), istek.cikisTarihi(), istek.kisiSayisi(), true);

        long gece = ChronoUnit.DAYS.between(istek.girisTarihi(), istek.cikisTarihi());
        FiyatlandirmaStratejisi strateji = fiyatStratejiSecici.otomatikSec(
                istek.girisTarihi(), istek.cikisTarihi()
        );
        BigDecimal temelTutar = strateji.hesapla(oda, istek.girisTarihi(), istek.cikisTarihi());
        OdaHizmetBileseni dekore = EkHizmetDecoratorFabrikasi.uygula(
                new TemelOdaBileseni(temelTutar, oda.getOdaNumarasi()),
                istek.ekHizmetler(),
                gece,
                istek.kisiSayisi()
        );
        BigDecimal toplam = dekore.getToplamFiyat();
        BigDecimal ekTutar = toplam.subtract(temelTutar);
        List<String> hizmetAdlari = dekore.getEkHizmetler().stream().map(h -> h.getHizmetAdi()).toList();

        return new FiyatOnizlemeYaniti(
                gece,
                strateji.getTip(),
                strateji.getAciklama(),
                temelTutar,
                ekTutar,
                toplam,
                hizmetAdlari
        );
    }

    @Transactional
    public RezervasyonYaniti musteriRezervasyonOlustur(Long musteriId, RezervasyonOlusturIstegi istek) {
        return ortakRezervasyonOlustur(
                musteriId,
                istek.odaId(),
                istek.girisTarihi(),
                istek.cikisTarihi(),
                istek.kisiSayisi(),
                istek.ekHizmetler(),
                istek.ozelNotlar()
        );
    }

    @Transactional
    public RezervasyonYaniti personelRezervasyonOlustur(PersonelRezervasyonIstegi istek) {
        return ortakRezervasyonOlustur(
                istek.musteriId(),
                istek.odaId(),
                istek.girisTarihi(),
                istek.cikisTarihi(),
                istek.kisiSayisi(),
                istek.ekHizmetler(),
                istek.ozelNotlar()
        );
    }

    private RezervasyonYaniti ortakRezervasyonOlustur(Long musteriId, Long odaId,
                                                     LocalDate giris, LocalDate cikis,
                                                     int kisiSayisi, List<String> ekHizmetler,
                                                     String ozelNotlar) {
        Musteri musteri = musteriService.musteriBul(musteriId);
        // Oda satirini kilitle: ayni odaya es zamanli iki istek sirayla islenir, cakisma kontrolu guvenilir olur.
        BaseRoom oda = odaService.odaBulKilitli(odaId);

        tarihVeKapasiteDogrula(oda, giris, cikis, kisiSayisi, true);

        if (rezervasyonRepository.cakisanRezervasyonVarMi(oda.getId(), giris, cikis, CAKISMA_HARIC_DURUMLAR)) {
            throw new IsKuraliIhlaliException("Secilen tarih araliginda bu oda icin cakisan bir rezervasyon bulunmaktadir.");
        }

        FiyatlandirmaStratejisi strateji = fiyatStratejiSecici.otomatikSec(giris, cikis);

        Rezervasyon yeniRezervasyon = RezervasyonBuilder.yeni()
                .musteri(musteri)
                .oda(oda)
                .tarihler(giris, cikis)
                .kisiSayisi(kisiSayisi)
                .fiyatStratejisi(strateji)
                .ekHizmetKodlari(ekHizmetler)
                .ozelNotlar(ozelNotlar)
                .baslangicDurumu(RezervasyonDurum.ONAYLANDI)
                .build();

        Rezervasyon kaydedilen = rezervasyonRepository.save(yeniRezervasyon);
        olayYoneticisi.olayYayinla(RezervasyonOlayi.of(
                RezervasyonOlayTipi.OLUSTURULDU,
                kaydedilen,
                giris + " - " + cikis + " tarihleri icin yeni rezervasyon olusturuldu."
        ));

        return dtoMapper.rezervasyonYaniti(kaydedilen, List.of());
    }

    @Transactional
    public RezervasyonYaniti onayla(Long rezervasyonId) {
        Rezervasyon rez = rezervasyonBulKilitli(rezervasyonId);
        stateBaglami.onayla(rez);
        Rezervasyon guncel = rezervasyonRepository.save(rez);
        olayYoneticisi.olayYayinla(RezervasyonOlayi.of(
                RezervasyonOlayTipi.ONAYLANDI,
                guncel,
                "Rezervasyon onaylandi."
        ));
        return yanitHazirla(guncel);
    }

    @Transactional
    public RezervasyonYaniti iptalEt(Long rezervasyonId, KullaniciPrincipal caller) {
        Rezervasyon rez = rezervasyonBulKilitli(rezervasyonId);
        if (caller.getRol() == KullaniciRol.MUSTERI
                && !rez.getMusteri().getId().equals(caller.getId())) {
            throw new AccessDeniedException("Yalnizca kendi rezervasyonunuzu iptal edebilirsiniz.");
        }
        OtelKurallariYoneticisi kurallar = OtelKurallariYoneticisi.getInstance();
        IptalPolitikasi politika = caller.getRol() == KullaniciRol.MUSTERI
                ? IptalPolitikasi.musteri(kurallar.getCheckInLocalTime(), kurallar.getIptalSuresiSaat())
                : IptalPolitikasi.personel();
        stateBaglami.iptalEt(rez, politika);
        Rezervasyon guncel = rezervasyonRepository.save(rez);

        BigDecimal iadeToplami = odemeleriOtomatikIadeEt(guncel);
        String sureBilgisi = caller.getRol() == KullaniciRol.MUSTERI
                ? "check-in saatinden (" + kurallar.getCheckInSaati() + ") en az "
                        + kurallar.getIptalSuresiSaat() + " saat once iptal edildi"
                : "personel tarafindan iptal edildi";
        String iadeBilgisi = iadeToplami.compareTo(BigDecimal.ZERO) > 0
                ? " ve " + iadeToplami + " " + kurallar.getParaBirimi() + " tutarindaki odeme otomatik iade edildi."
                : ".";

        olayYoneticisi.olayYayinla(RezervasyonOlayi.of(
                RezervasyonOlayTipi.IPTAL_EDILDI,
                guncel,
                "Rezervasyon " + sureBilgisi + ", oda musaitligi guncellendi" + iadeBilgisi
        ));
        return yanitHazirla(guncel);
    }

    private BigDecimal odemeleriOtomatikIadeEt(Rezervasyon rez) {
        List<Odeme> aktifOdemeler = odemeRepository.findByRezervasyonIdOrderByIslemTarihiDesc(rez.getId()).stream()
                .filter(o -> o.getOdemeDurumu() != OdemeDurum.IADE_EDILDI)
                .toList();
        BigDecimal toplamIade = BigDecimal.ZERO;
        for (Odeme odeme : aktifOdemeler) {
            odeme.iadeEt("Rezervasyon iptali nedeniyle otomatik iade edildi");
            odemeRepository.save(odeme);
            toplamIade = toplamIade.add(odeme.getTutar());
            olayYoneticisi.olayYayinla(RezervasyonOlayi.of(
                    RezervasyonOlayTipi.ODEME_IADE_EDILDI,
                    rez,
                    odeme.getTutar() + " TRY tutarindaki odeme (" + odeme.getReferansKodu()
                            + ") rezervasyon iptali nedeniyle otomatik iade edildi."
            ));
        }
        return toplamIade;
    }

    @Transactional
    public RezervasyonYaniti checkInYap(Long rezervasyonId) {
        Rezervasyon rez = rezervasyonBulKilitli(rezervasyonId);
        stateBaglami.checkInYap(rez);
        Rezervasyon guncel = rezervasyonRepository.save(rez);
        olayYoneticisi.olayYayinla(RezervasyonOlayi.of(
                RezervasyonOlayTipi.CHECK_IN,
                guncel,
                "Musteri girisi (Check-In) tamamlandi."
        ));
        return yanitHazirla(guncel);
    }

    @Transactional
    public RezervasyonYaniti checkOutYap(Long rezervasyonId) {
        Rezervasyon rez = rezervasyonBulKilitli(rezervasyonId);
        stateBaglami.checkOutYap(rez);
        musteriRepository.save(rez.getMusteri());
        Rezervasyon guncel = rezervasyonRepository.save(rez);
        olayYoneticisi.olayYayinla(RezervasyonOlayi.of(
                RezervasyonOlayTipi.CHECK_OUT,
                guncel,
                "Musteri cikisi (Check-Out) tamamlandi, oda temizlik durumuna alindi."
        ));
        return yanitHazirla(guncel);
    }

    @Transactional(readOnly = true)
    public RezervasyonYaniti detayGetir(Long rezervasyonId, KullaniciPrincipal caller) {
        Rezervasyon rez = rezervasyonBul(rezervasyonId);
        if (caller.getRol() == KullaniciRol.MUSTERI
                && !rez.getMusteri().getId().equals(caller.getId())) {
            throw new AccessDeniedException("Baska bir musterinin rezervasyon detayina erisemezsiniz.");
        }
        return yanitHazirla(rez);
    }

    @Transactional(readOnly = true)
    public List<RezervasyonYaniti> musteriRezervasyonlari(Long musteriId) {
        return rezervasyonRepository.findByMusteriIdDetayli(musteriId).stream()
                .map(this::yanitHazirla)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RezervasyonYaniti> musteriGecmisKonaklamalari(Long musteriId) {
        return rezervasyonRepository.findByMusteriIdDetayli(musteriId).stream()
                .filter(r -> r.getDurum() == RezervasyonDurum.TAMAMLANDI)
                .map(this::yanitHazirla)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RezervasyonYaniti> filtrele(LocalDate baslangic, LocalDate bitis,
                                           String musteriArama, String odaNumarasi,
                                           OdaTipi odaTipi, RezervasyonDurum durum) {
        String temizMusteri = (musteriArama == null || musteriArama.isBlank()) ? null : musteriArama.trim();
        String temizOda = (odaNumarasi == null || odaNumarasi.isBlank()) ? null : odaNumarasi.trim();
        return rezervasyonRepository.filtreleRezervasyonlar(
                        baslangic, bitis, temizMusteri, temizOda, odaTipi, durum
                ).stream()
                .map(this::yanitHazirla)
                .toList();
    }

    /** Rezervasyon satirini kilitleyerek getirir; cagiran metot bir transaction icinde olmalidir. */
    public Rezervasyon rezervasyonBulKilitli(Long id) {
        return rezervasyonRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new KaynakBulunamadiException("Rezervasyon bulunamadi (ID: " + id + ")."));
    }

    public Rezervasyon rezervasyonBul(Long id) {
        return rezervasyonRepository.findById(id)
                .orElseThrow(() -> new KaynakBulunamadiException("Rezervasyon bulunamadi (ID: " + id + ")."));
    }

    private RezervasyonYaniti yanitHazirla(Rezervasyon rez) {
        return dtoMapper.rezervasyonYaniti(
                rez,
                odemeRepository.findByRezervasyonIdOrderByIslemTarihiDesc(rez.getId())
        );
    }

    private void tarihVeKapasiteDogrula(BaseRoom oda, LocalDate giris, LocalDate cikis,
                                        int kisiSayisi, boolean gecmisTarihEngelle) {
        if (giris == null || cikis == null) {
            throw new IsKuraliIhlaliException("Giris ve cikis tarihleri zorunludur.");
        }
        if (gecmisTarihEngelle && giris.isBefore(LocalDate.now())) {
            throw new IsKuraliIhlaliException("Gecmis bir tarihe rezervasyon olusturulamaz.");
        }
        if (!cikis.isAfter(giris)) {
            throw new IsKuraliIhlaliException("Cikis tarihi giris tarihinden sonra olmalidir.");
        }
        if (!oda.kapasiteUygunMu(kisiSayisi)) {
            throw new IsKuraliIhlaliException("Kisi sayisi oda kapasitesini (" + oda.getKapasite() + ") asamaz.");
        }
        if (!oda.rezervasyonaUygunFizikselDurumdaMi()) {
            throw new IsKuraliIhlaliException("Bakimdaki odaya rezervasyon olusturulamaz.");
        }
    }
}
