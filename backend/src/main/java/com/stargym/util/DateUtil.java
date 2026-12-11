package com.stargym.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

/** All business dates use India time, never the server's default zone. */
public final class DateUtil {
    public static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");

    private DateUtil() {}

    public static LocalDate today() { return LocalDate.now(ZONE); }

    public static LocalDateTime now() { return LocalDateTime.now(ZONE); }
}
