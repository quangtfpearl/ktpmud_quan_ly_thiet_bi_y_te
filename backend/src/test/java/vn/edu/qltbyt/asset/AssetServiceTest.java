package vn.edu.qltbyt.asset;

import java.time.Instant;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AssetServiceTest {
    @Test
    void transferDateBeginsAtMidnightInVietnam() {
        Instant storedTransferDate = Instant.parse("2026-12-09T00:00:00Z");
        Instant midnightInVietnam = Instant.parse("2026-12-08T17:00:00Z");

        assertThat(AssetService.isBeforeTransferDate(storedTransferDate, midnightInVietnam.minusSeconds(1))).isTrue();
        assertThat(AssetService.isBeforeTransferDate(storedTransferDate, midnightInVietnam)).isFalse();
        assertThat(AssetService.isBeforeTransferDate(storedTransferDate, storedTransferDate)).isFalse();
    }
}
