package com.palashvishwas.games.spring_bluff.platform.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(CorsOriginsProperties.class)
public class PlatformConfig {
}
