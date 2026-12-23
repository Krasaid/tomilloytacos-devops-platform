package com.tomilloytacos.api;

import com.tomilloytacos.api.config.AppProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(AppProperties.class)
public class TomilloytacosApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(TomilloytacosApiApplication.class, args);
    }
}
