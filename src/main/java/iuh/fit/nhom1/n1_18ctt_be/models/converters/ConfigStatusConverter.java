package iuh.fit.nhom1.n1_18ctt_be.models.converters;

import iuh.fit.nhom1.n1_18ctt_be.models.enums.ConfigStatus;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class ConfigStatusConverter extends EnumCodeConverter<ConfigStatus> {
    public ConfigStatusConverter() {
        super(ConfigStatus.class);
    }
}
