package iuh.fit.nhom1.n1_18ctt_be.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SepayQrResponse {
    private String qrUrl;
    private Long orderId;
    private String amount;
}

