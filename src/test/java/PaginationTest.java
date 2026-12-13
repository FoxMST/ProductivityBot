//package bot.logic;

import bot.model.ButtonAction;
import bot.logic.ResponseService;
import bot.ui.BotResponse;
import bot.ui.ResponseButton;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

/**
 * Тесты пагинации в /show_tasklist.
 * Проверяют:
 * <ul>
 *     <li>Наличие кнопок пагинации при количестве задач больше размера страницы;</li>
 *     <li>Отсутствие кнопок пагинации при небольшом количестве задач;</li>
 *     <li>Переключение страниц вперёд и назад;</li>
 *     <li>Ограничение номера страницы допустимым диапазоном;</li>
 *     <li>Сквозную нумерацию задач по всему списку, а не по странице;</li>
 *     <li>Пометку задач выполненными с любой страницы;</li>
 *     <li>Сброс пагинации при повторной команде.</li>
 * </ul>
 * Задачи добавляются через диалог с ботом, а их состояние проверяется
 * по повторно открытому списку.
 * Тесты на фильтрацию по дедлайну и интервалы вынесены в отдельный набор.
 */
class PaginationTest {

    /**
     * Идентификатор чата, используемый во всех тестах.
     */
    private final long chatId = 1L;

    /**
     * Дата, на которую во всех тестах зафиксированы часы бота.
     */
    private final LocalDate today = LocalDate.of(2026, 12, 10);

    /**
     * Тестируемый сервис логики с зафиксированным временем.
     */
    private ResponseService bot;

