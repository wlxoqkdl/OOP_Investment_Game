package investment.ui;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class RankingEntryTest {

    @Test
    void 정상_값과_총자산_0은_허용() {
        assertDoesNotThrow(() -> new RankingEntry("P1", "현영", 0));
    }

    @Test
    void ID_이름_null_공백과_음수_총자산은_거절() {
        assertThrows(NullPointerException.class, () -> new RankingEntry(null, "현영", 1));
        assertThrows(NullPointerException.class, () -> new RankingEntry("P1", null, 1));
        assertThrows(IllegalArgumentException.class, () -> new RankingEntry(" ", "현영", 1));
        assertThrows(IllegalArgumentException.class, () -> new RankingEntry("P1", "", 1));
        assertThrows(IllegalArgumentException.class, () -> new RankingEntry("P1", "현영", -1));
    }
}
