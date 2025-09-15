package iuh.fit.nhom1.n1_18ctt_be.models.converters;

import iuh.fit.nhom1.n1_18ctt_be.models.enums.OrderType;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class OrderTypeConverter extends EnumCodeConverter<OrderType> {
    public OrderTypeConverter() {
        super(OrderType.class);
    }
}
