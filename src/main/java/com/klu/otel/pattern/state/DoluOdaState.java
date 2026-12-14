package com.klu.otel.pattern.state;

import com.klu.otel.model.enums.OdaDurum;
import org.springframework.stereotype.Component;
import java.util.EnumSet;
import java.util.Set;

@Component
public class DoluOdaState extends AbstractOdaState {
    @Override
    public OdaDurum getDurum() {
        return OdaDurum.DOLU;
    }

    @Override
    public Set<OdaDurum> izinVerilenHedefDurumlar() {
        return EnumSet.of(OdaDurum.TEMIZLIKTE, OdaDurum.MUSAIT);
    }
}
