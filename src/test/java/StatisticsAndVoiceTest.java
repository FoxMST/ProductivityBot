//package bot.logic;

import bot.model.ButtonAction;
import bot.logic.Messages;
import bot.logic.ResponseService;
import bot.ui.BotResponse;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

/**
 * Тесты статистики и голосового ввода.
 */
class StatisticsAndVoiceTest {

    /**
     * Идентификатор чата.
     */
    private static final long CHAT = 1L;

    /**
     * Тестируемый сервис с часами 10.12.2026 10:00.
     */
    private ResponseService bot;

    /**
     * Создает сервис с фиксированными часами.
     */
    @BeforeEach
    void setUp() {
        bot = new ResponseService(Clock.fixed(
                Instant.parse("2026-12-10T10:00:00Z"), ZoneOffset.UTC));
    }

    /**
     * Проверяет подсчет выполненных и просроченных задач.
     */
    @Test
    void shouldShowStatisticsForToday() {
        addTask("Первая", null);
        addTask("Вторая", "09.12.2026");
        say("/mark_as_done");
        press(ButtonAction.MARK_DONE);
        say("1");

        say("/stat");
        String expected = """
                📊 Статистика задач за 10.12.2026-10.12.2026:
                💬 Всего задач было: 2
                ✅ Выполнено: 1
                ⭕ Не выполнено: 1
                ⚠️ Просрочено: 1
                🏹 Процент выполнения: 50%.
                📌 Первый самый продуктивный день: 10.12.2026 (1 задач).""";

        Assertions.assertEquals(expected, press(ButtonAction.STAT_TODAY));
    }

    /**
     * Проверяет произвольный период: ошибки ввода и пустой результат.
     */
    @Test
    void shouldValidateCustomPeriod() {
        say("/stat");
        press(ButtonAction.STAT_CUSTOM_PERIOD);

        Assertions.assertEquals(Messages.BAD_STAT_DATE, say("abc"));
        Assertions.assertEquals(Messages.BAD_STAT_RANGE,
                say("2.12.2026-1.12.2026"));
        Assertions.assertEquals(
                "📊 Статистика задач за 01.12.2026-02.12.2026: "
                        + "статистика отсутствует.",
                say("1.12.2026-2.12.2026"));
    }

    /**
     * Проверяет перезапись и подтверждение распознанного текста.
     */
    @Test
    void shouldAddTaskByVoice() {
        say("/add_task");
        Assertions.assertEquals(Messages.ASK_VOICE,
                press(ButtonAction.RECORD_VOICE));
        Assertions.assertEquals(
                String.format(Messages.VOICE_CONFIRM, "Купить хлеб"),
                join(bot.handleVoiceText(CHAT, " Купить хлеб ")));
        Assertions.assertEquals(Messages.ASK_VOICE, press(ButtonAction.NO));
        bot.handleVoiceText(CHAT, "Купить молоко");
        Assertions.assertEquals(Messages.ASK_DATE, press(ButtonAction.YES));
    }

    /**
     * Проверяет пустую речь, ошибку и голосовое не вовремя.
     */
    @Test
    void shouldHandleVoiceProblems() {
        Assertions.assertEquals(Messages.VOICE_NOT_EXPECTED,
                join(bot.handleVoiceText(CHAT, "текст")));
        say("/add_task");
        Assertions.assertEquals(Messages.VOICE_NO_SPEECH,
                join(bot.handleVoiceText(CHAT, " ")));
        Assertions.assertEquals(
                "❌ Сбой. Отправьте голосовое сообщение еще раз:",
                join(bot.handleVoiceError(CHAT, "Сбой.")));
    }

    private void addTask(String text, String deadline) {
        say("/add_task");
        say(text);
        say("10.12.2026");
        press(ButtonAction.NO);
        if (deadline == null) {
            press(ButtonAction.NO);
            return;
        }
        press(ButtonAction.YES);
        say(deadline);
    }

    private String say(String text) {
        return join(bot.handleMessage(CHAT, text));
    }

    private String press(ButtonAction action) {
        return join(bot.handleAction(CHAT, action.id()));
    }

    private String join(List<BotResponse> responses) {
        return responses.get(0).getText();
    }
}
