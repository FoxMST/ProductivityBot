package bot.logic;

import bot.logic.Messages;
import bot.model.ButtonAction;
import bot.model.ReminderOption;
import bot.model.State;
import bot.model.UserSession;
import bot.ui.BotResponse;
import bot.ui.ResponseButton;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Сквозные тесты для сценария напоминаний:
 * настройка через {@code /reminding}, сбор сработавших напоминаний,
 * кнопки {@code REMINDER_DONE}/{@code REMINDER_SHOW}.
 *
 * Время зафиксировано на 09.12.2026 14:00 Europe/Moscow,
 * чтобы детерминированно проверять окно срабатывания.
 */
@DisplayName("Напоминания: сквозные сценарии")
class ResponseServiceReminderTest {

    /** Зона для фиксированных часов. */
    private static final ZoneId ZONE = ZoneId.of("Europe/Moscow");

    /** «Сейчас» для всех тестов. */
    private static final LocalDateTime NOW =
            LocalDateTime.of(2026, 12, 9, 14, 0);

    /** Часы, возвращающие NOW. */
    private static final Clock FIXED =
            Clock.fixed(NOW.atZone(ZONE).toInstant(), ZONE);

    private ResponseService service;

    @BeforeEach
    void setUp() {
        service = new ResponseService(FIXED);
    }

    /* ==================== /reminding ==================== */

    @Nested
    @DisplayName("команда /reminding")
    class RemindingFlow {

        @Test
        @DisplayName("показывает кнопки настройки и текст-приглашение")
        void showsChoiceButtons() {
            List<BotResponse> responses = service.handleMessage(1L, "/reminding");

            assertEquals(1, responses.size());
            BotResponse response = responses.get(0);
            assertEquals(Messages.ASK_REMINDING, response.getText());

            List<List<ResponseButton>> keyboard = response.getKeyboard();
            assertEquals(2, keyboard.size());
            assertEquals(3, keyboard.get(0).size());
            assertEquals(2, keyboard.get(1).size());

            assertEquals(ButtonAction.REMIND_1_HOUR.id(),
                    keyboard.get(0).get(0).getActionId());
            assertEquals(ButtonAction.REMIND_1_DAY.id(),
                    keyboard.get(0).get(1).getActionId());
            assertEquals(ButtonAction.REMIND_1_WEEK.id(),
                    keyboard.get(0).get(2).getActionId());
            assertEquals(ButtonAction.REMIND_OFF.id(),
                    keyboard.get(1).get(0).getActionId());
            assertEquals(ButtonAction.CANCEL.id(),
                    keyboard.get(1).get(1).getActionId());
        }

        @Test
        @DisplayName("текстовый ввод вместо кнопки — подсказка")
        void textInputReturnsHint() {
            service.handleMessage(1L, "/reminding");
            List<BotResponse> responses = service.handleMessage(1L, "не кнопка");

            assertEquals(Messages.CHOOSE_REMINDING, responses.get(0).getText());
        }

        @Test
        @DisplayName("❌ Отмена сбрасывает состояние")
        void cancelResetsState() {
            service.handleMessage(1L, "/reminding");
            List<BotResponse> responses =
                    service.handleAction(1L, ButtonAction.CANCEL.id());

            assertEquals(Messages.CANCELLED, responses.get(0).getText());
        }

        @ParameterizedTest(name = "{0} → {1}")
        @CsvSource({
                "REMIND_1_HOUR,  ✅ Напоминания настроены. Уведомление придет за 1 час до наступления дедлайна задач.",
                "REMIND_1_DAY,   ✅ Напоминания настроены. Уведомление придет за 1 сутки до наступления дедлайна задач.",
                "REMIND_1_WEEK,  ✅ Напоминания настроены. Уведомление придет за 1 неделю до наступления дедлайна задач.",
                "REMIND_OFF,     🔕 Напоминания отключены."
        })
        @DisplayName("каждая опция даёт подтверждение")
        void eachOptionShowsConfirmation(ButtonAction action, String expected) {
            service.handleMessage(1L, "/reminding");
            List<BotResponse> responses = service.handleAction(1L, action.id());

            assertEquals(expected, responses.get(0).getText());
        }

        @Test
        @DisplayName("кнопка напоминания вне сценария — STALE")
        void remindButtonOutsideStateIsStale() {
            List<BotResponse> responses =
                    service.handleAction(1L, ButtonAction.REMIND_1_HOUR.id());

            assertEquals(Messages.STALE, responses.get(0).getText());
        }
    }

    /* ==================== collectDueReminders ==================== */

    @Nested
    @DisplayName("collectDueReminders")
    class Collection {

