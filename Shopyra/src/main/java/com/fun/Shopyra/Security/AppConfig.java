package com.fun.Shopyra.Security;

import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.collection.spi.PersistentCollection;
import org.modelmapper.Condition;
import org.modelmapper.ModelMapper;
import org.modelmapper.convention.MatchingStrategies;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@Slf4j
public class AppConfig {

    @Value("${app.razorpay.key-id}")
    private String razorpayKeyId;

    @Value("${app.razorpay.key-secret}")
    private String razorpayKeySecret;

    @Bean
    public ModelMapper modelMapper() {
        ModelMapper modelMapper = new ModelMapper();

        // ✅ Use STRICT matching to avoid unintended mappings
        modelMapper.getConfiguration()
                .setMatchingStrategy(MatchingStrategies.STRICT);

        // ✅ Skip lazy Hibernate collections that haven't been loaded
        Condition<Object, Object> skipUninitializedLazy = context -> {
            Object source = context.getSource();
            if (source instanceof PersistentCollection<?> pc) {
                return pc.wasInitialized();
            }
            return true;
        };

        modelMapper.getConfiguration()
                .setPropertyCondition(skipUninitializedLazy);

        return modelMapper;
    }
    @Bean
    public RazorpayClient razorpayClient() throws RazorpayException {
        String safeKeyId = sanitize(razorpayKeyId);
        String safeKeySecret = sanitize(razorpayKeySecret);
        if (safeKeyId.isBlank() || safeKeySecret.isBlank()) {
            log.warn("Razorpay keys are missing. Payment APIs will fail until RAZORPAY_KEY_ID and RAZORPAY_KEY_SECRET are set.");
            safeKeyId = "disabled";
            safeKeySecret = "disabled";
        }
        return new RazorpayClient(safeKeyId, safeKeySecret);
    }

    private String sanitize(String value) {
        if (value == null) return "";
        return value.trim().replace("\"", "");
    }

}
