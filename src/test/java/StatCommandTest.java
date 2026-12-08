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
                clockAt("2026-12-15T12:00:00Z"), new TaskStorage());

        BotResponse viaStat = service.handleMessage(1L, "/stat").get(0);
        Assertions.assertEquals("За какой период показать статистику?", viaStat.getText());
        assertPeriodKeyboard(viaStat.getKeyboard());

        BotResponse viaBot = service.handleMessage(2L, "/stat@mybot").get(0);
        Assertions.assertEquals("За какой период показать статистику?", viaBot.getText());

        service.handleMessage(3L, "/add_task");
        BotResponse viaInterrupt = service.handleMessage(3L, "/stat").get(0);
        Assertions.assertEquals("За какой период показать статистику?", viaInterrupt.getText());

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
                clockAt("2026-12-15T12:00:00Z"), new TaskStorage());

        service.handleMessage(1L, "/stat");
        Assertions.assertEquals(
                "Черновик задачи удален. Введите любую команду.",
                textOf(service.handleAction(1L, ButtonAction.CANCEL.id())));
        Assertions.assertEquals(
                "Вы ввели: «x»",
                textOf(service.handleMessage(1L, "x")));

        service.handleMessage(1L, "/stat");
        service.handleAction(1L, ButtonAction.STAT_CUSTOM_PERIOD.id());
        service.handleAction(1L, ButtonAction.CANCEL.id());
        Assertions.assertEquals(
                "Вы ввели: «y»",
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
        TaskStorage storage = new TaskStorage();
        storage.addTask("Вне периода", LocalDate.of(2026, 11, 30));
        storage.addTask("Месяц", LocalDate.of(2026, 12, 1));
        int c = storage.addTask("Неделя", LocalDate.of(2026, 12, 10));
        storage.markTaskDone(c);
        int a = storage.addTask("Сегодня-1", LocalDate.of(2026, 12, 15));
        storage.markTaskDone(a);
        storage.addTask("Сегодня-2", LocalDate.of(2026, 12, 15));

        ResponseService service = new ResponseService(
                clockAt("2026-12-15T12:00:00Z"), storage);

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
        TaskStorage storage = new TaskStorage();
        storage.addTask("A", LocalDate.of(2026, 12, 1));
        storage.addTask("B", LocalDate.of(2026, 12, 7));

        String expected = """
                📊 Статистика задач за 01.12.2026-07.12.2026:
                💬 Всего задач было: 2
                ✅ Выполнено: 0
                ⭕ Не выполнено: 2
                ⚠️ Просрочено: 0
                🏹 Процент выполнения: 0%.
                📌 Первый самый продуктивный день: нет выполненных задач.""";

        Assertions.assertEquals(expected, statCustomRange(
                storage, "2026-12-15T12:00:00Z", "01.12.2026-07.12.2026"));
        Assertions.assertEquals(expected, statCustomRange(
                storage, "2026-12-15T12:00:00Z", "1.12.2026-7.12.2026"));
    }

    /**
     * Все варианты невалидного ввода возвращают одно из двух точных
     * сообщений об ошибке. Сессия при этом не сбрасывается — можно
     * попробовать снова.
     */
    @Test
    public void statCustomPeriodRejectsEveryInvalidVariant() {
        ResponseService service = new ResponseService(
                clockAt("2026-12-15T12:00:00Z"), new TaskStorage());

        service.handleMessage(1L, "/stat");
        service.handleAction(1L, ButtonAction.STAT_CUSTOM_PERIOD.id());

        String generic = "❌ Неправильный формат. Введите ДД.ММ.ГГГГ-ДД.ММ.ГГГГ";
        String reversed = "❌ Неправильный формат. Введите ДД.ММ.ГГГГ-ДД.ММ.ГГГГ "
                + "(начало не позже конца)";

        Assertions.assertEquals(generic, textOf(service.handleMessage(1L, "01.12.2026")));
        Assertions.assertEquals(generic, textOf(service.handleMessage(1L, "garbage")));
        Assertions.assertEquals(generic, textOf(service.handleMessage(1L, "32.12.2026-01.01.2027")));
        Assertions.assertEquals(reversed, textOf(service.handleMessage(1L, "05.12.2026-01.12.2026")));
    }

    // ---------- 5. Просрочки ----------

    /**
     * Все шесть веток проверки просрочки в одном тесте: прошедшая дата
     * дедлайна, прошедшее сегодняшнее время, будущее время, сегодня без
     * времени, без дедлайна, выполнено с прошедшим дедлайном.
     */
    @Test
    public void statOverdueCoversAllSixBranches() {
        TaskStorage storage = new TaskStorage();
        LocalDate today = LocalDate.of(2026, 12, 15);

        storage.addTask("Прошлый день", today, null, LocalDate.of(2026, 12, 10), null);
        storage.addTask("Утро", today, null, today, LocalTime.of(10, 0));
        storage.addTask("Вечер", today, null, today, LocalTime.of(18, 0));
        storage.addTask("Без времени", today, null, today, null);
        storage.addTask("Без дедлайна", today);
        int doneId = storage.addTask("Сделано", today, null, LocalDate.of(2026, 12, 10), null);
        storage.markTaskDone(doneId);

        Assertions.assertEquals("""
                        📊 Статистика задач за 15.12.2026-15.12.2026:
                        💬 Всего задач было: 6
                        ✅ Выполнено: 1
                        ⭕ Не выполнено: 5
                        ⚠️ Просрочено: 2
                        🏹 Процент выполнения: 17%.
                        📌 Первый самый продуктивный день: 15.12.2026 (1 задач).""",
                statToday(storage, "2026-12-15T12:00:00Z"));
    }

    // ---------- 6. Проценты ----------

    /**
     * Четыре точки округления: 0%, 33% (1/3, округление вниз от 33.33),
     * 50% и 100%. Проверяется строка «🏹 Процент выполнения: N%.».
     */
    @Test
    public void statCompletionPercentCoversRoundingBoundaries() {
        Assertions.assertEquals("🏹 Процент выполнения: 0%.",
                percentLine(statToday(percentStorage(2, 0), "2026-12-15T12:00:00Z")));
        Assertions.assertEquals("🏹 Процент выполнения: 33%.",
                percentLine(statToday(percentStorage(3, 1), "2026-12-15T12:00:00Z")));
        Assertions.assertEquals("🏹 Процент выполнения: 50%.",
                percentLine(statToday(percentStorage(2, 1), "2026-12-15T12:00:00Z")));
        Assertions.assertEquals("🏹 Процент выполнения: 100%.",
                percentLine(statToday(percentStorage(2, 2), "2026-12-15T12:00:00Z")));
    }

    // ---------- 7. Продуктивный день ----------

    /**
     * Две ветки выбора продуктивного дня: при равенстве выполненных задач
     * выигрывает более ранняя дата; если выполненных нет — выводится
     * «нет выполненных задач».
     */
    @Test
    public void statProductiveDayHandlesTieBreakAndEmptyDone() {
        TaskStorage tied = new TaskStorage();
        int a1 = tied.addTask("A1", LocalDate.of(2026, 12, 1));
        int a2 = tied.addTask("A2", LocalDate.of(2026, 12, 1));
        int b1 = tied.addTask("B1", LocalDate.of(2026, 12, 5));
        int b2 = tied.addTask("B2", LocalDate.of(2026, 12, 5));
        tied.markTaskDone(a1);
        tied.markTaskDone(a2);
        tied.markTaskDone(b1);
        tied.markTaskDone(b2);

        Assertions.assertEquals("""
                        📊 Статистика задач за 01.12.2026-05.12.2026:
                        💬 Всего задач было: 4
                        ✅ Выполнено: 4
                        ⭕ Не выполнено: 0
                        ⚠️ Просрочено: 0
                        🏹 Процент выполнения: 100%.
                        📌 Первый самый продуктивный день: 01.12.2026 (2 задач).""",
                statCustomRange(tied, "2026-12-20T12:00:00Z", "01.12.2026-05.12.2026"));

        TaskStorage noDone = new TaskStorage();
        noDone.addTask("A", LocalDate.of(2026, 12, 20));

        Assertions.assertEquals("""
                        📊 Статистика задач за 20.12.2026-20.12.2026:
                        💬 Всего задач было: 1
                        ✅ Выполнено: 0
                        ⭕ Не выполнено: 1
                        ⚠️ Просрочено: 0
                        🏹 Процент выполнения: 0%.
                        📌 Первый самый продуктивный день: нет выполненных задач.""",
                statCustomRange(noDone, "2026-12-20T12:00:00Z", "20.12.2026-20.12.2026"));
    }

    // ---------- 8. Пустой период + FSM ----------

    /**
     * Пустой период даёт сообщение об отсутствии статистики, после чего
     * сессия сбрасывается в IDLE, а устаревшая кнопка периода отклоняется.
     */
    @Test
    public void statEmptyPeriodEndsSessionAndRejectsStaleButton() {
        ResponseService service = new ResponseService(
                clockAt("2026-12-15T12:00:00Z"), new TaskStorage());

        service.handleMessage(1L, "/stat");
        Assertions.assertEquals(
                "📊 Статистика задач за 15.12.2026-15.12.2026: статистика отсутствует.",
                textOf(service.handleAction(1L, ButtonAction.STAT_TODAY.id())));

        Assertions.assertEquals(
                "Вы ввели: «x»",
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
        TaskStorage storage = new TaskStorage();
        storage.addTask("A", LocalDate.of(2026, 12, 15));

        ResponseService service = new ResponseService(
                clockAt("2026-12-15T12:00:00Z"), storage);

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

        Assertions.assertEquals(
                "Вы ввели: «x»",
                textOf(service.handleMessage(2L, "x")));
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
     * Прогоняет сценарий «/stat → выбранная кнопка → /stat» и возвращает
     * текст статистики за сегодня.
     *
     * @param storage хранилище
     * @param isoNow  текущий момент UTC
     * @return текст ответа
     */
    private String statToday(TaskStorage storage, String isoNow) {
        ResponseService service = new ResponseService(clockAt(isoNow), storage);
        service.handleMessage(1L, "/stat");
        return textOf(service.handleAction(1L, ButtonAction.STAT_TODAY.id()));
    }

    /**
     * Прогоняет сценарий «/stat → Выбрать период → ввод интервала»
     * и возвращает текст статистики.
     *
     * @param storage хранилище
     * @param isoNow  текущий момент UTC
     * @param range   интервал в формате ДД.ММ.ГГГГ-ДД.ММ.ГГГГ
     * @return текст ответа
     */
    private String statCustomRange(TaskStorage storage, String isoNow, String range) {
        ResponseService service = new ResponseService(clockAt(isoNow), storage);
        service.handleMessage(1L, "/stat");
        service.handleAction(1L, ButtonAction.STAT_CUSTOM_PERIOD.id());
        return textOf(service.handleMessage(1L, range));
    }

    /**
     * Создает хранилище с {@code total} задачами на 15.12.2026,
     * из которых {@code done} помечены выполненными.
     *
     * @param total всего задач
     * @param done  из них выполненных
     * @return хранилище
     */
    private TaskStorage percentStorage(int total, int done) {
        TaskStorage storage = new TaskStorage();
        LocalDate date = LocalDate.of(2026, 12, 15);
        for (int i = 0; i < total; i++) {
            int id = storage.addTask("T" + i, date);
            if (i < done) {
                storage.markTaskDone(id);
            }
        }
        return storage;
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