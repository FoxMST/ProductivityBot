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

/**
 * Набор проверок для сервиса обработки сообщений.
 */
class ResponseServiceTest {

    /**
     * ID основного пользователя.
     */
    private static final long CHAT_ID = 1L;

    /**
     * ID второго пользователя.
     */
    private static final long OTHER_CHAT_ID = 2L;

    /**
     * Заголовок списка за 10.12.2026.
     */
    private final String headerDay1 = String.format(
            Messages.LIST_HEADER, "10.12.2026");

    /**
     * Тестируемый сервис.
     */
    private ResponseService bot;

    /**
     * Настраивает сервис с фиксированным временем перед каждой проверкой.
     */
    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(
                Instant.parse("2026-12-10T10:00:00Z"), ZoneOffset.UTC);
        bot = new ResponseService(clock);
    }

    /**
     * Отправляет текстовое сообщение от основного пользователя.
     *
     * @param text текст сообщения
     * @return ответ сервиса
     */
    private String say(String text) {

        return join(bot.handleMessage(CHAT_ID, text));
    }

    /**
     * Выполняет нажатие кнопки от основного пользователя.
     *
     * @param action действие кнопки
     * @return ответ сервиса
     */
    private String press(ButtonAction action) {

        return join(bot.handleAction(CHAT_ID, action.id()));
    }

    /**
     * Объединяет текст нескольких ответов в одну строку.
     *
     * @param responses список ответов
     * @return объединенный текст
     */
    private String join(List<BotResponse> responses) {
        return responses.stream()
                .map(BotResponse::getText)
                .collect(Collectors.joining("\n"));
    }

    /**
     * Добавляет задачу с настройками по умолчанию через сценарий.
     */
    private void addDefaultTask() {
        say("/add_task");
        say("Купить хлеб");
        say("10.12.2026");
        press(ButtonAction.NO);
        press(ButtonAction.NO);
    }

    /**
     * Проверяет выдачу подсказки на неизвестную команду.
     */
    @Test
    void unknownTextShouldReturnHelpHint() {

        Assertions.assertEquals(Messages.UNKNOWN, say("привет"));
    }

    /**
     * Проверяет, что пользователи не видят задачи друг друга.
     */
    @Test
    void usersDoNotShareTasks() {
        addDefaultTask();

        bot.handleMessage(OTHER_CHAT_ID, "/show_tasklist");
        String todayForOther = join(
                bot.handleAction(OTHER_CHAT_ID, ButtonAction.TODAY.id()));

        Assertions.assertEquals(
                "📋 На 10.12.2026 задач нет.",
                todayForOther,
                "Пользователь " + OTHER_CHAT_ID
                        + " не должен видеть задачи пользователя " + CHAT_ID);
    }

    /**
     * Проверяет добавление задачи и ее отображение в списке.
     */
    @Test
    void shouldAddTaskAndShowIt() {
        addDefaultTask();
        say("/show_tasklist");
        Assertions.assertEquals(
                headerDay1 + "\n1. Купить хлеб - 1 - 10.12.2026 - ⭕",
                press(ButtonAction.TODAY));
    }

    /**
     * Проверяет сообщение об отсутствии задач за выбранный день.
     */
    @Test
    void shouldReportEmptyDay() {
        say("/show_tasklist");
        Assertions.assertEquals(
                "📋 На 11.12.2026 задач нет.",
                press(ButtonAction.TOMORROW));
    }

    /**
     * Проверяет повторный запрос даты при неверном формате.
     */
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

    /**
     * Проверяет фактическое удаление задачи по ID.
     */
    @Test
    void shouldDeleteByIdWithConfirmation() {
        addDefaultTask();

        say("/show_tasklist");
        Assertions.assertEquals(
                headerDay1 + "\n1. Купить хлеб - 1 - 10.12.2026 - ⭕",
                press(ButtonAction.TODAY));

        say("/delete_task");
        say("1");
        press(ButtonAction.DELETE_CONFIRM);

        say("/show_tasklist");
        Assertions.assertEquals(
                "📋 На 10.12.2026 задач нет.",
                press(ButtonAction.TODAY));
    }

    /**
     * Проверяет отмену удаления задачи.
     */
    @Test
    void shouldNotDeleteWhenCancelled() {
        addDefaultTask();
        say("/delete_task");
        say("1");
        Assertions.assertEquals(Messages.CANCELLED,
                press(ButtonAction.CANCEL));
        say("/show_tasklist");
        Assertions.assertEquals(
                headerDay1 + "\n1. Купить хлеб - 1 - 10.12.2026 - ⭕",
                press(ButtonAction.TODAY));
    }

    /**
     * Проверяет сообщение о несуществующем номере задачи.
     */
    @Test
    void shouldReportUnknownId() {
        say("/delete_task");
        Assertions.assertEquals(
                "❌ Задача с ID 999 не найдена. "
                        + "Введите другой ID или выберите день:",
                say("999"));
    }

    /**
     * Проверяет добавление задачи со временем и дедлайном.
     */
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
        String expected = headerDay1
                + "\n1. Сделать дз - 1 - 10.12.2026 18:30"
                + " → дедлайн 12.12.2026 20:00 - ⭕";
        Assertions.assertEquals(expected, press(ButtonAction.TODAY));
    }

    /**
     * Проверяет отметку задачи выполненной из списка.
     */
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
                headerDay1 + "\n1. Купить хлеб - 1 - 10.12.2026 - ✅",
                press(ButtonAction.TODAY));
    }

    /**
     * Проверяет, что перенос задачи на другую дату убирает ее из старого дня.
     */
    @Test
    void shouldMoveTaskToAnotherDate() {
        addDefaultTask();
        say("/edit_task");
        say("1");
        press(ButtonAction.EDIT_DATETIME);
        Assertions.assertEquals(Messages.TASK_UPDATED, say("11.12.2026"));

        say("/show_tasklist");
        Assertions.assertEquals(
                "📋 На 10.12.2026 задач нет.",
                press(ButtonAction.TODAY));
    }

    /**
     * Проверяет изменение текста задачи.
     */
    @Test
    void shouldEditText() {
        addDefaultTask();
        say("/edit_task");
        say("1");
        press(ButtonAction.EDIT_TEXT);
        Assertions.assertEquals(Messages.TASK_UPDATED, say("Купить молоко"));

        say("/show_tasklist");
        Assertions.assertEquals(
                headerDay1 + "\n1. Купить молоко - 1 - 10.12.2026 - ⭕",
                press(ButtonAction.TODAY));
    }
}
