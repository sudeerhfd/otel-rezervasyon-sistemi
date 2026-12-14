package com.klu.otel.service;

import java.time.format.DateTimeFormatter;
import java.time.YearMonth;
import com.klu.otel.model.enums.OdemeYontemi;
import com.klu.otel.dto.KartOdemeIstegi;
import com.klu.otel.dto.OdemeOlusturIstegi;
import com.klu.otel.dto.OdemeYaniti;
import com.klu.otel.exception.IsKuraliIhlaliException;
import com.klu.otel.exception.KaynakBulunamadiException;
import com.klu.otel.model.Odeme;
import com.klu.otel.model.Rezervasyon;
import com.klu.otel.model.enums.KullaniciRol;
import com.klu.otel.model.enums.OdemeDurum;
import com.klu.otel.model.enums.RezervasyonDurum;
import com.klu.otel.pattern.observer.RezervasyonOlayTipi;
import com.klu.otel.pattern.observer.RezervasyonOlayYoneticisi;
import com.klu.otel.pattern.observer.RezervasyonOlayi;
import com.klu.otel.repository.OdemeRepository;
import com.klu.otel.security.KullaniciPrincipal;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class OdemeService {

    private final OdemeRepository odemeRepository;
    private final RezervasyonService rezervasyonService;
    private final RezervasyonOlayYoneticisi olayYoneticisi;
    private final DtoMapper dtoMapper;

    public OdemeService(OdemeRepository odemeRepository,
                        RezervasyonService rezervasyonService,
                        RezervasyonOlayYoneticisi olayYoneticisi,
                        DtoMapper dtoMapper) {
        this.odemeRepository = odemeRepository;
        this.rezervasyonService = rezervasyonService;
        this.olayYoneticisi = olayYoneticisi;
        this.dtoMapper = dtoMapper;
    }

    /**
     * Personel odeme kaydi. Rezervasyon satiri PESSIMISTIC_WRITE ile kilitlenir; kalan borc
     * kilit alindiktan sonra hesaplanir, boylece es zamanli odemeler fazla tahsilat yapamaz.
     */
    @Transactional
    public OdemeYaniti odemeKaydet(OdemeOlusturIstegi istek) {
        Rezervasyon rez = rezervasyonService.rezervasyonBulKilitli(istek.rezervasyonId());
        return tahsilatYap(rez, istek.tutar(), istek.odemeYontemi(), istek.aciklama());
    }

    @Transactional
    public OdemeYaniti kartlaOde(KartOdemeIstegi istek, KullaniciPrincipal caller) {
        // Kilit, transaction'daki ilk veritabani okumasi olmali (borc hesabi kilitten sonra guncel veriyi gorsun).
        Rezervasyon rez = rezervasyonService.rezervasyonBulKilitli(istek.rezervasyonId());
        if (!rez.getMusteri().getId().equals(caller.getId())) {
            throw new AccessDeniedException("Yalnizca kendi rezervasyonunuzu odeyebilirsiniz.");
        }
        YearMonth sonAy = YearMonth.parse(istek.sonKullanma(), DateTimeFormatter.ofPattern("MM/yy"));
        if (sonAy.isBefore(YearMonth.now())) {
            throw new IsKuraliIhlaliException("Kartin son kullanma tarihi gecmis.");
        }
        // Tutar istemciden alinmaz; kalan borc kilit altinda sunucuda hesaplanir.
        String sonDort = istek.kartNumarasi().substring(12);
        return tahsilatYap(rez, kalanBorc(rez), OdemeYontemi.KREDI_KARTI,
                "Online kart odemesi (simulasyon) **** " + sonDort);
    }

    /** Cagiran, rezervasyon satirini kilitlemis ve bir transaction icinde olmalidir. */
    private OdemeYaniti tahsilatYap(Rezervasyon rez, BigDecimal tutar, OdemeYontemi yontem, String aciklamaMetni) {
        if (rez.getDurum() == RezervasyonDurum.IPTAL_EDILDI) {
            throw new IsKuraliIhlaliException("Iptal edilmis rezervasyon icin odeme alinamaz.");
        }
        if (rez.getDurum() == RezervasyonDurum.TAMAMLANDI) {
            throw new IsKuraliIhlaliException("Tamamlanmis rezervasyon icin odeme alinamaz.");
        }
        if (rez.getDurum() != RezervasyonDurum.KONAKLAMADA && rez.tarihiGecmisMi(LocalDate.now())) {
            throw new IsKuraliIhlaliException("Tarihi gecmis rezervasyon icin odeme alinamaz.");
        }

        BigDecimal oncekiOdenen = odenenToplam(rez);
        BigDecimal kalan = rez.getToplamTutar().subtract(oncekiOdenen);
        if (kalan.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IsKuraliIhlaliException("Bu rezervasyonun odemesi zaten tamamen alinmistir.");
        }
        if (tutar.compareTo(kalan) > 0) {
            throw new IsKuraliIhlaliException("Odeme tutari kalan borcu (" + kalan + " TRY) asamaz.");
        }

        BigDecimal yeniToplam = oncekiOdenen.add(tutar);
        OdemeDurum yeniDurum = yeniToplam.compareTo(rez.getToplamTutar()) >= 0
                ? OdemeDurum.ODENDI
                : OdemeDurum.KISMI;

        String referans = "PAY-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String aciklama = (aciklamaMetni == null || aciklamaMetni.isBlank())
                ? "Resepsiyon odeme kaydi"
                : aciklamaMetni.trim();

        Odeme odeme = new Odeme(rez, tutar, yontem, yeniDurum, referans, aciklama);
        Odeme kaydedilen = odemeRepository.save(odeme);

        olayYoneticisi.olayYayinla(RezervasyonOlayi.of(
                RezervasyonOlayTipi.ODEME_ALINDI,
                rez,
                tutar + " TRY tutarinda odeme alindi (" + yontem + ")."
        ));

        return dtoMapper.odemeYaniti(kaydedilen);
    }

    private BigDecimal odenenToplam(Rezervasyon rez) {
        return odemeRepository.findByRezervasyonIdOrderByIslemTarihiDesc(rez.getId()).stream()
                .filter(o -> o.getOdemeDurumu() != OdemeDurum.IADE_EDILDI)
                .map(Odeme::getTutar)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal kalanBorc(Rezervasyon rez) {
        return rez.getToplamTutar().subtract(odenenToplam(rez));
    }

    @Transactional(readOnly = true)
    public List<OdemeYaniti> rezervasyonOdemeleri(Long rezervasyonId, KullaniciPrincipal caller) {
        Rezervasyon rez = rezervasyonService.rezervasyonBul(rezervasyonId);
        if (caller.getRol() == KullaniciRol.MUSTERI
                && !rez.getMusteri().getId().equals(caller.getId())) {
            throw new AccessDeniedException("Yalnizca kendi rezervasyon odemelerinizi gorebilirsiniz.");
        }
        return odemeRepository.findByRezervasyonIdOrderByIslemTarihiDesc(rezervasyonId)
                .stream()
                .map(dtoMapper::odemeYaniti)
                .toList();
    }

    @Transactional
    public OdemeYaniti odemeIadeEt(Long odemeId, String aciklama) {
        // Odeme ile ayni rezervasyon kilidini kullanir; iade ve tahsilat ayni anda islenemez.
        Long rezervasyonId = odemeRepository.findRezervasyonIdByOdemeId(odemeId)
                .orElseThrow(() -> new KaynakBulunamadiException("Odeme kaydi bulunamadi (ID: " + odemeId + ")."));
        rezervasyonService.rezervasyonBulKilitli(rezervasyonId);
        Odeme odeme = odemeRepository.findById(odemeId)
                .orElseThrow(() -> new KaynakBulunamadiException("Odeme kaydi bulunamadi (ID: " + odemeId + ")."));
        String engel = iadeEngelNedeni(odeme);
        if (engel != null) {
            throw new IsKuraliIhlaliException(engel);
        }
        String iadeNotu = (aciklama != null && !aciklama.isBlank()) ? aciklama.trim() : "Personel tarafindan iade edildi";
        odeme.iadeEt(iadeNotu);
        Odeme guncel = odemeRepository.save(odeme);

        olayYoneticisi.olayYayinla(RezervasyonOlayi.of(
                RezervasyonOlayTipi.ODEME_IADE_EDILDI,
                odeme.getRezervasyon(),
                odeme.getTutar() + " TRY tutarindaki odeme (" + odeme.getReferansKodu() + ") iade edildi."
        ));

        return dtoMapper.odemeYaniti(guncel);
    }

    /**
     * Bir odeme kaydinin iade edilip edilemeyecegini merkezi is kurallarina gore denetler.
     * Iade uygunsa null, aksi halde engelleme nedenini dondurur.
     */
    public static String iadeEngelNedeni(Odeme odeme) {
        if (odeme.getOdemeDurumu() == OdemeDurum.IADE_EDILDI) {
            return "Bu odeme zaten iade edilmistir.";
        }
        Rezervasyon rez = odeme.getRezervasyon();
        if (rez.getDurum() == RezervasyonDurum.KONAKLAMADA) {
            return "Check-in yapilmis rezervasyonlar icin odeme iadesi yapilamaz.";
        }
        if (rez.getDurum() == RezervasyonDurum.TAMAMLANDI || rez.getCheckInTarihi() != null) {
            return "Check-in yapilmis veya tamamlanmis rezervasyonlar icin odeme iadesi yapilamaz.";
        }
        if (rez.tarihiGecmisMi(LocalDate.now())) {
            return "Tarihi gecmis rezervasyonlar icin odeme iadesi yapilamaz.";
        }
        return null;
    }

    @Transactional(readOnly = true)
    public List<OdemeYaniti> tumOdemeler() {
        return odemeRepository.findAllByOrderByIslemTarihiDesc().stream()
                .map(dtoMapper::odemeYaniti)
                .toList();
    }
}
