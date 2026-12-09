package com.smartdesk.tickets;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.time.Year;
import java.time.ZoneOffset;

@Component
public class ProtocolService {

    private final JdbcTemplate jdbcTemplate;

    public ProtocolService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public String next() {
        Long sequence = jdbcTemplate.queryForObject("select nextval('ticket_protocol_seq')", Long.class);
        int year = Year.now(ZoneOffset.UTC).getValue();
        return "SD-%d-%06d".formatted(year, sequence == null ? 0 : sequence);
    }
}
