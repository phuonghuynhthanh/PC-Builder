package iuh.fit.nhom1.n1_18ctt_be.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;

@Configuration
@ConfigurationProperties(prefix = "sepay")
@Data
public class SepayConfig {
    private String account = "VQRQAFPRN7654";
    private String bank = "MBBank";
    private boolean demoMode = false;
    private BigDecimal demoAmount = new BigDecimal("2000");
}

