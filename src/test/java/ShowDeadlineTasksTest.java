import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/**
 * Основные тесты показа задач с дедлайном в /show_tasklist.
 * Проверяются выбор интервала, фильтрация, сортировка и действия со списком.
 */
public class ShowDeadlineTasksTest {

    private static final long CHAT = 1L;

    private static final String HEADER =
            "📋 Задачи с дедлайном на интервале 17.11.2026-19.11.2026 "
                    + "в порядке срочности.\n"
                    + "Формат: (Номер) - (Задача) - (ID) - (Дата, время) - "
                    + "(Дедлайн) - (Статус):";

    private TaskStorage storage;
    private ResponseService bot;

    /**
     * Фиксирует дату 16.11.2026 и создает набор задач для проверки.
     */
    @BeforeEach
    public void setUp() {
        Clock clock = Clock.fixed(
                Instant.parse("2026-11-16T10:00:00Z"),
                ZoneId.of("UTC"));

        storage = new TaskStorage();
        bot = new ResponseService(clock, storage);

        storage.addTask("Купить хлеб", LocalDate.of(2026, 11, 17), null,
                LocalDate.of(2026, 12, 11), LocalTime.of(18, 0));
        storage.addTask("Позвонить маме", LocalDate.of(2026, 11, 19), null,
                LocalDate.of(2026, 12, 17), LocalTime.of(11, 0));
        storage.addTask("Написать отчёт", LocalDate.of(2026, 11, 18), null,
                LocalDate.of(2026, 12, 20), LocalTime.of(8, 0));
        storage.addTask("Без дедлайна", LocalDate.of(2026, 11, 17));
        storage.addTask("Далекая задача", LocalDate.of(2026, 11, 25), null,
                LocalDate.of(2026, 12, 1), null);
    }

    /**
     * Проверяет, что команда предлагает обычный просмотр и просмотр с дедлайном.
     */
    @Test
    public void showTasklistShouldOfferDeadlineFilter() {
        BotResponse response = say("/show_tasklist");

        Assertions.assertTrue(response.getText().contains("За какой день"));
        Assertions.assertTrue(buttonIds(response).contains("ONLY_DEADLINE"));
        Assertions.assertTrue(buttonIds(response).contains("TODAY"));
        Assertions.assertTrue(buttonIds(response).contains("CANCEL"));
    }

    /**
     * Проверяет, что выбор фильтра запрашивает интервал и предлагает три готовых периода.
     */
    @Test
    public void onlyDeadlineButtonShouldAskForIntervalAndOfferPresets() {
        say("/show_tasklist");

        BotResponse response = press("ONLY_DEADLINE");

        Assertions.assertTrue(response.getText().startsWith("Введите интервал"));
        Assertions.assertTrue(buttonIds(response).contains("WEEK"));
        Assertions.assertTrue(buttonIds(response).contains("TWO_WEEKS"));
        Assertions.assertTrue(buttonIds(response).contains("MONTH"));
        Assertions.assertTrue(buttonIds(response).contains("CANCEL"));
    }

    /**
     * Проверяет фильтрацию по датам задач, включение границ интервала
     * и сортировку результата по ближайшему дедлайну.
     */
    @Test
    public void manualIntervalShouldFilterTasksAndSortByDeadline() {
        openIntervalQuestion();

        BotResponse response = say("17.11.2026-19.11.2026");

        String expected = HEADER
                + "\n1. Купить хлеб - 1 - 17.11.2026 → дедлайн 11.12.2026 18:00 - ⭕"
                + "\n2. Позвонить маме - 2 - 19.11.2026 → дедлайн 17.12.2026 11:00 - ⭕"
                + "\n3. Написать отчёт - 3 - 18.11.2026 → дедлайн 20.12.2026 08:00 - ⭕";

        Assertions.assertEquals(expected, response.getText());
        Assertions.assertTrue(buttonIds(response).contains("MARK_DONE"));
        Assertions.assertFalse(response.getText().contains("Без дедлайна"));
        Assertions.assertFalse(response.getText().contains("Далекая задача"));
    }

    /**
     * Проверяет, что готовый период «неделя» включает сегодня и следующие шесть дней.
     */
    @Test
    public void weekButtonShouldShowSevenDayInterval() {
        openIntervalQuestion();

        String text = press("WEEK").getText();

        Assertions.assertTrue(text.contains("16.11.2026-22.11.2026"));
        Assertions.assertTrue(text.contains("Купить хлеб"));
        Assertions.assertTrue(text.contains("Позвонить маме"));
        Assertions.assertFalse(text.contains("Далекая задача"));
        Assertions.assertFalse(text.contains("Без дедлайна"));
    }

    /**
     * Проверяет, что период в две недели включает 25.11 и сортирует
     * задачи по срочности дедлайна, а не по дате самой задачи.
     */
    @Test
    public void twoWeeksButtonShouldIncludeLaterTaskAndSortByDeadline() {
        openIntervalQuestion();

        String text = press("TWO_WEEKS").getText();

        Assertions.assertTrue(text.contains("16.11.2026-29.11.2026"));
        Assertions.assertTrue(text.contains("1. Далекая задача - 5"));
        Assertions.assertTrue(text.indexOf("Далекая задача")
                < text.indexOf("Купить хлеб"));
    }

