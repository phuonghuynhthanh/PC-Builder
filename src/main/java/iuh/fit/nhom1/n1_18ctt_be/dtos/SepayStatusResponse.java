package iuh.fit.nhom1.n1_18ctt_be.dtos;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SepayStatusResponse {
    private Long orderId;
    private String status;

    @JsonProperty("paid")
    private boolean isPaid;
}

