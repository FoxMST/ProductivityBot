import bot.model.ButtonAction;
import bot.logic.Messages;
import bot.logic.ResponseService;
import bot.ui.BotResponse;
import bot.ui.ResponseButton;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import java.time.*;
import java.util.List;

/**
 * Тесты команды /stat: точки входа, отмена, все кнопки периода,
 * валидация произвольного ввода, расчёт статистики (включая просрочки,
 * проценты, продуктивный день), пустой период, изоляция сессий и сброс FSM.
 * <p>
 * Каждый тест проверяет целостный сценарий: несколько похожих подкейсов
 * объединены в один метод, чтобы не дублировать настройку окружения.
 */
public class StatCommandTest {

    // ---------- 1. Точки входа ----------

    /**
     * Команда /stat доступна в трёх видах: обычная, с @username и как
     * прерывание другого диалога. Во всех случаях бот переходит в
     * состояние STAT_WAIT_PERIOD и предлагает ровно пять кнопок.
     */
    @Test
    public void statCommandShowsPeriodButtonsInAllEntryForms() {
        ResponseService service = new ResponseService(
                clockAt("2026-12-15T12:00:00Z"));

        BotResponse viaStat = service.handleMessage(1L, "/stat").get(0);
        Assertions.assertEquals(Messages.ASK_STAT_PERIOD, viaStat.getText());
        assertPeriodKeyboard(viaStat.getKeyboard());

        BotResponse viaBot = service.handleMessage(2L, "/stat@mybot").get(0);
        Assertions.assertEquals(Messages.ASK_STAT_PERIOD, viaBot.getText());

        service.handleMessage(3L, "/add_task");
        BotResponse viaInterrupt = service.handleMessage(3L, "/stat").get(0);
        Assertions.assertEquals(Messages.ASK_STAT_PERIOD, viaInterrupt.getText());

        BotResponse afterInterrupt = service.handleMessage(3L, "anything").get(0);
        Assertions.assertEquals(
                "Выберите период кнопками или нажмите ❌ Отмена.",
                afterInterrupt.getText());
    }

    // ---------- 2. Отмена ----------

    /**
     * Кнопка «Отмена» на обоих шагах статистики сбрасывает сессию в IDLE:
     * последующий текст обрабатывается как произвольное сообщение.
     */
    @Test
    public void statCancelReturnsToIdleAtEveryStep() {
        ResponseService service = new ResponseService(
                clockAt("2026-12-15T12:00:00Z"));

        service.handleMessage(1L, "/stat");
        Assertions.assertEquals(
                "Черновик задачи удален. Введите любую команду.",
                textOf(service.handleAction(1L, ButtonAction.CANCEL.id())));
        Assertions.assertEquals(
                Messages.UNKNOWN,
                textOf(service.handleMessage(1L, "x")));

        service.handleMessage(1L, "/stat");
        service.handleAction(1L, ButtonAction.STAT_CUSTOM_PERIOD.id());
        service.handleAction(1L, ButtonAction.CANCEL.id());
        Assertions.assertEquals(
                Messages.UNKNOWN,
                textOf(service.handleMessage(1L, "y")));
    }

    // ---------- 3. Готовые периоды ----------

    /**
     * Кнопки «Сегодня», «Последние 7 дней» и «Этот месяц» дают три разных
     * ответа на одном и том же наборе задач. Задачи подобраны так, чтобы
     * каждый период захватывал ровно свою часть.
     */
    @Test
    public void statPresetPeriodsProduceExactStatistics() {
        ResponseService service = new ResponseService(
                clockAt("2026-12-15T12:00:00Z"));
        addTask(service, "Вне периода", "30.11.2026", null);
        addTask(service, "Месяц", "01.12.2026", null);
        addTask(service, "Неделя", "10.12.2026", null);
        addTask(service, "Сегодня-1", "15.12.2026", null);
        addTask(service, "Сегодня-2", "15.12.2026", null);
        markDone(service, "10.12.2026", "1");
        markDone(service, "15.12.2026", "1");

        service.handleMessage(1L, "/stat");
        Assertions.assertEquals("""
                        📊 Статистика задач за 15.12.2026-15.12.2026:
                        💬 Всего задач было: 2
                        ✅ Выполнено: 1
                        ⭕ Не выполнено: 1
                        ⚠️ Просрочено: 0
                        🏹 Процент выполнения: 50%.
                        📌 Первый самый продуктивный день: 15.12.2026 (1 задач).""",
                textOf(service.handleAction(1L, ButtonAction.STAT_TODAY.id())));

        service.handleMessage(1L, "/stat");
        Assertions.assertEquals("""
                        📊 Статистика задач за 09.12.2026-15.12.2026:
                        💬 Всего задач было: 3
                        ✅ Выполнено: 2
                        ⭕ Не выполнено: 1
                        ⚠️ Просрочено: 0
                        🏹 Процент выполнения: 67%.
                        📌 Первый самый продуктивный день: 10.12.2026 (1 задач).""",
                textOf(service.handleAction(1L, ButtonAction.STAT_LAST_7_DAYS.id())));

        service.handleMessage(1L, "/stat");
        Assertions.assertEquals("""
                        📊 Статистика задач за 01.12.2026-31.12.2026:
                        💬 Всего задач было: 4
                        ✅ Выполнено: 2
                        ⭕ Не выполнено: 2
                        ⚠️ Просрочено: 0
                        🏹 Процент выполнения: 50%.
                        📌 Первый самый продуктивный день: 10.12.2026 (1 задач).""",
                textOf(service.handleAction(1L, ButtonAction.STAT_THIS_MONTH.id())));
    }

