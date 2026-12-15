package com.klu.otel.service;

import com.klu.otel.dto.OdaDurumGuncelleIstegi;
import com.klu.otel.dto.OdaGuncelleIstegi;
import com.klu.otel.dto.OdaOlusturIstegi;
import com.klu.otel.dto.OdaYaniti;
import com.klu.otel.exception.IsKuraliIhlaliException;
import com.klu.otel.exception.KaynakBulunamadiException;
import com.klu.otel.model.BaseRoom;
import com.klu.otel.model.enums.OdaDurum;
import com.klu.otel.model.enums.OdaTipi;
import com.klu.otel.model.enums.RezervasyonDurum;
import com.klu.otel.pattern.factory.OdaFactory;
import com.klu.otel.pattern.state.OdaStateBaglami;
import com.klu.otel.pattern.strategy.FiyatStratejiSecici;
import com.klu.otel.pattern.strategy.FiyatlandirmaStratejisi;
import com.klu.otel.repository.OdaRepository;
import com.klu.otel.repository.RezervasyonRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
public class OdaService {

    private final OdaRepository odaRepository;
    private final RezervasyonRepository rezervasyonRepository;
    private final OdaFactory odaFactory;
    private final OdaStateBaglami odaStateBaglami;
    private final FiyatStratejiSecici fiyatStratejiSecici;
    private final DtoMapper dtoMapper;

    public OdaService(OdaRepository odaRepository,
                      RezervasyonRepository rezervasyonRepository,
                      OdaFactory odaFactory,
                      OdaStateBaglami odaStateBaglami,
                      FiyatStratejiSecici fiyatStratejiSecici,
                      DtoMapper dtoMapper) {
        this.odaRepository = odaRepository;
        this.rezervasyonRepository = rezervasyonRepository;
        this.odaFactory = odaFactory;
        this.odaStateBaglami = odaStateBaglami;
        this.fiyatStratejiSecici = fiyatStratejiSecici;
        this.dtoMapper = dtoMapper;
    }

    @Transactional
    public OdaYaniti odaOlustur(OdaOlusturIstegi istek) {
        if (odaRepository.existsByOdaNumarasiIgnoreCase(istek.odaNumarasi().trim())) {
            throw new IsKuraliIhlaliException("Bu oda numarasi zaten kayitli: " + istek.odaNumarasi());
        }
        BaseRoom oda = odaFactory.odaOlustur(
                istek.odaTipi(),
                istek.odaNumarasi(),
                istek.kapasite(),
                istek.gecelikFiyat(),
                istek.ozellikler(),
                istek.kat(),
                istek.resimUrl()
        );
        return dtoMapper.odaYaniti(odaRepository.save(oda), true, null);
    }

    @Transactional
    public OdaYaniti odaGuncelle(Long odaId, OdaGuncelleIstegi istek) {
        BaseRoom oda = odaBul(odaId);
        int aktifMaxKisi = rezervasyonRepository.odadakiEnYuksekAktifKisiSayisi(
                odaId,
                List.of(RezervasyonDurum.BEKLEMEDE, RezervasyonDurum.ONAYLANDI, RezervasyonDurum.KONAKLAMADA)
        );
        if (istek.kapasite() < aktifMaxKisi) {
            throw new IsKuraliIhlaliException(
                    "Bu odada " + aktifMaxKisi + " kisilik aktif rezervasyon bulundugu icin kapasite daha dusuk yapilamaz.");
        }
        oda.setKapasite(istek.kapasite());
        oda.setGecelikFiyat(istek.gecelikFiyat());
        if (istek.ozellikler() != null) {
            oda.setOzellikler(istek.ozellikler().trim());
        }
        oda.setKat(istek.kat());
        if (istek.resimUrl() != null) {
            String temizUrl = istek.resimUrl().trim();
            oda.setResimUrl(temizUrl.isEmpty() ? OdaFactory.varsayilanResimUrl(oda.getOdaTipi()) : temizUrl);
        }
        return dtoMapper.odaYaniti(odaRepository.save(oda), oda.getDurum() == OdaDurum.MUSAIT, null);
    }

    /**
     * CRUD - Delete: Rezervasyon gecmisi olan oda silinemez (veri tutarliligi); bu durumda oda
     * bakima alinarak satisa kapatilabilir.
     */
    @Transactional
    public void odaSil(Long odaId) {
        BaseRoom oda = odaBul(odaId);
        if (oda.getDurum() == OdaDurum.DOLU) {
            throw new IsKuraliIhlaliException("Misafir bulunan oda silinemez; once check-out yapilmalidir.");
        }
        if (rezervasyonRepository.existsByOdaId(odaId)) {
            throw new IsKuraliIhlaliException(
                    "Rezervasyon kaydi bulunan oda silinemez. Odayi satisa kapatmak icin durumunu 'BAKIMDA' yapin.");
        }
        odaRepository.delete(oda);
    }