    /**
     * Проверяет, что месячный период заканчивается через один календарный месяц.
     */
    @Test
    public void monthButtonShouldShowOneCalendarMonth() {
        openIntervalQuestion();

        String text = press("MONTH").getText();

        Assertions.assertTrue(text.contains("16.11.2026-16.12.2026"));
        Assertions.assertTrue(text.contains("Далекая задача"));
    }

    /**
     * Проверяет сообщение, если в выбранном интервале нет задач с дедлайном.
     */
    @Test
    public void emptyIntervalShouldReportNoDeadlineTasks() {
        openIntervalQuestion();

        BotResponse response = say("01.01.2027-02.01.2027");

        Assertions.assertEquals(
                "📋 На интервале 01.01.2027-02.01.2027 задач с дедлайном нет.",
                response.getText());
    }

    /**
     * Проверяет отклонение неправильных дат и возможность продолжить ввод
     * корректного интервала после ошибки.
     */
    @Test
    public void invalidIntervalShouldAskAgainAndAcceptValidInput() {
        openIntervalQuestion();

        String[] invalidInputs = {
                "abc",
                "17.11.2026",
                "19.11.2026-17.11.2026",
                "31.02.2026-01.03.2026",
                "17/11/2026-19/11/2026"
        };

        for (String input : invalidInputs) {
            BotResponse response = say(input);

            Assertions.assertTrue(response.getText().startsWith("❌ Неправильный формат"));
            Assertions.assertTrue(buttonIds(response).contains("WEEK"));
        }

        BotResponse validResponse = say("17.11.2026-19.11.2026");

        Assertions.assertTrue(validResponse.getText().startsWith("📋 Задачи с дедлайном"));
        Assertions.assertTrue(validResponse.getText().contains("Купить хлеб"));
    }

    /**
     * Проверяет, что выполненная задача остается в списке и отображается со значком.
     */
    @Test
    public void completedTaskShouldRemainInDeadlineList() {
        storage.markTaskDone(1);

        openIntervalQuestion();
        String text = say("17.11.2026-19.11.2026").getText();

        Assertions.assertTrue(text.contains("Купить хлеб"));
        Assertions.assertTrue(text.contains("дедлайн 11.12.2026 18:00 - ✅"));
    }

    /**
     * Проверяет, что номера при пометке выполненными соответствуют
     * номерам именно отфильтрованного списка с дедлайнами.
     */
    @Test
    public void markDoneShouldUseNumbersFromDeadlineList() {
        openIntervalQuestion();
        say("17.11.2026-19.11.2026");
        press("MARK_DONE");

        BotResponse response = say("2 3");

        Assertions.assertTrue(response.getText().contains("Задачи помечены как выполненные (2 шт.)"));
        Assertions.assertFalse(storage.getTaskById(1).isDone());
        Assertions.assertTrue(storage.getTaskById(2).isDone());
        Assertions.assertTrue(storage.getTaskById(3).isDone());
        Assertions.assertFalse(storage.getTaskById(4).isDone());
    }

    /**
     * Проверяет, что неверные номера не изменяют состояние задач.
     */
    @Test
    public void markDoneShouldNotChangeTasksForInvalidNumbers() {
        openIntervalQuestion();
        say("17.11.2026-19.11.2026");
        press("MARK_DONE");

        BotResponse response = say("0 7 abc");

        Assertions.assertTrue(response.getText().contains("Неверные номера"));
        Assertions.assertFalse(storage.getTaskById(1).isDone());
        Assertions.assertFalse(storage.getTaskById(2).isDone());
        Assertions.assertFalse(storage.getTaskById(3).isDone());
    }

    /**
     * Проверяет, что отмена завершает сценарий выбора интервала.
     */
    @Test
    public void cancelShouldStopDeadlineScenario() {
        openIntervalQuestion();

        BotResponse response = press("CANCEL");

        Assertions.assertEquals(
                "Черновик задачи удален. Введите любую команду.",
                response.getText());
    }

    /**
     * Проверяет, что после завершения сценария нажатие старой кнопки
     * не запускает выбор интервала повторно.
     */
    @Test
    public void oldDeadlineButtonShouldBeRejectedAfterScenarioEnds() {
        openIntervalQuestion();
        press("CANCEL");

        BotResponse response = press("WEEK");

        Assertions.assertEquals(
                "Это действие уже недоступно. Введите любую команду.",
                response.getText());
    }

    private void openIntervalQuestion() {
        say("/show_tasklist");
        press("ONLY_DEADLINE");
    }

    private BotResponse say(String text) {
        return bot.handleMessage(CHAT, text).get(0);
    }

    private BotResponse press(String actionId) {
        return bot.handleAction(CHAT, actionId).get(0);
    }

    private List<String> buttonIds(BotResponse response) {
        List<String> ids = new ArrayList<>();

        for (List<ResponseButton> row : response.getKeyboard()) {
            for (ResponseButton button : row) {
                ids.add(button.getActionId());
            }
        }

        return ids;
    }
}
