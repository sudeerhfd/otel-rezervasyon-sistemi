package com.klu.otel.pattern.state;

import com.klu.otel.model.BaseRoom;
import com.klu.otel.model.enums.OdaDurum;
import java.util.Set;

/**
 * Oda durum gecis kurallarini tanimlayan State arayuzu.
 */
public interface OdaState {
    OdaDurum getDurum();
    Set<OdaDurum> izinVerilenHedefDurumlar();
    void durumaGec(BaseRoom oda, OdaDurum hedefDurum);
}
