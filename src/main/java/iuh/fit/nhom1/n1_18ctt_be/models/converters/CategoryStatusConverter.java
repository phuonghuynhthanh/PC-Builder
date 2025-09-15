package iuh.fit.nhom1.n1_18ctt_be.models.converters;

import iuh.fit.nhom1.n1_18ctt_be.models.enums.CategoryStatus;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class CategoryStatusConverter extends EnumCodeConverter<CategoryStatus> {
    public CategoryStatusConverter() {
        super(CategoryStatus.class);
    }
}
