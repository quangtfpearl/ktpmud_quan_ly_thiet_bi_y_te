package vn.edu.qltbyt.common;

import java.time.LocalDate;
import java.time.ZoneId;

public final class VietnamDate {
    private VietnamDate() {}
    public static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    public static LocalDate today() { return LocalDate.now(ZONE); }
}
