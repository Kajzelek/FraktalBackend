package org.example.fraktalbackend.video;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(CloudflareStreamProperties.class)
public class CloudflareStreamConfig {
}
