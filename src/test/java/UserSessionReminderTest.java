package bot.model;

import bot.storage.TaskStorage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Модульные тесты для счётчиков и настроек напоминаний в {@link UserSession}.
 */
@DisplayName("UserSession: настройки напоминаний")
class UserSessionReminderTest {

    private UserSession session;

    @BeforeEach
    void setUp() {
        session = new UserSession(new TaskStorage());
    }

    @Test
    @DisplayName("по умолчанию напоминания отключены")
    void defaultOptionIsOff() {
        assertEquals(ReminderOption.OFF, session.getReminderOption());
    }

    @Test
    @DisplayName("setReminderOption сохраняет значение")
    void setReminderOptionStores() {
        session.setReminderOption(ReminderOption.ONE_DAY);
        assertEquals(ReminderOption.ONE_DAY, session.getReminderOption());
    }

    @Test
    @DisplayName("markNotified / isNotified")
    void notifyTracking() {
        assertFalse(session.isNotified(42));
        session.markNotified(42);
        assertTrue(session.isNotified(42));
    }

    @Test
    @DisplayName("unmarkNotified снимает отметку")
    void unmarkNotified() {
        session.markNotified(42);
        session.unmarkNotified(42);
        assertFalse(session.isNotified(42));
    }

    @Test
    @DisplayName("clearNotified сбрасывает все отметки")
    void clearNotified() {
        session.markNotified(1);
        session.markNotified(2);
        session.clearNotified();
        assertFalse(session.isNotified(1));
        assertFalse(session.isNotified(2));
    }

    @Test
    @DisplayName("reset() не сбрасывает настройку и отметки напоминаний")
    void resetKeepsReminderState() {
        session.setReminderOption(ReminderOption.ONE_WEEK);
        session.markNotified(7);
        session.reset();
        assertEquals(ReminderOption.ONE_WEEK, session.getReminderOption());
        assertTrue(session.isNotified(7));
    }
}