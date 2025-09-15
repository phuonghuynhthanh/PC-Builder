package iuh.fit.nhom1.n1_18ctt_be.models.converters;

import iuh.fit.nhom1.n1_18ctt_be.models.enums.UserStatus;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class UserStatusConverter extends EnumCodeConverter<UserStatus> {
    public UserStatusConverter() {
        super(UserStatus.class);
    }
}
