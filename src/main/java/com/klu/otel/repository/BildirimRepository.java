package com.klu.otel.repository;

import com.klu.otel.model.Bildirim;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface BildirimRepository extends JpaRepository<Bildirim, Long> {
    List<Bildirim> findByKullaniciIdOrderByTarihDesc(Long kullaniciId);
}
