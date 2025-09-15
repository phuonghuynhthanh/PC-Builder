package iuh.fit.nhom1.n1_18ctt_be.models.converters;

import jakarta.persistence.AttributeConverter;
import java.lang.reflect.Method;

/**
 * Generic converter cho tất cả các enum có method getCode() và fromCode(String)
 * @param <E> Loại enum
 */
public class EnumCodeConverter<E extends Enum<E>> implements AttributeConverter<E, String> {

    private final Class<E> enumClass;

    public EnumCodeConverter(Class<E> enumClass) {
        this.enumClass = enumClass;
    }

    @Override
    public String convertToDatabaseColumn(E attribute) {
        if (attribute == null) {
            return null;
        }
        try {
            // Gọi method getCode() của enum
            Method getCodeMethod = enumClass.getMethod("getCode");
            return (String) getCodeMethod.invoke(attribute);
        } catch (Exception e) {
            throw new RuntimeException("Không thể gọi getCode() cho enum " + enumClass.getSimpleName(), e);
        }
    }

    @Override
    public E convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.isEmpty()) {
            return null;
        }
        try {
            // Gọi static method fromCode(String) của enum
            Method fromCodeMethod = enumClass.getMethod("fromCode", String.class);
            return enumClass.cast(fromCodeMethod.invoke(null, dbData));
        } catch (Exception e) {
            // Fallback: thử tìm theo tên enum constant (để tương thích với dữ liệu cũ)
            try {
                return Enum.valueOf(enumClass, dbData);
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException(
                    "Không thể convert code '" + dbData + "' thành " + enumClass.getSimpleName(), ex);
            }
        }
    }
}
