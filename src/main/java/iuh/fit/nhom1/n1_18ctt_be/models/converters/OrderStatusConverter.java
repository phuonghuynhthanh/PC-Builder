package iuh.fit.nhom1.n1_18ctt_be.models.converters;

import iuh.fit.nhom1.n1_18ctt_be.models.enums.OrderStatus;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class OrderStatusConverter extends EnumCodeConverter<OrderStatus> {
    public OrderStatusConverter() {
        super(OrderStatus.class);
    }
}