    /**
     * Создаёт новый экземпляр сервиса перед каждым тестом.
     * Время зафиксировано на 10.12.2026, чтобы результат не зависел
     * от реальной даты запуска.
     */
    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-10T10:00:00Z"), ZoneOffset.UTC);
        bot = new ResponseService(clock);
    }

    /**
     * Добавляет через диалог указанное количество задач на сегодняшний день.
     * Текст задач — «Задача N», id совпадает с номером.
     *
     * @param count количество задач
     */
    private void fillTasks(int count) {
        for (int i = 1; i <= count; i++) {
            say("/add_task");
            say("Задача " + i);
            say("10.12.2026");
            press(ButtonAction.NO);
            press(ButtonAction.NO);
        }
    }

    /**
     * Открывает список заново и проверяет, выполнена ли задача.
     *
     * @param number номер задачи в полном списке
     * @return true, если задача помечена выполненной
     */
    private boolean isDone(int number) {
        BotResponse response = openTodayList();
        for (int page = 1; page < (number + 9) / 10; page++) {
            response = press(ButtonAction.NEXT_PAGE);
        }
        String prefix = number + ". ";
        return response.getText().lines()
                .filter(line -> line.startsWith(prefix))
                .findFirst()
                .orElseThrow()
                .endsWith("✅");
    }

    /**
     * Открывает через /show_tasklist список задач на сегодня и возвращает
     * первый ответ бота (сообщение со списком и кнопками).
     *
     * @return ответ бота со списком задач на сегодня
     */
    private BotResponse openTodayList() {
        bot.handleMessage(chatId, "/show_tasklist");
        return bot.handleAction(chatId, ButtonAction.TODAY.id()).get(0);
    }

    /**
     * Нажимает inline-кнопку и возвращает первый ответ бота.
     *
     * @param action действие кнопки
     * @return первый ответ бота
     */
    private BotResponse press(ButtonAction action) {
        return bot.handleAction(chatId, action.id()).get(0);
    }

    /**
     * Отправляет текстовое сообщение в логику и возвращает первый ответ.
     *
     * @param text текст сообщения
     * @return первый ответ бота
     */
    private BotResponse say(String text) {
        return bot.handleMessage(chatId, text).get(0);
    }

    /**
     * Извлекает текст индикатора страницы (например, "1/2") из кнопок ответа.
     *
     * @param response ответ бота
     * @return текст индикатора или {@code null}, если индикатора нет
     */
    private String extractPageIndicator(BotResponse response) {
        for (List<ResponseButton> row : response.getKeyboard()) {
            for (ResponseButton button : row) {
                if (ButtonAction.PAGE_INFO.id().equals(button.getActionId())) {
                    return button.getText();
                }
            }
        }
        return null;
    }

    /**
     * Проверяет, есть ли в ответе кнопки пагинации.
     *
     * @param response ответ бота
     * @return {@code true}, если есть хотя бы одна кнопка пагинации
     */
    private boolean hasPagination(BotResponse response) {
        for (List<ResponseButton> row : response.getKeyboard()) {
            for (ResponseButton button : row) {
                String id = button.getActionId();
                if (ButtonAction.PREV_PAGE.id().equals(id)
                        || ButtonAction.NEXT_PAGE.id().equals(id)
                        || ButtonAction.PAGE_INFO.id().equals(id)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Проверяет, что в тексте ответа присутствует строка с указанной задачей.
     * Каждая строка проверяется через {@code startsWith}, чтобы "11. ..."
     * не совпадало с "1. ...".
     *
     * @param text     текст ответа бота
     * @param number   ожидаемый номер задачи в полном списке
     * @param taskText ожидаемый текст задачи
     * @param id       ожидаемый идентификатор задачи
     * @return {@code true}, если строка найдена
     */
    private boolean hasTaskLine(String text, int number, String taskText, int id) {
        String prefix = number + ". " + taskText + " - " + id + " - ";
        for (String line : text.split("\n")) {
            if (line.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Проверяет, что при небольшом количестве задач кнопки пагинации
     * не показываются, а все задачи реально видны на единственной странице.
     */
    @Test
    void shouldNotShowPaginationWhenTasksFitOnePage() {
        fillTasks(5);

        BotResponse response = openTodayList();

        Assertions.assertFalse(hasPagination(response),
                "При 5 задачах пагинация не должна отображаться");
        for (int i = 1; i <= 5; i++) {
            Assertions.assertTrue(hasTaskLine(response.getText(), i, "Задача " + i, i),
                    "На единственной странице должна быть видна задача " + i);
        }
    }

    /**
     * Проверяет граничный случай: ровно 10 задач (размер страницы)
     * не должны включать пагинацию, и все задачи должны быть видны.
     */
    @Test
    void shouldNotShowPaginationForExactlyTenTasks() {
        fillTasks(10);

        BotResponse response = openTodayList();

        Assertions.assertFalse(hasPagination(response),
                "10 задач помещаются на одну страницу, пагинация не нужна");
        for (int i = 1; i <= 10; i++) {
            Assertions.assertTrue(hasTaskLine(response.getText(), i, "Задача " + i, i),
                    "На единственной странице должна быть видна задача " + i);
        }
    }

    /**
     * Проверяет граничный случай: 11 задач должны включить пагинацию
     * с корректным индикатором и корректным разбиением.
     */
    @Test
    void shouldShowPaginationForMoreThanTenTasks() {
        fillTasks(11);

        BotResponse response = openTodayList();

        Assertions.assertTrue(hasPagination(response),
                "При 11 задачах пагинация должна отображаться");
        Assertions.assertEquals("1/2", extractPageIndicator(response),
                "Индикатор страницы должен показывать 1 из 2");
        for (int i = 1; i <= 10; i++) {
            Assertions.assertTrue(hasTaskLine(response.getText(), i, "Задача " + i, i),
                    "На первой странице должна быть задача " + i);
        }
        Assertions.assertFalse(hasTaskLine(response.getText(), 11, "Задача 11", 11),
                "Задача 11 не должна появляться на первой странице");
    }

    /**
     * Проверяет, что первая страница содержит ровно первые 10 задач,
     * а задачи с 11-й по 15-ю на неё не попадают.
     */
    @Test
    void shouldShowOnlyFirstTenTasksOnFirstPage() {
        fillTasks(15);

        BotResponse page1 = openTodayList();

        for (int i = 1; i <= 10; i++) {
            Assertions.assertTrue(hasTaskLine(page1.getText(), i, "Задача " + i, i),
                    "На первой странице должна быть задача " + i);
        }
        for (int i = 11; i <= 15; i++) {
            Assertions.assertFalse(hasTaskLine(page1.getText(), i, "Задача " + i, i),
                    "Задача " + i + " не должна появляться на первой странице");
        }
    }

    /**
     * Проверяет, что кнопка «▶️» переключает на следующую страницу и что
     * на ней отображаются корректные задачи.
     */
    @Test
    void shouldSwitchToNextPage() {
        fillTasks(15);
        openTodayList();

        BotResponse page2 = press(ButtonAction.NEXT_PAGE);

        Assertions.assertEquals("2/2", extractPageIndicator(page2),
                "Индикатор должен переключиться на 2/2");
        for (int i = 11; i <= 15; i++) {
            Assertions.assertTrue(hasTaskLine(page2.getText(), i, "Задача " + i, i),
                    "На второй странице должна быть задача " + i);
        }
        for (int i = 1; i <= 10; i++) {
            Assertions.assertFalse(hasTaskLine(page2.getText(), i, "Задача " + i, i),
                    "Задача " + i + " не должна быть на второй странице");
        }
    }

    /**
     * Проверяет, что кнопка «◀️» возвращает на предыдущую страницу.
     */
    @Test
    void shouldReturnToPreviousPage() {
        fillTasks(15);
        openTodayList();
        press(ButtonAction.NEXT_PAGE);

        BotResponse back = press(ButtonAction.PREV_PAGE);

        Assertions.assertEquals("1/2", extractPageIndicator(back),
                "Индикатор должен вернуться к 1/2");
        Assertions.assertTrue(hasTaskLine(back.getText(), 1, "Задача 1", 1),
                "На первой странице должна быть задача 1");
    }

    /**
     * Проверяет, что «◀️» на первой странице не смещает страницу назад.
     */
    @Test
    void shouldStayOnFirstPageWhenPrevPressed() {
        fillTasks(15);
        openTodayList();

        BotResponse stillFirst = press(ButtonAction.PREV_PAGE);

        Assertions.assertEquals("1/2", extractPageIndicator(stillFirst),
                "Нажатие «◀️» на первой странице не должно менять страницу");
        Assertions.assertTrue(hasTaskLine(stillFirst.getText(), 1, "Задача 1", 1),
                "Первая страница должна остаться прежней");
    }

    /**
     * Проверяет, что «▶️» на последней странице не выходит за пределы.
     */
    @Test
    void shouldStayOnLastPageWhenNextPressed() {
        fillTasks(15);
        openTodayList();
        press(ButtonAction.NEXT_PAGE);

        BotResponse stillLast = press(ButtonAction.NEXT_PAGE);

        Assertions.assertEquals("2/2", extractPageIndicator(stillLast),
                "Нажатие «▶️» на последней странице не должно менять страницу");
        Assertions.assertTrue(hasTaskLine(stillLast.getText(), 11, "Задача 11", 11),
                "Последняя страница должна остаться прежней");
    }

    /**
     * Проверяет, что нажатие на индикатор страницы не меняет страницу.
     */
    @Test
    void shouldNotChangePageWhenIndicatorPressed() {
        fillTasks(15);
        openTodayList();
        press(ButtonAction.NEXT_PAGE);

        BotResponse afterIndicator = press(ButtonAction.PAGE_INFO);

        Assertions.assertEquals("2/2", extractPageIndicator(afterIndicator),
                "Нажатие на индикатор не должно менять страницу");
        Assertions.assertTrue(hasTaskLine(afterIndicator.getText(), 11, "Задача 11", 11),
                "Содержимое страницы должно остаться прежним");
    }

    /**
     * Проверяет, что нумерация задач сквозная: первая задача второй
     * страницы имеет номер 11, а не 1.
     */
    @Test
    void shouldNumberTasksContinuouslyAcrossPages() {
        fillTasks(15);
        openTodayList();

        BotResponse page2 = press(ButtonAction.NEXT_PAGE);

        String firstTaskLine = null;
        for (String line : page2.getText().split("\n")) {
            if (line.matches("^\\d+\\..*")) {
                firstTaskLine = line;
                break;
            }
        }
        Assertions.assertNotNull(firstTaskLine,
                "В ответе должна быть хотя бы одна строка с задачей");
        Assertions.assertTrue(firstTaskLine.startsWith("11. Задача 11"),
                "Первая задача на второй странице должна иметь номер 11");
    }

    /**
     * Проверяет, что все задачи доступны хотя бы на одной странице —
     * ни одна не теряется при разбиении на страницы.
     */
    @Test
    void shouldShowAllTasksAcrossPages() {
        fillTasks(15);

        BotResponse page1 = openTodayList();
        BotResponse page2 = press(ButtonAction.NEXT_PAGE);

        String combined = page1.getText() + "\n" + page2.getText();
        for (int i = 1; i <= 15; i++) {
            Assertions.assertTrue(hasTaskLine(combined, i, "Задача " + i, i),
                    "Задача " + i + " должна быть видна хотя бы на одной странице");
        }
    }

    /**
     * Проверяет, что пометка выполненной по номеру с первой страницы
     * меняет состояние именно этой задачи в списке.
     */
    @Test
    void shouldMarkTaskDoneFromFirstPage() {
        fillTasks(15);
        openTodayList();
        press(ButtonAction.MARK_DONE);

        say("5");

        Assertions.assertTrue(isDone(5),
                "Задача с номером 5 должна быть помечена выполненной в списке");
        Assertions.assertFalse(isDone(6),
                "Соседняя задача 6 не должна измениться");
    }

    /**
     * Проверяет, что пометка выполненной по номеру со второй страницы
     * использует номер из полного списка, а не номер строки на странице.
     */
    @Test
    void shouldMarkTaskDoneFromSecondPageUsingFullListNumber() {
        fillTasks(15);
        openTodayList();
        press(ButtonAction.NEXT_PAGE);
        press(ButtonAction.MARK_DONE);

        say("11");

        Assertions.assertTrue(isDone(11),
                "Номер 11 со второй страницы должен означать задачу 11 полного списка");
        Assertions.assertFalse(isDone(1),
                "Задача 1 не должна быть помечена");
    }

    /**
     * Проверяет, что при пустом списке задач пагинации нет, а в ответе
     * присутствует сообщение об отсутствии задач.
     */
    @Test
    void shouldNotShowPaginationForEmptyList() {
        BotResponse response = openTodayList();

        Assertions.assertFalse(hasPagination(response),
                "При пустом списке задач пагинация не нужна");
        Assertions.assertTrue(response.getText().startsWith("📋 На 10.12.2026 задач нет."),
                "При пустом списке должно быть сообщение об отсутствии задач");
    }

    /**
     * Проверяет, что кнопка пагинации, нажатая вне контекста списка,
     * обрабатывается как устаревшая.
     */
    @Test
    void shouldTreatPaginationButtonOutsideListAsStale() {
        // По умолчанию сессия находится в IDLE, списка ещё нет
        BotResponse response = press(ButtonAction.NEXT_PAGE);

        Assertions.assertEquals("Это действие уже недоступно. Введите любую команду.",
                response.getText(),
                "Кнопка пагинации вне контекста списка должна считаться устаревшей");
    }

    /**
     * Проверяет, что повторная команда /show_tasklist сбрасывает пагинацию
     * и открывает список заново с первой страницы.
     */
    @Test
    void shouldResetPaginationOnNewCommand() {
        fillTasks(15);
        openTodayList();
        press(ButtonAction.NEXT_PAGE);

        bot.handleMessage(chatId, "/show_tasklist");
        BotResponse fresh = press(ButtonAction.TODAY);

        Assertions.assertEquals("1/2", extractPageIndicator(fresh),
                "После повторной команды пагинация должна начинаться с первой страницы");
        Assertions.assertTrue(hasTaskLine(fresh.getText(), 1, "Задача 1", 1),
                "На первой странице должна быть задача 1");
    }

    /**
     * Проверяет, что при 25 задачах список корректно разбивается на 3 страницы
     * по 10 / 10 / 5 задач.
     */
    @Test
    void shouldSplitThreePagesCorrectly() {
        fillTasks(25);

        BotResponse page1 = openTodayList();
        Assertions.assertEquals("1/3", extractPageIndicator(page1));
        Assertions.assertTrue(hasTaskLine(page1.getText(), 1, "Задача 1", 1));
        Assertions.assertFalse(hasTaskLine(page1.getText(), 11, "Задача 11", 11));

        BotResponse page2 = press(ButtonAction.NEXT_PAGE);
        Assertions.assertEquals("2/3", extractPageIndicator(page2));
        Assertions.assertTrue(hasTaskLine(page2.getText(), 11, "Задача 11", 11));
        Assertions.assertTrue(hasTaskLine(page2.getText(), 20, "Задача 20", 20));
        Assertions.assertFalse(hasTaskLine(page2.getText(), 21, "Задача 21", 21));

        BotResponse page3 = press(ButtonAction.NEXT_PAGE);
        Assertions.assertEquals("3/3", extractPageIndicator(page3));
        Assertions.assertTrue(hasTaskLine(page3.getText(), 21, "Задача 21", 21));
        Assertions.assertTrue(hasTaskLine(page3.getText(), 25, "Задача 25", 25));
    }
}
