package iuh.fit.nhom1.n1_18ctt_be.models.converters;

import iuh.fit.nhom1.n1_18ctt_be.models.enums.SlipStatus;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class SlipStatusConverter extends EnumCodeConverter<SlipStatus> {
    public SlipStatusConverter() {
        super(SlipStatus.class);
    }
}
