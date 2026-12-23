package com.abc.SpringBootSecqurityEx.service;

import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** Idempotently separates the old procurement classification from catalog classification. */
@Component
@Order(1)
public class PartMasterLegacyMigration implements CommandLineRunner {
    private final JdbcTemplate jdbc;

    public PartMasterLegacyMigration(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(String... args) {
        jdbc.update("""
                update part
                   set source_type = category
                 where source_type is null
                   and category_id is null
                   and upper(category) in ('PURCHASED', 'RAW', 'SUBASSEMBLY', 'ASSEMBLY')
                """);
        jdbc.update("""
                update part
                   set legacy_code = part_code
                 where legacy_code is null
                   and (category_id is null or type_id is null)
                """);
    }
}
