package com.klu.otel.service;

import com.klu.otel.dto.*;
import com.klu.otel.exception.IsKuraliIhlaliException;
import com.klu.otel.exception.KaynakBulunamadiException;
import com.klu.otel.model.BaseUser;
import com.klu.otel.model.Musteri;
import com.klu.otel.model.Odeme;
import com.klu.otel.model.Rezervasyon;
import com.klu.otel.model.enums.OdemeDurum;
import com.klu.otel.model.enums.RezervasyonDurum;
import com.klu.otel.repository.KullaniciRepository;
import com.klu.otel.repository.MusteriRepository;
import com.klu.otel.repository.OdemeRepository;
import com.klu.otel.repository.RezervasyonRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class MusteriService {

    private final MusteriRepository musteriRepository;
    private final KullaniciRepository kullaniciRepository;
    private final RezervasyonRepository rezervasyonRepository;
    private final OdemeRepository odemeRepository;
    private final AuthService authService;
    private final PasswordEncoder passwordEncoder;
    private final DtoMapper dtoMapper;

    public MusteriService(MusteriRepository musteriRepository,
                          KullaniciRepository kullaniciRepository,
                          RezervasyonRepository rezervasyonRepository,
                          OdemeRepository odemeRepository,
                          AuthService authService,
                          PasswordEncoder passwordEncoder,
                          DtoMapper dtoMapper) {
        this.musteriRepository = musteriRepository;
        this.kullaniciRepository = kullaniciRepository;
        this.rezervasyonRepository = rezervasyonRepository;
        this.odemeRepository = odemeRepository;
        this.authService = authService;
        this.passwordEncoder = passwordEncoder;
        this.dtoMapper = dtoMapper;
    }

    @Transactional(readOnly = true)
    public MusteriYaniti profilGetir(Long musteriId) {
        return dtoMapper.musteriYaniti(musteriBul(musteriId));
    }

    @Transactional
    public MusteriYaniti profilGuncelle(Long musteriId, ProfilGuncelleIstegi istek) {
        Musteri musteri = musteriBul(musteriId);
        String yeniEposta = istek.eposta().trim().toLowerCase();
        if (!musteri.getEposta().equalsIgnoreCase(yeniEposta)
                && kullaniciRepository.existsByEpostaIgnoreCase(yeniEposta)) {
            throw new IsKuraliIhlaliException("Bu e-posta adresi baska bir kullanici tarafindan kullaniliyor.");
        }
        musteri.iletisimBilgisiGuncelle(istek.ad(), istek.soyad(), yeniEposta, istek.telefon());
        if (istek.adres() != null) {
            musteri.setAdres(istek.adres().trim());
        }
        return dtoMapper.musteriYaniti(musteriRepository.save(musteri));
    }

    @Transactional
    public void sifreDegistir(Long kullaniciId, SifreDegistirIstegi istek) {
        BaseUser user = kullaniciRepository.findById(kullaniciId)
                .orElseThrow(() -> new KaynakBulunamadiException("Kullanici bulunamadi."));
        if (!passwordEncoder.matches(istek.mevcutSifre(), user.getSifreHash())) {
            throw new IsKuraliIhlaliException("Mevcut sifreniz hatali.");
        }
        user.sifreGuncelle(passwordEncoder.encode(istek.yeniSifre()));
        kullaniciRepository.save(user);
    }

    @Transactional
    public MusteriYaniti personelIcinMusteriOlustur(KayitIstegi istek) {
        Musteri musteri = authService.musteriOlusturVeKaydet(istek);
        return dtoMapper.musteriYaniti(musteri);
    }

    @Transactional(readOnly = true)
    public List<MusteriYaniti> musteriAra(String arama) {
        List<Musteri> musteriler = (arama == null || arama.isBlank())
                ? musteriRepository.findAll()
                : musteriRepository.araMusteri(arama.trim());
        return musteriler.stream().map(dtoMapper::musteriYaniti).toList();
    }

    @Transactional(readOnly = true)
    public MusteriDetayYaniti musteriDetayGetir(Long musteriId) {
        Musteri musteri = musteriBul(musteriId);
        List<Rezervasyon> tumRezervasyonlar = rezervasyonRepository.findByMusteriIdDetayli(musteriId);

        List<RezervasyonYaniti> rezYanitlari = tumRezervasyonlar.stream()
                .map(r -> dtoMapper.rezervasyonYaniti(r, odemeRepository.findByRezervasyonIdOrderByIslemTarihiDesc(r.getId())))
                .toList();

        List<RezervasyonYaniti> gecmisKonaklamalar = rezYanitlari.stream()
                .filter(r -> r.durum() == RezervasyonDurum.TAMAMLANDI)
                .toList();

        List<Odeme> odemeler = odemeRepository.findByRezervasyonMusteriIdOrderByIslemTarihiDesc(musteriId);
        List<OdemeYaniti> odemeYanitlari = odemeler.stream().map(dtoMapper::odemeYaniti).toList();
        BigDecimal toplamOdenen = odemeler.stream()
                .filter(o -> o.getOdemeDurumu() != OdemeDurum.IADE_EDILDI)
                .map(Odeme::getTutar)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new MusteriDetayYaniti(
                dtoMapper.musteriYaniti(musteri),
                rezYanitlari,
                gecmisKonaklamalar,
                odemeYanitlari,
                toplamOdenen
        );
    }

    public Musteri musteriBul(Long id) {
        return musteriRepository.findById(id)
                .orElseThrow(() -> new KaynakBulunamadiException("Musteri bulunamadi (ID: " + id + ")."));
    }
}
