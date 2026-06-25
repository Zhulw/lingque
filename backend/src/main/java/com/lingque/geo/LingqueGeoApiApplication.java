package com.lingque.geo;

import com.lingque.geo.supplier.MeijieheziProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(MeijieheziProperties.class)
public class LingqueGeoApiApplication {
  public static void main(String[] args) {
    SpringApplication.run(LingqueGeoApiApplication.class, args);
  }
}