    @Transactional
    public OdaYaniti odaDurumGuncelle(Long odaId, OdaDurumGuncelleIstegi istek) {
        BaseRoom oda = odaBul(odaId);
        var kim = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        boolean katGorevlisi = kim != null && kim.getAuthorities().stream().anyMatch(x -> x.getAuthority().equals("ROLE_KAT_GOREVLISI"));
        if (katGorevlisi) {
            var izinli = java.util.Set.of(OdaDurum.MUSAIT, OdaDurum.TEMIZLIKTE, OdaDurum.BAKIMDA);
            if (!izinli.contains(istek.durum())) {
                throw new IsKuraliIhlaliException("Kat gorevlisi odayi yalnizca temiz (MUSAIT), kirli (TEMIZLIKTE) veya BAKIMDA yapabilir.");
            }
            if (oda.getDurum() == OdaDurum.REZERVE || (oda.getDurum() == OdaDurum.DOLU && istek.durum() != OdaDurum.TEMIZLIKTE)) {
                throw new IsKuraliIhlaliException("Rezervasyonlu veya dolu odanin durumu temizlik disinda degistirilemez.");
            }
        }
        if (istek.durum() != OdaDurum.DOLU && rezervasyonRepository.odadaAktifRezervasyonVarMi(
                odaId, List.of(RezervasyonDurum.KONAKLAMADA))) {
            throw new IsKuraliIhlaliException(
                    "Odada aktif konaklama (check-in yapilmis misafir) varken oda durumu manuel degistirilemez; once check-out yapiniz.");
        }
        odaStateBaglami.durumDegistir(oda, istek.durum());
        return dtoMapper.odaYaniti(odaRepository.save(oda), oda.getDurum() == OdaDurum.MUSAIT, null);
    }

    @Transactional(readOnly = true)
    public List<OdaYaniti> odalariFiltrele(String odaNumarasi, OdaTipi odaTipi,
                                          Integer minKapasite, OdaDurum durum) {
        String temizNo = (odaNumarasi == null || odaNumarasi.isBlank()) ? null : odaNumarasi.trim();
        return odaRepository.filtreleOdalar(temizNo, odaTipi, minKapasite, durum)
                .stream()
                .map(o -> dtoMapper.odaYaniti(o, o.getDurum() == OdaDurum.MUSAIT, null))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<OdaYaniti> musaitOdalariAra(LocalDate girisTarihi, LocalDate cikisTarihi,
                                            int kisiSayisi, OdaTipi odaTipi) {
        if (girisTarihi == null || cikisTarihi == null) {
            throw new IsKuraliIhlaliException("Giris ve cikis tarihleri zorunludur.");
        }
        if (girisTarihi.isBefore(LocalDate.now())) {
            throw new IsKuraliIhlaliException("Giris tarihi bugunden once olamaz.");
        }
        if (!cikisTarihi.isAfter(girisTarihi)) {
            throw new IsKuraliIhlaliException("Cikis tarihi giris tarihinden sonra olmalidir.");
        }
        if (kisiSayisi < 1) {
            throw new IsKuraliIhlaliException("Kisi sayisi en az 1 olmalidir.");
        }

        List<RezervasyonDurum> haricDurumlar = List.of(
                RezervasyonDurum.IPTAL_EDILDI,
                RezervasyonDurum.TAMAMLANDI
        );

        List<BaseRoom> uygunOdalar = odaRepository.musaitOdalariBul(
                girisTarihi, cikisTarihi, kisiSayisi, odaTipi, haricDurumlar
        );

        FiyatlandirmaStratejisi strateji = fiyatStratejiSecici.otomatikSec(girisTarihi, cikisTarihi);
        return uygunOdalar.stream()
                .map(oda -> {
                    BigDecimal tahmini = strateji.hesapla(oda, girisTarihi, cikisTarihi);
                    return dtoMapper.odaYaniti(oda, true, tahmini);
                })
                .toList();
    }

    /** Oda satirini kilitleyerek getirir; rezervasyon olusturulurken cift rezervasyonu onler. */
    public BaseRoom odaBulKilitli(Long id) {
        return odaRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new KaynakBulunamadiException("Oda bulunamadi (ID: " + id + ")."));
    }

    public BaseRoom odaBul(Long id) {
        return odaRepository.findById(id)
                .orElseThrow(() -> new KaynakBulunamadiException("Oda bulunamadi (ID: " + id + ")."));
    }
}
