package com.lingque.geo;

import com.lingque.geo.subscription.config.PaymentProperties;
import com.lingque.geo.supplier.MeijieheziProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@EnableConfigurationProperties({MeijieheziProperties.class, PaymentProperties.class})
@EnableScheduling
public class LingqueGeoApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(LingqueGeoApiApplication.class, args);
    }
}
