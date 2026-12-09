package com.ethlo.http;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@ExtendWith(OutputCaptureExtension.class)
class ConfigReportMaskingTest extends BaseTest
{
    private static final String SHORTCUT_SECRET = "cfg-report-shortcut-secret";
    private static final String ARGS_SECRET = "cfg-report-args-secret";

    @DynamicPropertySource
    static void configure(DynamicPropertyRegistry registry)
    {
        registry.add("config-reporter.log.mode", () -> "FULL");
        registry.add("spring.cloud.gateway.server.webflux.routes[0].id", () -> "config-report");
        registry.add("spring.cloud.gateway.server.webflux.routes[0].uri", () -> "http://localhost:9");
        registry.add("spring.cloud.gateway.server.webflux.routes[0].predicates[0]", () -> "Path=/config-report");
        registry.add("spring.cloud.gateway.server.webflux.routes[0].filters[0]", () -> "SetRequestHeader=Authorization, Basic " + SHORTCUT_SECRET);
        registry.add("spring.cloud.gateway.server.webflux.routes[0].filters[1].name", () -> "SetRequestHeader");
        registry.add("spring.cloud.gateway.server.webflux.routes[0].filters[1].args.name", () -> "Authorization");
        registry.add("spring.cloud.gateway.server.webflux.routes[0].filters[1].args.value", () -> "Basic " + ARGS_SECRET);
        configureClickHouseProperties(registry);
        registry.add("http-logging.providers.clickhouse.url", () -> clickHouse().getJdbcUrl() + "?password=" + clickHouse().getPassword());
    }

    @Test
    void secretsInRouteFiltersAndClickHouseUrlAreMaskedInConfigReport(CapturedOutput output)
    {
        assertThat(output.getOut()).contains("Config report:")
                .containsPattern("routes\\[0]\\.filters\\[0]\\s*\\|\\s*\\*{6}")
                .containsPattern("routes\\[0]\\.filters\\[1]\\.args\\.value\\s*\\|\\s*\\*{6}")
                .containsPattern("http-logging\\.providers\\.clickhouse\\.url\\s*\\|\\s*\\*{6}")
                .doesNotContain(SHORTCUT_SECRET, ARGS_SECRET, clickHouse().getPassword());
    }
}
