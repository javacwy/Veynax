package com.abc.SpringBootSecqurityEx.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Backfills the additive optimistic-lock column for pre-existing part rows. */
@Component
public class PartVersionBackfill implements ApplicationRunner {
    private final JdbcTemplate jdbcTemplate;

    public PartVersionBackfill(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        jdbcTemplate.execute("alter table part add column if not exists version bigint");
        jdbcTemplate.update("update part set version = 0 where version is null");
    }
}
