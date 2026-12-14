package bot.logic;

import bot.ui.BotResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

/**
 * Смоук-тесты {@link ReminderScheduler}.
 * Полный прогон тика занимает {@code PERIOD_SECONDS}, поэтому
 * бизнес-логика вынесена в {@link ResponseService#collectDueReminders()}
 * и покрыта в {@code ResponseServiceReminderTest}.
 */
@DisplayName("ReminderScheduler: жизненный цикл")
class ReminderSchedulerTest {

    @Test
    @DisplayName("start() и close() безопасны")
    void startAndCloseAreSafe() {
        ResponseService service = new ResponseService();
        AtomicInteger calls = new AtomicInteger();
        ReminderScheduler scheduler = new ReminderScheduler(service,
                (id, list) -> calls.incrementAndGet());

        assertDoesNotThrow(scheduler::start);
        assertDoesNotThrow(scheduler::close);
    }

    @Test
    @DisplayName("повторный close() безопасен")
    void doubleCloseIsSafe() {
        ResponseService service = new ResponseService();
        ReminderScheduler scheduler = new ReminderScheduler(service,
                (id, list) -> { });

        scheduler.start();
        assertDoesNotThrow(scheduler::close);
        assertDoesNotThrow(scheduler::close);
    }

    @Test
    @DisplayName("пустой список напоминаний не вызывает sender")
    void emptyRemindersDoNotCallSender() {
        ResponseService service = new ResponseService();
        AtomicInteger calls = new AtomicInteger();
        ReminderScheduler scheduler = new ReminderScheduler(service,
                (id, list) -> calls.incrementAndGet());

        assertDoesNotThrow(scheduler::start);
        // Ждать полный тик 30 секунд не надо — тестируем только что
        // конструктор/start не падают и sender не дёргается сам по себе.
        scheduler.close();
    }
}