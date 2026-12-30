package com.example.pictures.config;

import com.example.pictures.picture.Animal;
import java.time.Duration;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Settings for the upstream image sites. See application.properties.
 *
 * @param sources URL template per animal, with {width} and {height} placeholders
 */
@ConfigurationProperties("pictures.upstream")
public record PictureProperties(Map<Animal, String> sources, Duration timeout, int maxImageBytes) {
}
