package org.donorbase.web;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Display helpers used from the templates as {@code ${@fmt.money(...)}}: money always
 * renders with two decimals and a currency symbol, dates are humanised.
 */
@Component("fmt")
public class Formats {

    private static final DecimalFormatSymbols SYMBOLS = DecimalFormatSymbols.getInstance(Locale.US);
    private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("MMM d, uuuu", Locale.US);
    private static final ZoneOffset UTC = ZoneOffset.UTC;

    public String money(BigDecimal amount) {
        BigDecimal value = amount == null ? BigDecimal.ZERO : amount.setScale(2, RoundingMode.HALF_UP);
        return new DecimalFormat("$#,##0.00", SYMBOLS).format(value);
    }

    public String date(LocalDate date) {
        return date == null ? "—" : SHORT_DATE.format(date);
    }

    public String date(Instant instant) {
        return instant == null ? "—" : SHORT_DATE.format(instant.atZone(UTC).toLocalDate());
    }

    public String dateRange(LocalDate from, LocalDate to) {
        if (from == null && to == null) {
            return "No dates set";
        }
        if (from == null) {
            return "Until " + date(to);
        }
        if (to == null) {
            return "From " + date(from);
        }
        return date(from) + " – " + date(to);
    }

    /** "Today", "Yesterday", "12 days ago", then an absolute date — never "-3 days ago". */
    public String relative(LocalDate date) {
        if (date == null) {
            return "—";
        }
        long days = Duration.between(date.atStartOfDay(), LocalDate.now(UTC).atStartOfDay()).toDays();
        if (days == 0) {
            return "Today";
        }
        if (days == 1) {
            return "Yesterday";
        }
        if (days > 1 && days < 30) {
            return days + " days ago";
        }
        return date(date);
    }

    public String relative(Instant instant) {
        if (instant == null) {
            return "—";
        }
        return relative(instant.atZone(UTC).toLocalDate());
    }

}
