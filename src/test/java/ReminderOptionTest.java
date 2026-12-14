package bot.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Модульные тесты для {@link ReminderOption}.
 */
@DisplayName("ReminderOption")
class ReminderOptionTest {

    @Test
    @DisplayName("OFF не имеет сдвига")
    void offHasNoOffset() {
        assertNull(ReminderOption.OFF.getOffset());
    }

    @Test
    @DisplayName("сдвиги соответствуют ТЗ")
    void offsetsMatchSpec() {
        assertEquals(Duration.ofHours(1), ReminderOption.ONE_HOUR.getOffset());
        assertEquals(Duration.ofDays(1), ReminderOption.ONE_DAY.getOffset());
        assertEquals(Duration.ofDays(7), ReminderOption.ONE_WEEK.getOffset());
    }

    @Test
    @DisplayName("надписи для кнопок")
    void labelsMatchSpec() {
        assertEquals("За час", ReminderOption.ONE_HOUR.label());
        assertEquals("За сутки", ReminderOption.ONE_DAY.label());
        assertEquals("За неделю", ReminderOption.ONE_WEEK.label());
        assertEquals("Отключить", ReminderOption.OFF.label());
    }
}