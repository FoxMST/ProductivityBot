//package bot.logic;

import bot.ui.BotResponse;
import bot.logic.ResponseService;
import bot.ui.ResponseButton;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.*;
import java.util.List;

/**
 * Основные тесты задач с дедлайном в /show_tasklist.
 * Проверяются выбор интервала, фильтрация, сортировка и действия со списком.
 * Без использования contains() — только строгие проверки assertEquals.
 */
public class ShowDeadlineTasksTest {

    private static final long CHAT = 1L;

    private static final String HEADER =
            "📋 Задачи с дедлайном на интервале 17.11.2026-19.11.2026 "
                    + "в порядке срочности.\n"
                    + "Формат: (Номер) - (Задача) - (ID) - (Дата, время) - "
                    + "(Дедлайн) - (Статус):";

    private ResponseService bot;

    /**
     * Фиксирует дату 16.11.2026 и создает набор задач для проверки.
     */
    @BeforeEach
    public void setUp() {
        Clock clock = Clock.fixed(
                Instant.parse("2026-11-16T10:00:00Z"),
                ZoneId.of("UTC"));

        bot = new ResponseService(clock);

        addTask("Купить хлеб", "17.11.2026", "11.12.2026 18:00");
        addTask("Позвонить маме", "19.11.2026", "17.12.2026 11:00");
        addTask("Написать отчёт", "18.11.2026", "20.12.2026 08:00");
        addTask("Без дедлайна", "17.11.2026", null);
        addTask("Далекая задача", "25.11.2026", "01.12.2026");
    }

    /**
     * Добавляет задачу через диалог с ботом.
     *
     * @param text     текст задачи
     * @param date     дата задачи
     * @param deadline дедлайн или null, если он не нужен
     */
    private void addTask(String text, String date, String deadline) {
        say("/add_task");
        say(text);
        say(date);
        press("NO");
        if (deadline == null) {
            press("NO");
            return;
        }
        press("YES");
        say(deadline);
    }

    /**
     * Проверяет, что команда предлагает обычный просмотр и просмотр с дедлайном.
     */
    @Test
    public void showTasklistShouldOfferDeadlineFilter() {
        BotResponse response = say("/show_tasklist");

        Assertions.assertEquals("За какой день показать задачи?", response.getText());
        Assertions.assertTrue(hasButton(response, "ONLY_DEADLINE"));
        Assertions.assertTrue(hasButton(response, "TODAY"));
        Assertions.assertTrue(hasButton(response, "CANCEL"));
    }

    /**
     * Проверяет, что выбор фильтра запрашивает интервал и предлагает три готовых периода.
     */
    @Test
    public void onlyDeadlineButtonShouldAskForIntervalAndOfferPresets() {
        say("/show_tasklist");

        BotResponse response = press("ONLY_DEADLINE");

        Assertions.assertEquals("Введите интервал в формате ДД.ММ.ГГГГ-ДД.ММ.ГГГГ, "
                + "чтобы показать задачи с дедлайном за этот период, или выберите "
                        + "диапазон кнопкой:", response.getText());
        Assertions.assertTrue(hasButton(response, "WEEK"));
        Assertions.assertTrue(hasButton(response, "TWO_WEEKS"));
        Assertions.assertTrue(hasButton(response, "MONTH"));
        Assertions.assertTrue(hasButton(response, "CANCEL"));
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
        Assertions.assertTrue(hasButton(response, "MARK_DONE"));
    }

    /**
     * Проверяет, что готовый период «неделя» включает сегодня и следующие шесть дней.
     */
    @Test
    public void weekButtonShouldShowSevenDayInterval() {
        openIntervalQuestion();

        String text = press("WEEK").getText();

        String expected = "📋 Задачи с дедлайном на интервале 16.11.2026-22.11.2026 в "
                + "порядке срочности.\n"
                + "Формат: (Номер) - (Задача) - (ID) - (Дата, время) - (Дедлайн) - "
                        + "(Статус):\n"
                + "1. Купить хлеб - 1 - 17.11.2026 → дедлайн 11.12.2026 18:00 - ⭕\n"
                + "2. Позвонить маме - 2 - 19.11.2026 → дедлайн 17.12.2026 11:00 - ⭕\n"
                + "3. Написать отчёт - 3 - 18.11.2026 → дедлайн 20.12.2026 08:00 - ⭕";

        Assertions.assertEquals(expected, text);
    }

