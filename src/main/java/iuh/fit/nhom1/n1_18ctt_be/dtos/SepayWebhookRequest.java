package iuh.fit.nhom1.n1_18ctt_be.dtos;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class SepayWebhookRequest {
    private Long id;
    private String gateway;

    @JsonProperty("transactionDate")
    private String transactionDate;

    @JsonProperty("accountNumber")
    private String accountNumber;

    private String code;
    private String content;

    @JsonProperty("transferType")
    private String transferType;

    @JsonProperty("transferAmount")
    private BigDecimal transferAmount;

    private BigDecimal accumulated;

    @JsonProperty("subAccount")
    private String subAccount;

    @JsonProperty("referenceCode")
    private String referenceCode;

    private String description;
}