        @Test
        @DisplayName("срабатывает за час до дедлайна")
        void firesOneHourBefore() {
            long chatId = 1L;
            setReminding(chatId, ButtonAction.REMIND_1_HOUR);
            addTaskWithDeadline(chatId, "Купить хлеб",
                    "09.12.2026", "09.12.2026 15:00");

            Map<Long, List<BotResponse>> due = service.collectDueReminders();

            assertTrue(due.containsKey(chatId));
            BotResponse reminder = due.get(chatId).get(0);
            assertTrue(reminder.getText().contains("⏰ Напоминание о задаче!"));
            assertTrue(reminder.getText().contains("Купить хлеб"));
            assertTrue(reminder.getText().contains("09.12.2026 15:00"));
            assertTrue(reminder.getText().contains("1 час"));
        }

        @Test
        @DisplayName("срабатывает за сутки (срок уже наступил)")
        void firesOneDayBefore() {
            long chatId = 1L;
            setReminding(chatId, ButtonAction.REMIND_1_DAY);
            addTaskWithDeadline(chatId, "test",
                    "09.12.2026", "09.12.2026 15:00");

            assertFalse(service.collectDueReminders().isEmpty());
        }

        @Test
        @DisplayName("срабатывает за неделю (срок уже наступил)")
        void firesOneWeekBefore() {
            long chatId = 1L;
            setReminding(chatId, ButtonAction.REMIND_1_WEEK);
            addTaskWithDeadline(chatId, "test",
                    "09.12.2026", "09.12.2026 15:00");

            assertFalse(service.collectDueReminders().isEmpty());
        }

        @Test
        @DisplayName("не срабатывает, если окно ещё не наступило")
        void doesNotFireBeforeWindow() {
            long chatId = 1L;
            setReminding(chatId, ButtonAction.REMIND_1_HOUR);
            // remindAt = 15:30, NOW = 14:00 → не сработает
            addTaskWithDeadline(chatId, "test",
                    "09.12.2026", "09.12.2026 16:30");

            assertTrue(service.collectDueReminders().isEmpty());
        }

        @Test
        @DisplayName("не срабатывает при OFF")
        void doesNotFireWhenOff() {
            long chatId = 1L;
            setReminding(chatId, ButtonAction.REMIND_1_HOUR);
            setReminding(chatId, ButtonAction.REMIND_OFF);
            addTaskWithDeadline(chatId, "test",
                    "09.12.2026", "09.12.2026 15:00");

            assertTrue(service.collectDueReminders().isEmpty());
        }

        @Test
        @DisplayName("не срабатывает без дедлайна")
        void doesNotFireWithoutDeadline() {
            long chatId = 1L;
            setReminding(chatId, ButtonAction.REMIND_1_HOUR);
            addTaskWithoutDeadline(chatId, "test", "09.12.2026");

            assertTrue(service.collectDueReminders().isEmpty());
        }

        @Test
        @DisplayName("не срабатывает по выполненной задаче")
        void doesNotFireForCompletedTask() {
            long chatId = 1L;
            setReminding(chatId, ButtonAction.REMIND_1_HOUR);
            addTaskWithDeadline(chatId, "test",
                    "09.12.2026", "09.12.2026 15:00");

            service.handleAction(chatId, "REMINDER_DONE:1");

            assertTrue(service.collectDueReminders().isEmpty());
        }

        @Test
        @DisplayName("не повторяется по той же задаче")
        void doesNotRepeat() {
            long chatId = 1L;
            setReminding(chatId, ButtonAction.REMIND_1_HOUR);
            addTaskWithDeadline(chatId, "test",
                    "09.12.2026", "09.12.2026 15:00");

            assertFalse(service.collectDueReminders().isEmpty());
            assertTrue(service.collectDueReminders().isEmpty());
        }

        @Test
        @DisplayName("срабатывает заново после смены опции")
        void firesAgainAfterOptionChange() {
            long chatId = 1L;
            setReminding(chatId, ButtonAction.REMIND_1_HOUR);
            addTaskWithDeadline(chatId, "test",
                    "09.12.2026", "09.12.2026 15:00");
            assertFalse(service.collectDueReminders().isEmpty());

            setReminding(chatId, ButtonAction.REMIND_1_DAY);

            assertFalse(service.collectDueReminders().isEmpty());
        }

        @Test
        @DisplayName("❌ Отмена не сбрасывает уже сохранённую настройку")
        void cancelKeepsOption() {
            long chatId = 1L;
            setReminding(chatId, ButtonAction.REMIND_1_HOUR);

            service.handleMessage(chatId, "/reminding");
            service.handleAction(chatId, ButtonAction.CANCEL.id());
            addTaskWithDeadline(chatId, "test",
                    "09.12.2026", "09.12.2026 15:00");

            assertFalse(service.collectDueReminders().isEmpty());
        }
    }

    /* ==================== кнопки в напоминании ==================== */

    @Nested
    @DisplayName("кнопки в напоминании")
    class ActionButtons {

