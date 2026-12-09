package com.ethlo.http;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;

@ExtendWith(OutputCaptureExtension.class)
@TestPropertySource(properties = {
        "config-reporter.additional-keys-to-mask=custom-fragment",
        "my.custom-fragment=" + ConfigReportMaskingTest.CUSTOM_SECRET,
        "upstream.services[0].name=config-report",
        "upstream.services[0].config-url=http://localhost:9/config.yaml?access_token=" + ConfigReportMaskingTest.UPSTREAM_SECRET})
class ConfigReportMaskingTest extends BaseTest
{
    private static final String SHORTCUT_SECRET = "cfg-report-shortcut-secret";
    private static final String ARGS_SECRET = "cfg-report-args-secret";
    static final String CUSTOM_SECRET = "cfg-report-custom-secret";
    static final String UPSTREAM_SECRET = "cfg-report-upstream-secret";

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
                .containsPattern("upstream\\.services\\[0]\\.config-url\\s*\\|\\s*\\*{6}")
                .containsPattern("my\\.custom-fragment\\s*\\|\\s*\\*{6}")
                .doesNotContain(SHORTCUT_SECRET, ARGS_SECRET, CUSTOM_SECRET, clickHouse().getPassword());
    }
}
