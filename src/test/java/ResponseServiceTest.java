package bot.logic;

import bot.model.ButtonAction;
import bot.ui.BotResponse;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.stream.Collectors;

class ResponseServiceTest {

    private static final long CHAT_ID = 1L;
    private static final long OTHER_CHAT_ID = 2L;
    private static final String HEADER_DAY1 = String.format(
            Messages.LIST_HEADER, "10.12.2026");

    private ResponseService bot;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(
                Instant.parse("2026-12-10T10:00:00Z"), ZoneOffset.UTC);
        bot = new ResponseService(clock);
    }

    private String say(String text) {
        return join(bot.handleMessage(CHAT_ID, text));
    }

    private String press(ButtonAction action) {
        return join(bot.handleAction(CHAT_ID, action.id()));
    }

    private String join(List<BotResponse> responses) {
        return responses.stream()
                .map(BotResponse::getText)
                .collect(Collectors.joining("\n"));
    }

    private void addDefaultTask() {
        say("/add_task");
        say("Купить хлеб");
        say("10.12.2026");
        press(ButtonAction.NO);
        press(ButtonAction.NO);
    }

    @Test
    void unknownTextShouldReturnHelpHint() {
        Assertions.assertEquals(Messages.UNKNOWN, say("привет"));
    }

    @Test
    void usersDoNotShareTasks() {
        addDefaultTask();

        bot.handleMessage(OTHER_CHAT_ID, "/show_tasklist");
        String todayForOther = join(
                bot.handleAction(OTHER_CHAT_ID, ButtonAction.TODAY.id()));

        Assertions.assertTrue(
                todayForOther.contains("задач нет"),
                "Пользователь " + OTHER_CHAT_ID
                        + " не должен видеть задачи пользователя " + CHAT_ID);
    }

    @Test
    void shouldAddTaskAndShowIt() {
        addDefaultTask();
        say("/show_tasklist");
        Assertions.assertEquals(
                HEADER_DAY1 + "\n1. Купить хлеб - 1 - 10.12.2026 - ⭕",
                press(ButtonAction.TODAY));
    }

    @Test
    void shouldReportEmptyDay() {
        say("/show_tasklist");
        Assertions.assertEquals(
                "📋 На 11.12.2026 задач нет.",
                press(ButtonAction.TOMORROW));
    }

    @Test
    void shouldAskDateAgainOnWrongFormat() {
        say("/show_tasklist");
        Assertions.assertEquals("Введите дату (ДД.ММ.ГГГГ)",
                press(ButtonAction.CUSTOM_DATE));
        Assertions.assertEquals(Messages.BAD_DATE, say("10.12.26"));
        Assertions.assertEquals(Messages.BAD_DATE, say("31.02.2026"));
        Assertions.assertEquals(
                "📋 На 10.12.2026 задач нет.",
                say("10.12.2026"));
    }

    @Test
    void shouldDeleteByIdWithConfirmation() {
        addDefaultTask();
        say("/delete_task");
        Assertions.assertEquals("Удалить задачу «Купить хлеб» ?", say("1"));
        Assertions.assertEquals(Messages.TASK_DELETED,
                press(ButtonAction.DELETE_CONFIRM));
        say("/show_tasklist");
        Assertions.assertEquals(
                "📋 На 10.12.2026 задач нет.",
                press(ButtonAction.TODAY));
    }

    @Test
    void shouldNotDeleteWhenCancelled() {
        addDefaultTask();
        say("/delete_task");
        say("1");
        Assertions.assertEquals(Messages.CANCELLED,
                press(ButtonAction.CANCEL));
        say("/show_tasklist");
        Assertions.assertEquals(
                HEADER_DAY1 + "\n1. Купить хлеб - 1 - 10.12.2026 - ⭕",
                press(ButtonAction.TODAY));
    }

    @Test
    void shouldReportUnknownId() {
        say("/delete_task");
        Assertions.assertEquals(
                "❌ Задача с ID 999 не найдена. "
                        + "Введите другой ID или выберите день:",
                say("999"));
    }

    @Test
    void shouldAddTaskWithTimeAndDeadline() {
        say("/add_task");
        say("Сделать дз");
        say("10.12.2026");
        press(ButtonAction.YES);
        say("18:30");
        press(ButtonAction.YES);
        Assertions.assertEquals(Messages.TASK_ADDED,
                say("12.12.2026 20:00"));
        say("/show_tasklist");
        String expected = HEADER_DAY1
                + "\n1. Сделать дз - 1 - 10.12.2026 18:30"
                + " → дедлайн 12.12.2026 20:00 - ⭕";
        Assertions.assertEquals(expected, press(ButtonAction.TODAY));
    }

    @Test
    void shouldMarkTaskAsDoneFromList() {
        addDefaultTask();
        say("/show_tasklist");
        press(ButtonAction.TODAY);
        Assertions.assertEquals(
                "Выберите номер/номера задач в списке, "
                        + "которые необходимо пометить выполненными. "
                        + "Если задач несколько, введите номера через пробел.",
                press(ButtonAction.MARK_DONE));
        Assertions.assertEquals(
                "✅ Задачи помечены как выполненные (1 шт.)",
                say("1"));
        say("/show_tasklist");
        Assertions.assertEquals(
                HEADER_DAY1 + "\n1. Купить хлеб - 1 - 10.12.2026 - ✅",
                press(ButtonAction.TODAY));
    }
}