    // ---------- 4. Произвольный период ----------

    /**
     * Произвольный период принимает день и месяц с ведущим нулём и без него,
     * и оба варианта дают идентичный ответ.
     */
    @Test
    public void statCustomPeriodAcceptsPaddedAndSingleDigitDays() {
        ResponseService service = new ResponseService(
                clockAt("2026-12-15T12:00:00Z"));
        addTask(service, "A", "01.12.2026", null);
        addTask(service, "B", "07.12.2026", null);

        String expected = """
                📊 Статистика задач за 01.12.2026-07.12.2026:
                💬 Всего задач было: 2
                ✅ Выполнено: 0
                ⭕ Не выполнено: 2
                ⚠️ Просрочено: 0
                🏹 Процент выполнения: 0%.
                📌 Первый самый продуктивный день: нет выполненных задач.""";

        Assertions.assertEquals(expected,
                statCustomRange(service, "01.12.2026-07.12.2026"));
        Assertions.assertEquals(expected,
                statCustomRange(service, "1.12.2026-7.12.2026"));
    }

    /**
     * Все варианты невалидного ввода возвращают одно из двух точных
     * сообщений об ошибке. Сессия при этом не сбрасывается — можно
     * попробовать снова.
     */
    @Test
    public void statCustomPeriodRejectsEveryInvalidVariant() {
        ResponseService service = new ResponseService(
                clockAt("2026-12-15T12:00:00Z"));

        service.handleMessage(1L, "/stat");
        service.handleAction(1L, ButtonAction.STAT_CUSTOM_PERIOD.id());

        String generic = "❌ Неправильный формат. Введите ДД.ММ.ГГГГ-ДД.ММ.ГГГГ";
        String reversed = "❌ Неправильный формат. Введите ДД.ММ.ГГГГ-ДД.ММ.ГГГГ "
                + "(начало не позже конца)";

        Assertions.assertEquals(generic,
                textOf(service.handleMessage(1L, "01.12.2026")));
        Assertions.assertEquals(generic,
                textOf(service.handleMessage(1L, "garbage")));
        Assertions.assertEquals(generic,
                textOf(service.handleMessage(1L, "32.12.2026-01.01.2027")));
        Assertions.assertEquals(reversed,
                textOf(service.handleMessage(1L, "05.12.2026-01.12.2026")));
    }

    // ---------- 5. Просрочки ----------

    /**
     * Все шесть веток проверки просрочки в одном тесте: прошедшая дата
     * дедлайна, прошедшее сегодняшнее время, будущее время, сегодня без
     * времени, без дедлайна, выполнено с прошедшим дедлайном.
     */
    @Test
    public void statOverdueCoversAllSixBranches() {
        ResponseService service = new ResponseService(
                clockAt("2026-12-15T12:00:00Z"));
        String today = "15.12.2026";

        addTask(service, "Прошлый день", today, "10.12.2026");
        addTask(service, "Утро", today, "15.12.2026 10:00");
        addTask(service, "Вечер", today, "15.12.2026 18:00");
        addTask(service, "Без времени", today, "15.12.2026");
        addTask(service, "Без дедлайна", today, null);
        addTask(service, "Сделано", today, "10.12.2026");
        markDone(service, today, "6");

        Assertions.assertEquals("""
                        📊 Статистика задач за 15.12.2026-15.12.2026:
                        💬 Всего задач было: 6
                        ✅ Выполнено: 1
                        ⭕ Не выполнено: 5
                        ⚠️ Просрочено: 2
                        🏹 Процент выполнения: 17%.
                        📌 Первый самый продуктивный день: 15.12.2026 (1 задач).""",
                statToday(service));
    }

    // ---------- 6. Проценты ----------

