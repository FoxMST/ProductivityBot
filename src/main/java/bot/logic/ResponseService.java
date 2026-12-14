package bot.logic;

import bot.logic.command.CommandRegistry;
import bot.logic.state.*;
import bot.model.*;
import bot.storage.TaskNotFoundException;
import bot.storage.TaskStorage;
import bot.ui.BotResponse;
import bot.ui.Button;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Тонкий диспетчер: маршрутизирует команды и состояния,
 * предоставляет колбэки для их обработчиков.
 */
public class ResponseService implements CommandRegistry.CommandRouter {

    private final Clock clock;
    private final DateTimeParser parser;
    private final Button buttons;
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
    private final CommandRegistry commands;
    private final StateHandlerRegistry states;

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
    }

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
    public synchronized List<BotResponse> handleAction(long chatId, String actionId) {
        UserSession session = session(chatId);
        Optional<ButtonAction> maybeAction = buttons.fromId(actionId);
        if (maybeAction.isEmpty()) {
            return List.of(new BotResponse(Messages.STALE));
        }
        return handleAction(session, maybeAction.get());
    }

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

    private List<BotResponse> handleMarkDoneButton(UserSession session,
                                                   ButtonAction action,
                                                   State next) {
        if (action != ButtonAction.MARK_DONE) {
            return List.of(new BotResponse(Messages.STALE));
        }
        return ask(session, next, buttons.cancel(Messages.ASK_DONE));
    }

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

    private List<BotResponse> showStatistics(UserSession session,
                                             LocalDate from, LocalDate to) {
        String report = statistics.build(
                session.getStorage().getTasksByDateRange(from, to),
                from, to, LocalDateTime.now(clock));
        session.reset();
        return List.of(new BotResponse(report));
    }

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

    private State customDateState(Flow flow) {
        return switch (flow) {
            case SHOW -> State.SHOW_TASKLIST_WAIT_CUSTOM_DATE;
            case DELETE -> State.DELETE_TASK_WAIT_CUSTOM_DATE;
            case EDIT, MARK_DONE -> State.EDIT_TASK_WAIT_CUSTOM_DATE;
        };
    }

    private List<BotResponse> chooseForDelete(UserSession session, Task task) {
        session.setPendingTaskId(task.getId());
        return ask(session, State.DELETE_TASK_CONFIRM,
                buttons.deleteConfirm(
                        "Удалить задачу «" + task.getText() + "» ?"));
    }

    private List<BotResponse> chooseForEdit(UserSession session, Task task) {
        session.setPendingTaskId(task.getId());
        return ask(session, State.EDIT_TASK_WAIT_FIELD,
                buttons.editField("Что изменить?"));
    }

    @Override
    public List<BotResponse> ask(UserSession session, State next,
                                 BotResponse message) {
        session.setState(next);
        return List.of(message);
    }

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

    private UserSession session(long chatId) {
        return sessions.computeIfAbsent(chatId,
                id -> new UserSession(new TaskStorage()));
    }
}