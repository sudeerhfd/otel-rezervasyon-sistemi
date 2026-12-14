package com.klu.otel.security;

import com.klu.otel.model.BaseUser;
import com.klu.otel.model.enums.KullaniciRol;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

public class KullaniciPrincipal implements UserDetails {

    private final Long id;
    private final String kullaniciAdi;
    private final String sifreHash;
    private final KullaniciRol rol;
    private final String kullaniciKodu;
    private final String tamAd;
    private final boolean aktif;

    public KullaniciPrincipal(BaseUser user) {
        this.id = user.getId();
        this.kullaniciAdi = user.getKullaniciAdi();
        this.sifreHash = user.getSifreHash();
        this.rol = user.getRol();
        this.kullaniciKodu = user.getKullaniciKodu();
        this.tamAd = user.tamAdGetir();
        this.aktif = user.isAktif();
    }

    public Long getId() {
        return id;
    }

    public KullaniciRol getRol() {
        return rol;
    }

    public String getKullaniciKodu() {
        return kullaniciKodu;
    }

    public String getTamAd() {
        return tamAd;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + rol.name()));
    }

    @Override
    public String getPassword() {
        return sifreHash;
    }

    @Override
    public String getUsername() {
        return kullaniciAdi;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return aktif;
    }
}
