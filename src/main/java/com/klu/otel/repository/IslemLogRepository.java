package com.klu.otel.repository;

import com.klu.otel.model.IslemLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface IslemLogRepository extends JpaRepository<IslemLog, Long> {
    List<IslemLog> findTop50ByOrderByOlusturmaTarihiDesc();
}