    /**
     * Четыре точки округления: 0%, 33% (1/3, округление вниз от 33.33),
     * 50% и 100%. Проверяется строка «🏹 Процент выполнения: N%.».
     */
    @Test
    public void statCompletionPercentCoversRoundingBoundaries() {
        Assertions.assertEquals("🏹 Процент выполнения: 0%.",
                percentLine(statToday(percentService(2, 0))));
        Assertions.assertEquals("🏹 Процент выполнения: 33%.",
                percentLine(statToday(percentService(3, 1))));
        Assertions.assertEquals("🏹 Процент выполнения: 50%.",
                percentLine(statToday(percentService(2, 1))));
        Assertions.assertEquals("🏹 Процент выполнения: 100%.",
                percentLine(statToday(percentService(2, 2))));
    }

    // ---------- 7. Продуктивный день ----------

    /**
     * Две ветки выбора продуктивного дня: при равенстве выполненных задач
     * выигрывает более ранняя дата; если выполненных нет — выводится
     * «нет выполненных задач».
     */
    @Test
    public void statProductiveDayHandlesTieBreakAndEmptyDone() {
        ResponseService tied = new ResponseService(
                clockAt("2026-12-20T12:00:00Z"));
        addTask(tied, "A1", "01.12.2026", null);
        addTask(tied, "A2", "01.12.2026", null);
        addTask(tied, "B1", "05.12.2026", null);
        addTask(tied, "B2", "05.12.2026", null);
        markDone(tied, "01.12.2026", "1 2");
        markDone(tied, "05.12.2026", "1 2");

        Assertions.assertEquals("""
                        📊 Статистика задач за 01.12.2026-05.12.2026:
                        💬 Всего задач было: 4
                        ✅ Выполнено: 4
                        ⭕ Не выполнено: 0
                        ⚠️ Просрочено: 0
                        🏹 Процент выполнения: 100%.
                        📌 Первый самый продуктивный день: 01.12.2026 (2 задач).""",
                statCustomRange(tied, "01.12.2026-05.12.2026"));

        ResponseService noDone = new ResponseService(
                clockAt("2026-12-20T12:00:00Z"));
        addTask(noDone, "A", "20.12.2026", null);

        Assertions.assertEquals("""
                        📊 Статистика задач за 20.12.2026-20.12.2026:
                        💬 Всего задач было: 1
                        ✅ Выполнено: 0
                        ⭕ Не выполнено: 1
                        ⚠️ Просрочено: 0
                        🏹 Процент выполнения: 0%.
                        📌 Первый самый продуктивный день: нет выполненных задач.""",
                statCustomRange(noDone, "20.12.2026-20.12.2026"));
    }

    // ---------- 8. Пустой период + FSM ----------

    /**
     * Пустой период даёт сообщение об отсутствии статистики, после чего
     * сессия сбрасывается в IDLE, а устаревшая кнопка периода отклоняется.
     */
    @Test
    public void statEmptyPeriodEndsSessionAndRejectsStaleButton() {
        ResponseService service = new ResponseService(
                clockAt("2026-12-15T12:00:00Z"));

        service.handleMessage(1L, "/stat");
        Assertions.assertEquals(
                "📊 Статистика задач за 15.12.2026-15.12.2026: статистика отсутствует.",
                textOf(service.handleAction(1L, ButtonAction.STAT_TODAY.id())));

        Assertions.assertEquals(
                Messages.UNKNOWN,
                textOf(service.handleMessage(1L, "x")));

        Assertions.assertEquals(
                "Это действие уже недоступно. Введите любую команду.",
                textOf(service.handleAction(1L, ButtonAction.STAT_TODAY.id())));
    }

    // ---------- 9. Изоляция сессий ----------

    /**
     * Два пользователя ведут независимые сессии: отмена у второго не
     * сбрасывает состояние первого, а статистика первого не видна второму.
     */
    @Test
    public void statSessionsAreIsolatedBetweenUsers() {
        ResponseService service = new ResponseService(
                clockAt("2026-12-15T12:00:00Z"));
        addTask(service, "A", "15.12.2026", null);

        service.handleMessage(1L, "/stat");
        service.handleMessage(2L, "/stat");
        service.handleAction(2L, ButtonAction.CANCEL.id());

        Assertions.assertEquals("""
                        📊 Статистика задач за 15.12.2026-15.12.2026:
                        💬 Всего задач было: 1
                        ✅ Выполнено: 0
                        ⭕ Не выполнено: 1
                        ⚠️ Просрочено: 0
                        🏹 Процент выполнения: 0%.
                        📌 Первый самый продуктивный день: нет выполненных задач.""",
                textOf(service.handleAction(1L, ButtonAction.STAT_TODAY.id())));

        service.handleMessage(2L, "/stat");
        Assertions.assertEquals(
                "📊 Статистика задач за 15.12.2026-15.12.2026: "
                        + "статистика отсутствует.",
                textOf(service.handleAction(2L, ButtonAction.STAT_TODAY.id())));
    }

    // ---------- Вспомогательные методы ----------

