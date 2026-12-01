package vn.edu.iuh.nhom01_www.cancelrequest.config;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StreamUtils;

import java.nio.charset.StandardCharsets;

/** Runs after Hibernate schema setup, like the existing application's startup migrations. */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
@RequiredArgsConstructor
public class CancelRequestSchemaMigration implements CommandLineRunner {
    private final JdbcTemplate jdbcTemplate;

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        try (var stream = new ClassPathResource("db/cancel-request-workflow.sql").getInputStream()) {
            jdbcTemplate.execute(StreamUtils.copyToString(stream, StandardCharsets.UTF_8));
        }
    }
}
