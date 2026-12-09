package com.smartdesk.analytics;

import com.smartdesk.analytics.AnalyticsDtos.AgentPerformance;
import com.smartdesk.analytics.AnalyticsDtos.CategoryCount;
import com.smartdesk.analytics.AnalyticsDtos.MonthlyPoint;
import com.smartdesk.analytics.AnalyticsDtos.Overview;
import com.smartdesk.analytics.AnalyticsDtos.SlaStats;
import com.smartdesk.common.api.ApiException;
import com.smartdesk.users.AuthUser;
import com.smartdesk.users.Role;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class AnalyticsService {

    // cast(:scope as uuid) evita o Postgres não conseguir inferir o tipo de um parâmetro nulo.
    private static final String SCOPE_TICKETS = "(cast(:scope as uuid) is null or assignee_id = cast(:scope as uuid))";

    private final NamedParameterJdbcTemplate jdbc;

    public AnalyticsService(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Overview overview(AuthUser me) {
        MapSqlParameterSource params = params(scope(me));

        String ticketSql = """
                select count(*) as total,
                       count(*) filter (where status in ('ABERTO','EM_ATENDIMENTO','AGUARDANDO_CLIENTE')) as open_count,
                       count(*) filter (where status in ('RESOLVIDO','FECHADO')) as resolved_count,
                       count(*) filter (where status = 'FECHADO') as closed_count,
                       count(*) filter (where status = 'CANCELADO') as cancelled_count,
                       avg(extract(epoch from (resolved_at - created_at)) / 3600) filter (where resolved_at is not null) as avg_hours,
                       count(*) filter (where sla_due_at < now() and status in ('ABERTO','EM_ATENDIMENTO','AGUARDANDO_CLIENTE')) as overdue
                from tickets
                where %s
                """.formatted(SCOPE_TICKETS);

        long[] ai = aiCounts(params);

        return jdbc.queryForObject(ticketSql, params, (rs, rowNum) -> {
            long accepted = ai[0];
            long rejected = ai[1];
            long decided = accepted + rejected;
            return new Overview(
                    rs.getLong("total"),
                    rs.getLong("open_count"),
                    rs.getLong("resolved_count"),
                    rs.getLong("closed_count"),
                    rs.getLong("cancelled_count"),
                    doubleOrNull(rs.getBigDecimal("avg_hours")),
                    rs.getLong("overdue"),
                    decided == 0 ? 0 : Math.round((accepted * 100.0) / decided) / 100.0,
                    accepted,
                    rejected);
        });
    }

    public List<CategoryCount> byCategory(AuthUser me) {
        String sql = """
                select coalesce(c.name, 'Sem categoria') as category, count(*) as total
                from tickets t
                left join categories c on c.id = t.category_id
                where (cast(:scope as uuid) is null or t.assignee_id = cast(:scope as uuid))
                group by 1
                order by 2 desc
                """;
        return jdbc.query(sql, params(scope(me)),
                (rs, rowNum) -> new CategoryCount(rs.getString("category"), rs.getLong("total")));
    }

    public List<AgentPerformance> byAgent(AuthUser me) {
        String sql = """
                select u.id, u.name,
                       count(t.id) as assigned,
                       count(t.id) filter (where t.status in ('RESOLVIDO','FECHADO')) as resolved,
                       avg(extract(epoch from (t.resolved_at - t.created_at)) / 3600) filter (where t.resolved_at is not null) as avg_hours,
                       count(t.id) filter (where t.sla_due_at < now() and t.status in ('ABERTO','EM_ATENDIMENTO','AGUARDANDO_CLIENTE')) as overdue
                from users u
                join tickets t on t.assignee_id = u.id
                where u.role in ('ATENDENTE','ADMIN')
                  and (cast(:scope as uuid) is null or u.id = cast(:scope as uuid))
                group by u.id, u.name
                order by resolved desc, assigned desc
                """;
        return jdbc.query(sql, params(scope(me)), (rs, rowNum) -> new AgentPerformance(
                UUID.fromString(rs.getString("id")),
                rs.getString("name"),
                rs.getLong("assigned"),
                rs.getLong("resolved"),
                doubleOrNull(rs.getBigDecimal("avg_hours")),
                rs.getLong("overdue")));
    }

    public List<MonthlyPoint> monthly(AuthUser me) {
        String sql = """
                with months as (
                    select generate_series(
                        date_trunc('month', now()) - interval '11 months',
                        date_trunc('month', now()),
                        interval '1 month') as m
                )
                select to_char(m, 'YYYY-MM') as month,
                       (select count(*) from tickets t
                         where date_trunc('month', t.created_at) = m
                           and (cast(:scope as uuid) is null or t.assignee_id = cast(:scope as uuid))) as created,
                       (select count(*) from tickets t
                         where t.resolved_at is not null
                           and date_trunc('month', t.resolved_at) = m
                           and (cast(:scope as uuid) is null or t.assignee_id = cast(:scope as uuid))) as resolved
                from months
                order by m
                """;
        return jdbc.query(sql, params(scope(me)), (rs, rowNum) -> new MonthlyPoint(
                rs.getString("month"), rs.getLong("created"), rs.getLong("resolved")));
    }

    public SlaStats sla(AuthUser me) {
        String sql = """
                select
                    count(*) filter (where resolved_at is not null and resolved_at <= sla_due_at) as in_sla,
                    count(*) filter (where resolved_at is not null and resolved_at > sla_due_at) as late,
                    count(*) filter (where sla_due_at < now() and status in ('ABERTO','EM_ATENDIMENTO','AGUARDANDO_CLIENTE')) as open_overdue,
                    count(*) filter (where sla_due_at >= now() and sla_due_at <= now() + interval '24 hours'
                                     and status in ('ABERTO','EM_ATENDIMENTO','AGUARDANDO_CLIENTE')) as at_risk
                from tickets
                where %s
                """.formatted(SCOPE_TICKETS);
        return jdbc.queryForObject(sql, params(scope(me)), (rs, rowNum) -> {
            long inSla = rs.getLong("in_sla");
            long late = rs.getLong("late");
            long total = inSla + late;
            return new SlaStats(total == 0 ? 0 : Math.round((inSla * 100.0) / total) / 100.0,
                    inSla, late, rs.getLong("open_overdue"), rs.getLong("at_risk"));
        });
    }

    private long[] aiCounts(MapSqlParameterSource params) {
        String sql = """
                select count(*) filter (where s.status = 'ACEITA') as accepted,
                       count(*) filter (where s.status = 'REJEITADA') as rejected
                from ai_suggestions s
                join tickets t on t.id = s.ticket_id
                where (cast(:scope as uuid) is null or t.assignee_id = cast(:scope as uuid))
                """;
        return jdbc.queryForObject(sql, params, (rs, rowNum) ->
                new long[]{rs.getLong("accepted"), rs.getLong("rejected")});
    }

    private UUID scope(AuthUser me) {
        if (me.isAdmin()) {
            return null;
        }
        if (me.role() == Role.ATENDENTE) {
            return me.id();
        }
        throw ApiException.forbidden("Indicadores restritos à equipe de atendimento");
    }

    private Double doubleOrNull(java.math.BigDecimal value) {
        return value == null ? null : value.doubleValue();
    }

    private MapSqlParameterSource params(UUID scope) {
        return new MapSqlParameterSource("scope", scope);
    }
}
