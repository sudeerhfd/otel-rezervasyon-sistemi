package com.klu.otel.pattern.state;

import com.klu.otel.model.enums.OdaDurum;
import org.springframework.stereotype.Component;
import java.util.EnumSet;
import java.util.Set;

@Component
public class TemizlikteOdaState extends AbstractOdaState {
    @Override
    public OdaDurum getDurum() {
        return OdaDurum.TEMIZLIKTE;
    }

    @Override
    public Set<OdaDurum> izinVerilenHedefDurumlar() {
        return EnumSet.of(OdaDurum.MUSAIT, OdaDurum.BAKIMDA, OdaDurum.REZERVE);
    }
}
