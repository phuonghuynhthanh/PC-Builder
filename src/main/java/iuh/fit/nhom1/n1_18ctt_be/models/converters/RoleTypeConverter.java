package iuh.fit.nhom1.n1_18ctt_be.models.converters;

import iuh.fit.nhom1.n1_18ctt_be.models.enums.RoleType;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class RoleTypeConverter extends EnumCodeConverter<RoleType> {
    public RoleTypeConverter() {
        super(RoleType.class);
    }
}
