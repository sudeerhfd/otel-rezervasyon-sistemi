package com.klu.otel.service;

import com.klu.otel.dto.GirisIstegi;
import com.klu.otel.dto.GirisYaniti;
import com.klu.otel.dto.KayitIstegi;
import com.klu.otel.exception.IsKuraliIhlaliException;
import com.klu.otel.model.BaseUser;
import com.klu.otel.model.Musteri;
import com.klu.otel.repository.KullaniciRepository;
import com.klu.otel.repository.MusteriRepository;
import com.klu.otel.repository.PersonelRepository;
import com.klu.otel.security.JwtTokenProvider;
import com.klu.otel.security.KullaniciPrincipal;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.concurrent.ThreadLocalRandom;

@Service
public class AuthService {

    private final KullaniciRepository kullaniciRepository;
    private final MusteriRepository musteriRepository;
    private final PersonelRepository personelRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;

    public AuthService(KullaniciRepository kullaniciRepository,
                       MusteriRepository musteriRepository,
                       PersonelRepository personelRepository,
                       PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager,
                       JwtTokenProvider jwtTokenProvider) {
        this.kullaniciRepository = kullaniciRepository;
        this.musteriRepository = musteriRepository;
        this.personelRepository = personelRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @Transactional
    public GirisYaniti musteriKayit(KayitIstegi istek) {
        Musteri musteri = musteriOlusturVeKaydet(istek);
        KullaniciPrincipal principal = new KullaniciPrincipal(musteri);
        String token = jwtTokenProvider.tokenUret(principal);
        return girisYanitiOlustur(token, musteri);
    }

    @Transactional
    public Musteri musteriOlusturVeKaydet(KayitIstegi istek) {
        String eposta = istek.eposta().trim().toLowerCase();
        String kullaniciAdi = istek.kullaniciAdi().trim();

        if (kullaniciRepository.existsByEpostaIgnoreCase(eposta)) {
            throw new IsKuraliIhlaliException("Bu e-posta adresi zaten kayitli.");
        }
        if (kullaniciRepository.existsByKullaniciAdiIgnoreCase(kullaniciAdi)) {
            throw new IsKuraliIhlaliException("Bu kullanici adi zaten kullaniliyor.");
        }

        String musteriNo = benzersizMusteriNoUret();
        String sifreHash = passwordEncoder.encode(istek.sifre());

        Musteri musteri = new Musteri(
                istek.ad().trim(),
                istek.soyad().trim(),
                eposta,
                istek.telefon().trim(),
                kullaniciAdi,
                sifreHash,
                musteriNo,
                istek.adres() != null ? istek.adres().trim() : ""
        );
        return musteriRepository.save(musteri);
    }

    public GirisYaniti girisYap(GirisIstegi istek) {
        String kimlik = istek.kimlik().trim();
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(kimlik, istek.sifre())
        );
        KullaniciPrincipal principal = (KullaniciPrincipal) auth.getPrincipal();
        BaseUser user = kullaniciRepository.findById(principal.getId())
                .or(() -> musteriRepository.findByMusteriNoIgnoreCase(kimlik).map(m -> (BaseUser) m))
                .or(() -> personelRepository.findByPersonelNoIgnoreCase(kimlik).map(p -> (BaseUser) p))
                .orElseThrow(() -> new IsKuraliIhlaliException("Kullanici bilgisi yuklenemedi."));

        String token = jwtTokenProvider.tokenUret(principal);
        return girisYanitiOlustur(token, user);
    }

    private GirisYaniti girisYanitiOlustur(String token, BaseUser user) {
        return new GirisYaniti(
                token,
                user.getId(),
                user.getAd(),
                user.getSoyad(),
                user.getEposta(),
                user.getTelefon(),
                user.getKullaniciAdi(),
                user.getKullaniciKodu(),
                user.getRol(),
                user.getYetkiler()
        );
    }

    private String benzersizMusteriNoUret() {
        long baz = 1001 + musteriRepository.count();
        String aday = "MUS-" + baz;
        while (musteriRepository.existsByMusteriNoIgnoreCase(aday)) {
            aday = "MUS-" + ThreadLocalRandom.current().nextInt(1000, 99999);
        }
        return aday;
    }
}