    /**
     * Проверяет, что период в две недели включает 25.11 и сортирует
     * задачи по срочности дедлайна, а не по дате самой задачи.
     */
    @Test
    public void twoWeeksButtonShouldIncludeLaterTaskAndSortByDeadline() {
        openIntervalQuestion();

        String text = press("TWO_WEEKS").getText();

        String expected = "📋 Задачи с дедлайном на интервале 16.11.2026-29.11.2026 в "
                + "порядке срочности.\n"
                + "Формат: (Номер) - (Задача) - (ID) - (Дата, время) - (Дедлайн) - "
                        + "(Статус):\n"
                + "1. Далекая задача - 5 - 25.11.2026 → дедлайн 01.12.2026 - ⭕\n"
                + "2. Купить хлеб - 1 - 17.11.2026 → дедлайн 11.12.2026 18:00 - ⭕\n"
                + "3. Позвонить маме - 2 - 19.11.2026 → дедлайн 17.12.2026 11:00 - ⭕\n"
                + "4. Написать отчёт - 3 - 18.11.2026 → дедлайн 20.12.2026 08:00 - ⭕";

        Assertions.assertEquals(expected, text);
    }

    /**
     * Проверяет, что месячный период заканчивается через один календарный месяц.
     */
    @Test
    public void monthButtonShouldShowOneCalendarMonth() {
        openIntervalQuestion();

        String text = press("MONTH").getText();

        String expected = "📋 Задачи с дедлайном на интервале 16.11.2026-16.12.2026 в "
                + "порядке срочности.\n"
                + "Формат: (Номер) - (Задача) - (ID) - (Дата, время) - (Дедлайн) - "
                        + "(Статус):\n"
                + "1. Далекая задача - 5 - 25.11.2026 → дедлайн 01.12.2026 - ⭕\n"
                + "2. Купить хлеб - 1 - 17.11.2026 → дедлайн 11.12.2026 18:00 - ⭕\n"
                + "3. Позвонить маме - 2 - 19.11.2026 → дедлайн 17.12.2026 11:00 - ⭕\n"
                + "4. Написать отчёт - 3 - 18.11.2026 → дедлайн 20.12.2026 08:00 - ⭕";

        Assertions.assertEquals(expected, text);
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

        String expectedError = "❌ Неправильный формат. Введите ДД.ММ.ГГГГ-ДД.ММ.ГГГГ "
                + "(начало не позже конца) или выберите диапазон кнопкой:";

        for (String input : invalidInputs) {
            BotResponse response = say(input);

            Assertions.assertEquals(expectedError, response.getText());
            Assertions.assertTrue(hasButton(response, "WEEK"));
        }

        BotResponse validResponse = say("17.11.2026-19.11.2026");

        String expectedValid = HEADER
                + "\n1. Купить хлеб - 1 - 17.11.2026 → дедлайн 11.12.2026 18:00 - ⭕"
                + "\n2. Позвонить маме - 2 - 19.11.2026 → дедлайн 17.12.2026 11:00 - ⭕"
                + "\n3. Написать отчёт - 3 - 18.11.2026 → дедлайн 20.12.2026 08:00 - ⭕";

        Assertions.assertEquals(expectedValid, validResponse.getText());
    }

    /**
     * Проверяет, что выполненная задача остается в списке и отображается со значком.
     */
    @Test
    public void completedTaskShouldRemainInDeadlineList() {
        openIntervalQuestion();
        say("17.11.2026-19.11.2026");
        press("MARK_DONE");
        say("1");

        openIntervalQuestion();
        String text = say("17.11.2026-19.11.2026").getText();

        String expected = "📋 Задачи с дедлайном на интервале 17.11.2026-19.11.2026 в "
                + "порядке срочности.\n"
                + "Формат: (Номер) - (Задача) - (ID) - (Дата, время) - (Дедлайн) - "
                        + "(Статус):\n"
                + "1. Купить хлеб - 1 - 17.11.2026 → дедлайн 11.12.2026 18:00 - ✅\n"
                + "2. Позвонить маме - 2 - 19.11.2026 → дедлайн 17.12.2026 11:00 - ⭕\n"
                + "3. Написать отчёт - 3 - 18.11.2026 → дедлайн 20.12.2026 08:00 - ⭕";

        Assertions.assertEquals(expected, text);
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

        Assertions.assertEquals("❌ Неверные номера. Попробуйте еще раз:",
                response.getText());

        openIntervalQuestion();
        String text = say("17.11.2026-19.11.2026").getText();

        String expected = HEADER
                + "\n1. Купить хлеб - 1 - 17.11.2026 → дедлайн 11.12.2026 18:00 - ⭕"
                + "\n2. Позвонить маме - 2 - 19.11.2026 → дедлайн 17.12.2026 11:00 - ⭕"
                + "\n3. Написать отчёт - 3 - 18.11.2026 → дедлайн 20.12.2026 08:00 - ⭕";

        Assertions.assertEquals(expected, text);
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

    /**
     * Вспомогательный метод для проверки наличия кнопки с заданным actionId.
     * Заменяет метод contains() для коллекций.
     */
    private boolean hasButton(BotResponse response, String actionId) {
        for (List<ResponseButton> row : response.getKeyboard()) {
            for (ResponseButton button : row) {
                if (actionId.equals(button.getActionId())) {
                    return true;
                }
            }
        }
        return false;
    }
}
