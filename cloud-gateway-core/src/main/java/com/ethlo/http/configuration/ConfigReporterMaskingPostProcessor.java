package com.ethlo.http.configuration;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.jetbrains.annotations.NotNull;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

/**
 * Adds the key fragments that spring-config-reporter must mask in the gateway, whatever config locations are used.
 * Route filter arguments can hold credentials (SetRequestHeader=Authorization, Basic ...), and the ClickHouse URL and
 * upstream config URLs can carry them as query parameters. Fragments configured by the user are kept.
 */
public class ConfigReporterMaskingPostProcessor implements EnvironmentPostProcessor, Ordered
{
    static final String PROPERTY = "config-reporter.additional-keys-to-mask";
    static final List<String> KEYS_TO_MASK = List.of("filters", "clickhouse.url", "clickhouse_url", "config-url", "config_url", "configurl");

    @Override
    public void postProcessEnvironment(final ConfigurableEnvironment environment, @NotNull final SpringApplication application)
    {
        final Set<String> keys = new LinkedHashSet<>(Binder.get(environment).bind(PROPERTY, Bindable.listOf(String.class)).orElse(List.of()));
        keys.addAll(KEYS_TO_MASK);
        environment.getPropertySources().addFirst(new MapPropertySource("cloudGatewayConfigReporterMasking", Map.of(PROPERTY, String.join(",", keys))));
    }

    @Override
    public int getOrder()
    {
        // After config data is loaded, so user-configured fragments are seen
        return Ordered.LOWEST_PRECEDENCE;
    }
}
