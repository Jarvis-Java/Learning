package com.amit.aiassistant.feedback;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class FeedbackAnalyticsService {
    static final int MINIMUM_DAILY_COHORT = 5;
    private static final long MAX_RANGE_DAYS = 90;
    private final JdbcTemplate jdbc;

    public FeedbackAnalyticsService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<FeedbackAnalyticsDay> daily(LocalDate from, LocalDate to) {
        validateRange(from, to);
        return jdbc.query("""
                SELECT (created_at AT TIME ZONE 'UTC')::date AS day,
                       COUNT(*) AS responses,
                       AVG(rating)::double precision AS average_rating,
                       COUNT(*) FILTER (WHERE rating >= 4) AS positive_responses,
                       COUNT(*) FILTER (WHERE rating <= 2) AS negative_responses
                FROM assistant_feedback
                WHERE created_at >= ? AND created_at < ?
                GROUP BY (created_at AT TIME ZONE 'UTC')::date
                HAVING COUNT(*) >= ?
                ORDER BY day
                """, (rs, row) -> {
            long responses = rs.getLong("responses");
            long positive = rs.getLong("positive_responses");
            return new FeedbackAnalyticsDay(rs.getDate("day").toLocalDate(), responses,
                    rs.getDouble("average_rating"), positive,
                    rs.getLong("negative_responses"), (double) positive / responses);
        }, Timestamp.from(from.atStartOfDay(ZoneOffset.UTC).toInstant()),
                Timestamp.from(to.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant()),
                MINIMUM_DAILY_COHORT);
    }

    public List<FeedbackAnalyticsWeek> weekly(LocalDate from, LocalDate to) {
        validateRange(from, to);
        return jdbc.query("""
                SELECT date_trunc('week', created_at AT TIME ZONE 'UTC')::date AS week_start,
                       COUNT(*) AS responses,
                       AVG(rating)::double precision AS average_rating,
                       COUNT(*) FILTER (WHERE rating >= 4) AS positive_responses,
                       COUNT(*) FILTER (WHERE rating <= 2) AS negative_responses
                FROM assistant_feedback
                WHERE created_at >= ? AND created_at < ?
                GROUP BY date_trunc('week', created_at AT TIME ZONE 'UTC')
                HAVING COUNT(*) >= ?
                ORDER BY week_start
                """, (rs, row) -> {
            long responses = rs.getLong("responses");
            long positive = rs.getLong("positive_responses");
            return new FeedbackAnalyticsWeek(rs.getDate("week_start").toLocalDate(), responses,
                    rs.getDouble("average_rating"), positive,
                    rs.getLong("negative_responses"), (double) positive / responses);
        }, Timestamp.from(from.atStartOfDay(ZoneOffset.UTC).toInstant()),
                Timestamp.from(to.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant()),
                MINIMUM_DAILY_COHORT);
    }

    static boolean isCohortVisible(long responses) {
        return responses >= MINIMUM_DAILY_COHORT;
    }

    static void validateRange(LocalDate from, LocalDate to) {
        if (from == null || to == null || to.isBefore(from)
                || ChronoUnit.DAYS.between(from, to) >= MAX_RANGE_DAYS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "from/to are required; to must be on or after from and range must not exceed 90 days");
        }
    }
}