        @Test
        @DisplayName("REMINDER_DONE помечает задачу выполненной")
        void doneButtonMarksTaskDone() {
            long chatId = 1L;
            setReminding(chatId, ButtonAction.REMIND_1_HOUR);
            addTaskWithDeadline(chatId, "Купить хлеб",
                    "09.12.2026", "09.12.2026 15:00");

            List<BotResponse> responses =
                    service.handleAction(chatId, "REMINDER_DONE:1");

            assertEquals(1, responses.size());
            assertTrue(responses.get(0).getText().contains("выполненной"));
            // повторных напоминаний нет
            assertTrue(service.collectDueReminders().isEmpty());
        }

        @Test
        @DisplayName("REMINDER_SHOW возвращает карточку задачи")
        void showButtonReturnsCard() {
            long chatId = 1L;
            setReminding(chatId, ButtonAction.REMIND_1_HOUR);
            addTaskWithDeadline(chatId, "Купить хлеб",
                    "09.12.2026", "09.12.2026 15:00");

            List<BotResponse> responses =
                    service.handleAction(chatId, "REMINDER_SHOW:1");

            BotResponse card = responses.get(0);
            assertTrue(card.getText().contains("Купить хлеб"));
            assertTrue(card.getText().contains("09.12.2026 15:00"));
            assertTrue(card.getText().contains("не выполнено"));
            assertFalse(card.getKeyboard().isEmpty());
            assertEquals("REMINDER_DONE:1",
                    card.getKeyboard().get(0).get(0).getActionId());
        }

        @Test
        @DisplayName("REMINDER_SHOW по выполненной задаче без кнопки «Выполнено»")
        void showButtonOnDoneTaskHasNoDoneButton() {
            long chatId = 1L;
            setReminding(chatId, ButtonAction.REMIND_1_HOUR);
            addTaskWithDeadline(chatId, "test",
                    "09.12.2026", "09.12.2026 15:00");
            service.handleAction(chatId, "REMINDER_DONE:1");

            List<BotResponse> responses =
                    service.handleAction(chatId, "REMINDER_SHOW:1");

            BotResponse card = responses.get(0);
            assertTrue(card.getText().contains("выполнено"));
            assertTrue(card.getKeyboard().isEmpty());
        }

        @Test
        @DisplayName("REMINDER_DONE по несуществующей задаче — NOT_FOUND")
        void doneUnknownIdReturnsNotFound() {
            List<BotResponse> responses =
                    service.handleAction(1L, "REMINDER_DONE:999");

            assertEquals(Messages.NOT_FOUND, responses.get(0).getText());
        }

        @Test
        @DisplayName("REMINDER_SHOW по несуществующей задаче — NOT_FOUND")
        void showUnknownIdReturnsNotFound() {
            List<BotResponse> responses =
                    service.handleAction(1L, "REMINDER_SHOW:999");

            assertEquals(Messages.NOT_FOUND, responses.get(0).getText());
        }

        @Test
        @DisplayName("некорректный id в action — STALE")
        void malformedIdReturnsStale() {
            List<BotResponse> responses =
                    service.handleAction(1L, "REMINDER_DONE:abc");

            assertEquals(Messages.STALE, responses.get(0).getText());
        }
    }

    /* ==================== помощники ==================== */

    /**
     * Включает /reminding и нажимает кнопку.
     */
    private void setReminding(long chatId, ButtonAction action) {
        service.handleMessage(chatId, "/reminding");
        service.handleAction(chatId, action.id());
    }

    /**
     * Проводит пользователя по всему сценарию /add_task и добавляет
     * задачу с дедлайном.
     *
     * @param chatId      ID чата
     * @param text        текст задачи
     * @param date        дата задачи в формате ДД.ММ.ГГГГ
     * @param deadlineStr дедлайн целиком (ДД.ММ.ГГГГ ЧЧ:ММ)
     */
    private void addTaskWithDeadline(long chatId, String text,
                                     String date, String deadlineStr) {
        service.handleMessage(chatId, "/add_task");
        service.handleMessage(chatId, text);
        service.handleMessage(chatId, date);
        service.handleAction(chatId, ButtonAction.NO.id());   // без времени начала
        service.handleAction(chatId, ButtonAction.YES.id());  // добавить дедлайн
        service.handleMessage(chatId, deadlineStr);
    }

    /**
     * Добавляет задачу без дедлайна.
     */
    private void addTaskWithoutDeadline(long chatId, String text, String date) {
        service.handleMessage(chatId, "/add_task");
        service.handleMessage(chatId, text);
        service.handleMessage(chatId, date);
        service.handleAction(chatId, ButtonAction.NO.id());   // без времени начала
        service.handleAction(chatId, ButtonAction.NO.id());   // без дедлайна
    }
}