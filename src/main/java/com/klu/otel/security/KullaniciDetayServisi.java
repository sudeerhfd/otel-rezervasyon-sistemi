package com.klu.otel.security;

import com.klu.otel.model.BaseUser;
import com.klu.otel.repository.KullaniciRepository;
import com.klu.otel.repository.MusteriRepository;
import com.klu.otel.repository.PersonelRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Kullanici adi, e-posta, musteri numarasi veya personel numarasi ile kimlik dogrulamayi destekler.
 */
@Service
public class KullaniciDetayServisi implements UserDetailsService {

    private final KullaniciRepository kullaniciRepository;
    private final MusteriRepository musteriRepository;
    private final PersonelRepository personelRepository;

    public KullaniciDetayServisi(KullaniciRepository kullaniciRepository,
                                 MusteriRepository musteriRepository,
                                 PersonelRepository personelRepository) {
        this.kullaniciRepository = kullaniciRepository;
        this.musteriRepository = musteriRepository;
        this.personelRepository = personelRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String girisKimligi) throws UsernameNotFoundException {
        if (girisKimligi == null || girisKimligi.isBlank()) {
            throw new UsernameNotFoundException("Kullanici kimligi bos olamaz.");
        }
        String kimlik = girisKimligi.trim();
        BaseUser user = kullaniciRepository.findByKullaniciAdiIgnoreCase(kimlik)
                .or(() -> kullaniciRepository.findByEpostaIgnoreCase(kimlik))
                .or(() -> musteriRepository.findByMusteriNoIgnoreCase(kimlik).map(m -> (BaseUser) m))
                .or(() -> personelRepository.findByPersonelNoIgnoreCase(kimlik).map(p -> (BaseUser) p))
                .orElseThrow(() -> new UsernameNotFoundException("Kullanici bulunamadi: " + kimlik));

        return new KullaniciPrincipal(user);
    }
}