    /**
     * Создает часы, зафиксированные в указанный момент UTC.
     *
     * @param iso момент в ISO-формате
     * @return часы
     */
    private Clock clockAt(String iso) {
        return Clock.fixed(Instant.parse(iso), ZoneOffset.UTC);
    }

    /**
     * Возвращает текст первого ответа.
     *
     * @param responses ответы бота
     * @return текст
     */
    private String textOf(List<BotResponse> responses) {
        return responses.get(0).getText();
    }

    /**
     * Добавляет задачу первому пользователю через диалог с ботом.
     *
     * @param service  сервис
     * @param text     текст задачи
     * @param date     дата задачи
     * @param deadline дедлайн или null, если он не нужен
     */
    private void addTask(ResponseService service, String text, String date,
                         String deadline) {
        service.handleMessage(1L, "/add_task");
        service.handleMessage(1L, text);
        service.handleMessage(1L, date);
        service.handleAction(1L, ButtonAction.NO.id());
        if (deadline == null) {
            service.handleAction(1L, ButtonAction.NO.id());
            return;
        }
        service.handleAction(1L, ButtonAction.YES.id());
        service.handleMessage(1L, deadline);
    }

    /**
     * Помечает задачи дня выполненными по номерам из списка.
     *
     * @param service сервис
     * @param date    дата списка
     * @param numbers номера через пробел
     */
    private void markDone(ResponseService service, String date, String numbers) {
        service.handleMessage(1L, "/show_tasklist");
        service.handleAction(1L, ButtonAction.CUSTOM_DATE.id());
        service.handleMessage(1L, date);
        service.handleAction(1L, ButtonAction.MARK_DONE.id());
        service.handleMessage(1L, numbers);
    }

    /**
     * @param service сервис
     * @return текст статистики за сегодня
     */
    private String statToday(ResponseService service) {
        service.handleMessage(1L, "/stat");
        return textOf(service.handleAction(1L, ButtonAction.STAT_TODAY.id()));
    }

    /**
     * @param service сервис
     * @param range   интервал в формате ДД.ММ.ГГГГ-ДД.ММ.ГГГГ
     * @return текст статистики за интервал
     */
    private String statCustomRange(ResponseService service, String range) {
        service.handleMessage(1L, "/stat");
        service.handleAction(1L, ButtonAction.STAT_CUSTOM_PERIOD.id());
        return textOf(service.handleMessage(1L, range));
    }

    /**
     * Создает сервис с задачами на 15.12.2026.
     *
     * @param total всего задач
     * @param done  из них выполненных
     * @return сервис
     */
    private ResponseService percentService(int total, int done) {
        ResponseService service = new ResponseService(
                clockAt("2026-12-15T12:00:00Z"));
        for (int i = 0; i < total; i++) {
            addTask(service, "T" + i, "15.12.2026", null);
        }
        for (int number = 1; number <= done; number++) {
            markDone(service, "15.12.2026", String.valueOf(number));
        }
        return service;
    }

    /**
     * Извлекает строку с процентом выполнения из полного ответа.
     *
     * @param fullText полный текст ответа
     * @return строка, начинающаяся с 🏹
     */
    private String percentLine(String fullText) {
        for (String line : fullText.split("\n")) {
            if (line.startsWith("🏹")) {
                return line;
            }
        }
        throw new AssertionError("В ответе нет строки с процентом: " + fullText);
    }

    /**
     * Проверяет, что клавиатура выбора периода содержит ровно пять кнопок
     * с ожидаемыми надписями и идентификаторами.
     *
     * @param keyboard клавиатура ответа
     */
    private void assertPeriodKeyboard(List<List<ResponseButton>> keyboard) {
        Assertions.assertEquals(2, keyboard.size());

        List<ResponseButton> row1 = keyboard.get(0);
        Assertions.assertEquals(2, row1.size());
        Assertions.assertEquals("Сегодня", row1.get(0).getText());
        Assertions.assertEquals("STAT_TODAY", row1.get(0).getActionId());
        Assertions.assertEquals("Последние 7 дней", row1.get(1).getText());
        Assertions.assertEquals("STAT_LAST_7_DAYS", row1.get(1).getActionId());

        List<ResponseButton> row2 = keyboard.get(1);
        Assertions.assertEquals(3, row2.size());
        Assertions.assertEquals("Этот месяц", row2.get(0).getText());
        Assertions.assertEquals("STAT_THIS_MONTH", row2.get(0).getActionId());
        Assertions.assertEquals("Выбрать период", row2.get(1).getText());
        Assertions.assertEquals("STAT_CUSTOM_PERIOD", row2.get(1).getActionId());
        Assertions.assertEquals("❌ Отмена", row2.get(2).getText());
        Assertions.assertEquals("CANCEL", row2.get(2).getActionId());
    }
}
