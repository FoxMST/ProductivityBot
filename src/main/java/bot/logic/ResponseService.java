package bot.logic;

import bot.logic.command.CommandRegistry;
import bot.logic.state.*;
import bot.model.*;
import bot.storage.TaskNotFoundException;
import bot.storage.TaskStorage;
import bot.ui.BotResponse;
import bot.ui.Button;
import bot.ui.ResponseButton;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Маршрутизирует команды и состояния
 * <p>
 * Также отвечает за сбор сработавших напоминаний
 * (см. {@link #collectDueReminders()}).
 */
public class ResponseService implements CommandRegistry.CommandRouter {

    /**
     * Префикс action‑id кнопки «Выполнено» в сообщении‑напоминании.
     */
    private static final String REMINDER_DONE_PREFIX = "REMINDER_DONE:";

    /**
     * Префикс action‑id кнопки «Показать задачу» в сообщении‑напоминании.
     */
    private static final String REMINDER_SHOW_PREFIX = "REMINDER_SHOW:";

    /**
     * Часы.
     */
    private final Clock clock;

    /**
     * Парсер дат и времени.
     */
    private final DateTimeParser parser;

    /**
     * Кнопки.
     */
    private final Button buttons;

    /**
     * Сессии по chatId.
     */
    private final Map<Long, UserSession> sessions;

    /**
     * Отчет по статистике.
     */
    private final StatisticsReport statistics;

    /**
     * Сценарий голосового ввода.
     */
    private final VoiceInput voice;

    /**
     * Вывод страниц списка.
     */
    private final TaskListRenderer renderer;

    /**
     * Реестр команд.
     */
    private final CommandRegistry commands;

    /**
     * Реестр состояний.
     */
    private final StateHandlerRegistry states;

    /**
     * Конструктор с системными часами.
     */
    public ResponseService() {
        this(Clock.systemDefaultZone());
    }

    /**
     * @param clock часы
     */
    public ResponseService(Clock clock) {
        this.clock = clock;
        this.parser = new DateTimeParser();
        this.buttons = new Button();
        this.sessions = new HashMap<>();
        this.renderer = new TaskListRenderer(buttons, parser);
        this.statistics = new StatisticsReport(parser);
        this.voice = new VoiceInput(buttons);
        this.commands = new CommandRegistry(clock, buttons, this);
        this.states = new StateHandlerRegistry(buttons);
        registerStates();
    }

    /**
     * Регистрирует все обработчики состояний.
     */
    private void registerStates() {
        states.register(new IdleStateHandler());
        states.register(new AddTaskWaitTextHandler(buttons));
        states.register(new AddTaskWaitDateHandler(buttons, parser));
        states.register(new AddTaskWaitTimeHandler(buttons, parser));
        states.register(new AddTaskWaitDeadlineHandler(buttons, parser));

        ShowTaskListWaitCustomDateHandler.DayShower shower = this::showDay;
        states.register(new ShowTaskListWaitCustomDateHandler(
                buttons, parser, shower));
        states.register(new DeleteTaskWaitCustomDateHandler(
                buttons, parser, shower));
        states.register(new EditTaskWaitCustomDateHandler(
                buttons, parser, shower));

        DeleteTaskWaitIdOrDateHandler.TaskChoser deleteChoser =
                this::chooseForDelete;
        states.register(new DeleteTaskWaitIdOrDateHandler(
                buttons, deleteChoser));
        states.register(new DeleteTaskWaitListNumberHandler(
                buttons, deleteChoser));

        EditTaskWaitIdOrDateHandler.TaskChoser editChoser =
                this::chooseForEdit;
        states.register(new EditTaskWaitIdOrDateHandler(
                buttons, editChoser));
        states.register(new EditTaskWaitListNumberHandler(
                buttons, editChoser));

        states.register(new EditTaskWaitNewTextHandler());
        states.register(new EditTaskWaitNewDateTimeHandler(buttons, parser));
        states.register(new EditTaskWaitNewDeadlineHandler(buttons, parser));
        states.register(new StatWaitPeriodHandler(buttons));
        states.register(new StatWaitCustomPeriodHandler(
                buttons, parser, this::showStatistics));
        states.register(new ShowDeadlineWaitIntervalHandler(
                buttons, parser, this::showDeadlines));
        states.register(new MarkDoneWaitNumbersHandler(
                State.MARK_DONE_WAIT_NUMBERS, State.MARK_DONE_WAIT_BUTTON,
                buttons, renderer));
        states.register(new MarkDoneWaitNumbersHandler(
                State.DEADLINE_MARK_WAIT_NUMBERS,
                State.DEADLINE_MARK_WAIT_BUTTON, buttons, renderer));
        states.register(new RemindingWaitChoiceHandler());
    }

    /* ==================== обработка сообщений ==================== */

    /**
     * @param chatId ID чата
     * @param text   текст сообщения
     * @return ответы бота
     */
    public synchronized List<BotResponse> handleMessage(long chatId, String text) {
        UserSession session = session(chatId);

        Optional<String> command = commands.resolve(text);
        if (command.isPresent()) {
            session.reset();
            return commands.execute(command.get(), session)
                    .orElseGet(() -> List.of(
                            new BotResponse(Messages.UNKNOWN)));
        }
        return states.handle(session.getState(), session, text);
    }

    /**
     * @param chatId     ID чата
     * @param recognized распознанный текст голосового сообщения
     * @return ответы бота
     */
    public synchronized List<BotResponse> handleVoiceText(long chatId,
                                                          String recognized) {
        return voice.onText(session(chatId), recognized);
    }

    /**
     * @param chatId  ID чата
     * @param problem что пошло не так, текст для пользователя
     * @return ответы бота
     */
    public synchronized List<BotResponse> handleVoiceError(long chatId,
                                                           String problem) {
        return voice.onError(session(chatId), problem);
    }

    /**
     * @param chatId   ID чата
     * @param actionId идентификатор кнопки
     * @return ответы бота
     */
    public synchronized List<BotResponse> handleAction(long chatId,
                                                       String actionId) {
        UserSession session = session(chatId);

        // Динамические action‑id напоминаний — до обычного разбора enum.
        if (actionId != null) {
            if (actionId.startsWith(REMINDER_DONE_PREFIX)) {
                return handleReminderDone(session,
                        parseTaskId(actionId, REMINDER_DONE_PREFIX));
            }
            if (actionId.startsWith(REMINDER_SHOW_PREFIX)) {
                return handleReminderShow(session,
                        parseTaskId(actionId, REMINDER_SHOW_PREFIX));
            }
        }

        Optional<ButtonAction> maybeAction = buttons.fromId(actionId);
        if (maybeAction.isEmpty()) {
            return List.of(new BotResponse(Messages.STALE));
        }
        return handleAction(session, maybeAction.get());
    }

    /**
     * Внутренний обработчик действия кнопки по текущему состоянию.
     *
     * @param session сессия
     * @param action  действие
     * @return ответы бота
     */
    private List<BotResponse> handleAction(UserSession session,
                                           ButtonAction action) {
        State state = session.getState();

        if (action == ButtonAction.CANCEL && state != State.IDLE) {
            session.reset();
            return List.of(new BotResponse(Messages.CANCELLED));
        }
        if (action == ButtonAction.PREV_PAGE
                || action == ButtonAction.NEXT_PAGE
                || action == ButtonAction.PAGE_INFO) {
            return handlePage(session, action);
        }
        return switch (state) {
            case REMINDING_WAIT_CHOICE -> handleRemindChoice(session, action);
            case ADD_TASK_ASK_TIME -> handleAskTime(session, action);
            case ADD_TASK_ASK_DEADLINE -> handleAskDeadline(session, action);
            case EDIT_TASK_WAIT_FIELD -> handleEditField(session, action);
            case MARK_DONE_WAIT_BUTTON, MARK_DONE_WAIT_NUMBERS ->
                    handleMarkDoneButton(session, action,
                            State.MARK_DONE_WAIT_NUMBERS);
            case DEADLINE_MARK_WAIT_BUTTON, DEADLINE_MARK_WAIT_NUMBERS ->
                    handleMarkDoneButton(session, action,
                            State.DEADLINE_MARK_WAIT_NUMBERS);
            case STAT_WAIT_PERIOD -> handleStatPeriod(session, action);
            case ADD_TASK_WAIT_TEXT -> action == ButtonAction.RECORD_VOICE
                    ? ask(session, State.ADD_TASK_WAIT_VOICE,
                    buttons.cancel(Messages.ASK_VOICE))
                    : List.of(new BotResponse(Messages.STALE));
            case ADD_TASK_CONFIRM_VOICE -> handleVoiceConfirm(session, action);
            case SHOW_DEADLINE_WAIT_INTERVAL ->
                    handleInterval(session, action);
            case DELETE_TASK_CONFIRM -> handleDeleteConfirm(session, action);
            case SHOW_TASKLIST_WAIT_DATE,
                 DELETE_TASK_WAIT_ID_OR_DATE,
                 EDIT_TASK_WAIT_ID_OR_DATE -> handleDayChoice(session, action);
            default -> List.of(new BotResponse(Messages.STALE));
        };
    }

    /**
     * Обрабатывает нажатие кнопки настройки напоминания.
     *
     * @param session сессия
     * @param action  действие кнопки
     * @return подтверждение настройки или отключения
     */
    private List<BotResponse> handleRemindChoice(UserSession session,
                                                 ButtonAction action) {
        ReminderOption option = switch (action) {
            case REMIND_1_HOUR -> ReminderOption.ONE_HOUR;
            case REMIND_1_DAY -> ReminderOption.ONE_DAY;
            case REMIND_1_WEEK -> ReminderOption.ONE_WEEK;
            case REMIND_OFF -> ReminderOption.OFF;
            default -> null;
        };
        if (option == null) {
            return List.of(new BotResponse(Messages.STALE));
        }
        session.setReminderOption(option);
        session.clearNotified();
        session.reset();
        String message = switch (option) {
            case ONE_HOUR -> Messages.REMINDING_HOUR_SET;
            case ONE_DAY -> Messages.REMINDING_DAY_SET;
            case ONE_WEEK -> Messages.REMINDING_WEEK_SET;
            case OFF -> Messages.REMINDING_OFF;
        };
        return List.of(new BotResponse(message));
    }

    /**
     * Извлекает ID задачи из динамического action‑id.
     *
     * @param actionId строка вида "PREFIX:id"
     * @param prefix   префикс
     * @return ID задачи или {@code null}, если не удалось разобрать
     */
    private Integer parseTaskId(String actionId, String prefix) {
        try {
            return Integer.parseInt(actionId.substring(prefix.length()));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Обрабатывает кнопку «Выполнено» в напоминании.
     *
     * @param session сессия
     * @param taskId  ID задачи
     * @return подтверждение или сообщение об ошибке
     */
    private List<BotResponse> handleReminderDone(UserSession session,
                                                 Integer taskId) {
        if (taskId == null) {
            return List.of(new BotResponse(Messages.STALE));
        }
        try {
            session.getStorage().markTaskDone(taskId);
            return List.of(new BotResponse("✅ Задача отмечена выполненной."));
        } catch (TaskNotFoundException e) {
            return List.of(new BotResponse(Messages.NOT_FOUND));
        }
    }

    /**
     * Обрабатывает кнопку «Показать задачу» в напоминании.
     *
     * @param session сессия
     * @param taskId  ID задачи
     * @return карточка задачи с кнопкой «Выполнено» или сообщение об ошибке
     */
    private List<BotResponse> handleReminderShow(UserSession session,
                                                 Integer taskId) {
        if (taskId == null) {
            return List.of(new BotResponse(Messages.STALE));
        }
        Optional<Task> taskOpt = session.getStorage().getTaskById(taskId);
        if (taskOpt.isEmpty()) {
            return List.of(new BotResponse(Messages.NOT_FOUND));
        }
        Task task = taskOpt.get();
        StringBuilder text = new StringBuilder("📌 Задача: ")
                .append(task.getText());
        text.append("\nДата: ").append(parser.format(task.getDate()));
        if (task.getStartTime() != null) {
            text.append(" ").append(task.getStartTime());
        }
        text.append("\nДедлайн: ");
        if (task.getDeadlineDate() != null) {
            text.append(parser.format(task.getDeadlineDate()));
            if (task.getDeadlineTime() != null) {
                text.append(" ").append(task.getDeadlineTime());
            }
        } else {
            text.append("не задан");
        }
        text.append("\nСтатус: ")
                .append(task.isDone() ? "✅ выполнено" : "⭕ не выполнено");

        if (task.isDone()) {
            return List.of(new BotResponse(text.toString()));
        }
        List<List<ResponseButton>> keyboard = List.of(List.of(
                new ResponseButton("Выполнено",
                        REMINDER_DONE_PREFIX + task.getId()),
                new ResponseButton(ButtonAction.CANCEL.label(),
                        ButtonAction.CANCEL.id())));
        return List.of(new BotResponse(text.toString(), keyboard));
    }

    /**
     * Возвращает напоминания, которые уже пора отправить.
     * Идемпотентен по отношению к повторным вызовам: отправленные
     * задачи помечаются в сессии.
     *
     * @return карта chatId → ответы; если у пользователя несколько
     *         «сработавших» задач, все они будут в одном списке
     */
    public synchronized Map<Long, List<BotResponse>> collectDueReminders() {
        Map<Long, List<BotResponse>> result = new LinkedHashMap<>();
        LocalDateTime now = LocalDateTime.now(clock);

        for (Map.Entry<Long, UserSession> entry : sessions.entrySet()) {
            UserSession session = entry.getValue();
            ReminderOption option = session.getReminderOption();
            if (option == ReminderOption.OFF) {
                continue;
            }
            for (Task task : session.getStorage().getTasksWithDeadline()) {
                if (task.isDone() || session.isNotified(task.getId())) {
                    continue;
                }
                LocalDateTime deadline = deadlineOf(task);
                if (deadline == null || !deadline.isAfter(now)) {
                    continue;
                }
                LocalDateTime remindAt = deadline.minus(option.getOffset());
                if (remindAt.isAfter(now)) {
                    continue;
                }
                List<BotResponse> responses =
                        buildReminderMessages(task, deadline, now);
                result.computeIfAbsent(entry.getKey(), key -> new ArrayList<>())
                        .addAll(responses);
                session.markNotified(task.getId());
            }
        }
        return result;
    }

    /**
     * @param task задача
     * @return дата+время дедлайна или {@code null}, если дедлайна нет;
     *         если время не задано — 23:59 даты дедлайна
     */
    private LocalDateTime deadlineOf(Task task) {
        if (task.getDeadlineDate() == null) {
            return null;
        }
        LocalTime time = task.getDeadlineTime() != null
                ? task.getDeadlineTime()
                : LocalTime.of(23, 59);
        return LocalDateTime.of(task.getDeadlineDate(), time);
    }

    /**
     * Формирует текст и клавиатуру напоминания.
     *
     * @param task     задача
     * @param deadline момент дедлайна
     * @param now      текущий момент
     * @return список с одним ответом
     */
    private List<BotResponse> buildReminderMessages(Task task,
                                                    LocalDateTime deadline,
                                                    LocalDateTime now) {
        String deadlineStr = parser.format(task.getDeadlineDate());
        if (task.getDeadlineTime() != null) {
            deadlineStr += " " + task.getDeadlineTime();
        }
        Duration remaining = Duration.between(now, deadline);
        String text = "⏰ Напоминание о задаче!\n"
                + "Задача: " + task.getText() + "\n"
                + "Дедлайн: " + deadlineStr + "\n"
                + "До окончания дедлайна: " + formatRemaining(remaining) + ".";

        List<List<ResponseButton>> keyboard = List.of(List.of(
                new ResponseButton("Выполнено",
                        REMINDER_DONE_PREFIX + task.getId()),
                new ResponseButton("Показать задачу",
                        REMINDER_SHOW_PREFIX + task.getId())));
        return List.of(new BotResponse(text, keyboard));
    }

    /**
     * @param duration остаток до дедлайна
     * @return человекочитаемая строка (минуты/часы/дни/недели)
     */
    private String formatRemaining(Duration duration) {
        long totalMinutes = Math.max(0, duration.toMinutes());
        if (totalMinutes < 60) {
            return plural(totalMinutes, "минута", "минуты", "минут");
        }
        long hours = totalMinutes / 60;
        if (hours < 24) {
            return plural(hours, "час", "часа", "часов");
        }
        long days = hours / 24;
        if (days < 7) {
            return plural(days, "день", "дня", "дней");
        }
        long weeks = days / 7;
        return plural(weeks, "неделя", "недели", "недель");
    }

    /**
     * Склонение существительного по числу.
     *
     * @param n    число
     * @param one  форма для 1
     * @param few  форма для 2–4
     * @param many форма для 5+
     * @return строка "N слово"
     */
    private String plural(long n, String one, String few, String many) {
        long mod10 = n % 10;
        long mod100 = n % 100;
        String word;
        if (mod10 == 1 && mod100 != 11) {
            word = one;
        } else if (mod10 >= 2 && mod10 <= 4
                && (mod100 < 10 || mod100 >= 20)) {
            word = few;
        } else {
            word = many;
        }
        return n + " " + word;
    }

    /* ==================== существующие обработчики ==================== */

    /**
     * @param session сессия
     * @param action  действие кнопки
     * @return ответ бота
     */
    private List<BotResponse> handleAskTime(UserSession session,
                                            ButtonAction action) {
        if (action == ButtonAction.YES) {
            return ask(session, State.ADD_TASK_WAIT_TIME,
                    buttons.cancel(
                            "⏰ Введите рекомендуемое время начала (ЧЧ:ММ)"));
        }
        if (action == ButtonAction.NO) {
            return ask(session, State.ADD_TASK_ASK_DEADLINE,
                    buttons.yesNo("Добавить дедлайн к задаче?"));
        }
        return List.of(new BotResponse(Messages.STALE));
    }

    /**
     * @param session сессия
     * @param action  действие кнопки
     * @return ответ бота
     */
    private List<BotResponse> handleAskDeadline(UserSession session,
                                                ButtonAction action) {
        if (action == ButtonAction.YES) {
            return ask(session, State.ADD_TASK_WAIT_DEADLINE,
                    buttons.cancel("⏳ Введите дедлайн: ДД.ММ.ГГГГ ЧЧ:ММ, "
                            + "или только ДД.ММ.ГГГГ, или только ЧЧ:ММ"));
        }
        if (action == ButtonAction.NO) {
            session.commitPendingTask();
            return List.of(new BotResponse(Messages.TASK_ADDED));
        }
        return List.of(new BotResponse(Messages.STALE));
    }

    /**
     * @param session сессия
     * @param action  действие кнопки
     * @return ответ бота
     */
    private List<BotResponse> handleEditField(UserSession session,
                                              ButtonAction action) {
        return switch (action) {
            case EDIT_TEXT -> ask(session, State.EDIT_TASK_WAIT_NEW_TEXT,
                    buttons.cancel("Введите новый текст"));
            case EDIT_DATETIME -> ask(session, State.EDIT_TASK_WAIT_NEW_DATETIME,
                    buttons.cancel("Введите новую дату и/или время "
                            + "(ДД.ММ.ГГГГ ЧЧ:ММ)"));
            case EDIT_DEADLINE -> ask(session, State.EDIT_TASK_WAIT_NEW_DEADLINE,
                    buttons.cancel("Введите новый дедлайн (ДД.ММ.ГГГГ ЧЧ:ММ) "
                            + "или только его часть"));
            default -> List.of(new BotResponse(Messages.STALE));
        };
    }

    /**
     * @param session сессия
     * @param action  действие кнопки
     * @param next    состояние после нажатия
     * @return ответ бота
     */
    private List<BotResponse> handleMarkDoneButton(UserSession session,
                                                   ButtonAction action,
                                                   State next) {
        if (action != ButtonAction.MARK_DONE) {
            return List.of(new BotResponse(Messages.STALE));
        }
        return ask(session, next, buttons.cancel(Messages.ASK_DONE));
    }

    /**
     * @param session сессия
     * @param action  действие кнопки
     * @return страница списка
     */
    private List<BotResponse> handlePage(UserSession session,
                                         ButtonAction action) {
        Optional<TaskListView> view = session.getListView();
        if (view.isEmpty()) {
            return List.of(new BotResponse(Messages.STALE));
        }
        if (action == ButtonAction.PREV_PAGE) {
            view.get().previousPage();
        } else if (action == ButtonAction.NEXT_PAGE) {
            view.get().nextPage();
        }
        return List.of(renderer.render(session));
    }

    /**
     * @param session сессия
     * @param action  действие кнопки
     * @return ответ бота
     */
    private List<BotResponse> handleStatPeriod(UserSession session,
                                               ButtonAction action) {
        LocalDate today = LocalDate.now(clock);
        return switch (action) {
            case STAT_TODAY -> showStatistics(session, today, today);
            case STAT_LAST_7_DAYS ->
                    showStatistics(session, today.minusDays(6), today);
            case STAT_THIS_MONTH -> showStatistics(session,
                    today.withDayOfMonth(1),
                    today.withDayOfMonth(today.lengthOfMonth()));
            case STAT_CUSTOM_PERIOD -> ask(session,
                    State.STAT_WAIT_CUSTOM_PERIOD,
                    buttons.cancel(Messages.ASK_STAT_INTERVAL));
            default -> List.of(new BotResponse(Messages.STALE));
        };
    }

    /**
     * @param session сессия
     * @param from    первая дата
     * @param to      последняя дата
     * @return отчет
     */
    private List<BotResponse> showStatistics(UserSession session,
                                             LocalDate from, LocalDate to) {
        String report = statistics.build(
                session.getStorage().getTasksByDateRange(from, to),
                from, to, LocalDateTime.now(clock));
        session.reset();
        return List.of(new BotResponse(report));
    }

    /**
     * @param session сессия
     * @param action  действие кнопки
     * @return ответ бота
     */
    private List<BotResponse> handleVoiceConfirm(UserSession session,
                                                 ButtonAction action) {
        if (action == ButtonAction.YES) {
            return ask(session, State.ADD_TASK_WAIT_DATE,
                    buttons.cancel(Messages.ASK_DATE));
        }
        if (action == ButtonAction.NO) {
            return ask(session, State.ADD_TASK_WAIT_VOICE,
                    buttons.cancel(Messages.ASK_VOICE));
        }
        return List.of(new BotResponse(Messages.STALE));
    }

    /**
     * @param session сессия
     * @param action  действие кнопки
     * @return ответ бота
     */
    private List<BotResponse> handleInterval(UserSession session,
                                             ButtonAction action) {
        LocalDate today = LocalDate.now(clock);
        return switch (action) {
            case WEEK -> showDeadlines(session, today, today.plusDays(6));
            case TWO_WEEKS -> showDeadlines(session, today, today.plusDays(13));
            case MONTH -> showDeadlines(session, today, today.plusMonths(1));
            default -> List.of(new BotResponse(Messages.STALE));
        };
    }

    /**
     * @param session сессия
     * @param from    первая дата
     * @param to      последняя дата
     * @return список задач с дедлайном или сообщение об отсутствии
     */
    private List<BotResponse> showDeadlines(UserSession session,
                                            LocalDate from, LocalDate to) {
        List<Task> tasks = session.getStorage().getTasksWithDeadline(from, to);
        if (tasks.isEmpty()) {
            session.reset();
            return List.of(new BotResponse("📋 На интервале "
                    + parser.format(from) + "-" + parser.format(to)
                    + " задач с дедлайном нет."));
        }
        session.setListView(new TaskListView(String.format(
                Messages.DEADLINE_LIST_HEADER,
                parser.format(from), parser.format(to)), tasks));
        session.setState(State.DEADLINE_MARK_WAIT_BUTTON);
        return List.of(renderer.render(session));
    }

    /**
     * @param session сессия
     * @param action  действие кнопки
     * @return результат удаления
     */
    private List<BotResponse> handleDeleteConfirm(UserSession session,
                                                  ButtonAction action) {
        if (action != ButtonAction.DELETE_CONFIRM) {
            return List.of(new BotResponse(Messages.STALE));
        }
        try {
            session.getStorage().deleteTask(session.getPendingTaskId());
            session.reset();
            return List.of(new BotResponse(Messages.TASK_DELETED));
        } catch (TaskNotFoundException e) {
            session.reset();
            return List.of(new BotResponse(Messages.NOT_FOUND));
        }
    }

    /**
     * @param session сессия
     * @param action  действие кнопки
     * @return ответ бота
     */
    private List<BotResponse> handleDayChoice(UserSession session,
                                              ButtonAction action) {
        if (action == ButtonAction.ONLY_DEADLINE
                && session.getState() == State.SHOW_TASKLIST_WAIT_DATE) {
            return ask(session, State.SHOW_DEADLINE_WAIT_INTERVAL,
                    buttons.intervalChoice(Messages.ASK_INTERVAL));
        }
        Flow flow = flowOf(session.getState()).orElse(Flow.SHOW);
        return switch (action) {
            case TODAY -> showDay(session, LocalDate.now(clock), flow);
            case TOMORROW -> showDay(session,
                    LocalDate.now(clock).plusDays(1), flow);
            case CUSTOM_DATE -> ask(session, customDateState(flow),
                    buttons.cancel("Введите дату (ДД.ММ.ГГГГ)"));
            default -> List.of(new BotResponse(Messages.STALE));
        };
    }

    /**
     * @param flow контекст
     * @return состояние ожидания произвольной даты
     */
    private State customDateState(Flow flow) {
        return switch (flow) {
            case SHOW -> State.SHOW_TASKLIST_WAIT_CUSTOM_DATE;
            case DELETE -> State.DELETE_TASK_WAIT_CUSTOM_DATE;
            case EDIT, MARK_DONE -> State.EDIT_TASK_WAIT_CUSTOM_DATE;
        };
    }

    /**
     * @param session сессия
     * @param task    задача
     * @return вопрос подтверждения удаления
     */
    private List<BotResponse> chooseForDelete(UserSession session, Task task) {
        session.setPendingTaskId(task.getId());
        return ask(session, State.DELETE_TASK_CONFIRM,
                buttons.deleteConfirm(
                        "Удалить задачу «" + task.getText() + "» ?"));
    }

    /**
     * @param session сессия
     * @param task    задача
     * @return вопрос о том, что менять
     */
    private List<BotResponse> chooseForEdit(UserSession session, Task task) {
        session.setPendingTaskId(task.getId());
        return ask(session, State.EDIT_TASK_WAIT_FIELD,
                buttons.editField("Что изменить?"));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<BotResponse> ask(UserSession session, State next,
                                 BotResponse message) {
        session.setState(next);
        return List.of(message);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<BotResponse> showDay(UserSession session, LocalDate date,
                                     Flow flow) {
        List<Task> tasks = session.getStorage().getTasksByDate(date);
        String day = parser.format(date);

        if (tasks.isEmpty()) {
            session.reset();
            return List.of(new BotResponse("📋 На " + day + " задач нет."));
        }

        session.setSelectedDate(date);
        session.setListView(new TaskListView(
                String.format(Messages.LIST_HEADER, day), tasks));
        session.setState(switch (flow) {
            case SHOW, MARK_DONE -> State.MARK_DONE_WAIT_BUTTON;
            case DELETE -> State.DELETE_TASK_WAIT_LIST_NUMBER;
            case EDIT -> State.EDIT_TASK_WAIT_LIST_NUMBER;
        });
        return List.of(renderer.render(session));
    }

    /**
     * @param state состояние
     * @return контекст сценария, если состояние принадлежит одному из известных
     */
    private Optional<Flow> flowOf(State state) {
        String name = state.name();
        if (name.startsWith("SHOW")) {
            return Optional.of(Flow.SHOW);
        }
        if (name.startsWith("DELETE")) {
            return Optional.of(Flow.DELETE);
        }
        if (name.startsWith("MARK")) {
            return Optional.of(Flow.MARK_DONE);
        }
        if (name.startsWith("EDIT")) {
            return Optional.of(Flow.EDIT);
        }
        return Optional.empty();
    }

    /**
     * @param chatId ID чата
     * @return сессия пользователя (создаётся при первом обращении)
     */
    private UserSession session(long chatId) {
        return sessions.computeIfAbsent(chatId,
                id -> new UserSession(new TaskStorage()));
    }
}