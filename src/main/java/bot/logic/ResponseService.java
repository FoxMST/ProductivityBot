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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Диспетчер: маршрутизирует команды и состояния
 */
public class ResponseService implements CommandRegistry.CommandRouter {

    /**
     * Часы для текущей даты.
     */
    private final Clock clock;
    /**
     * Разбор и форматирование даты и времени.
     */
    private final DateTimeParser parser;
    /**
     * Ответы с кнопками.
     */
    private final Button buttons;
    /**
     * Сессии пользователей по ID чата.
     */
    private final Map<Long, UserSession> sessions;
    /**
     * Хранилище задач.
     */
    private final TaskStorage storage;
    /**
     * Сохранение черновиков.
     */
    private final DraftSaver saver;
    /**
     * Реестр команд.
     */
    private final CommandRegistry commands;
    /**
     * Реестр обработчиков состояний.
     */
    private final StateHandlerRegistry states;

    /**
     * Создает сервис с системными часами.
     */
    public ResponseService() {

        this(Clock.systemDefaultZone());
    }

    /**
     * Создает сервис с системными часами.
     *
     * @param clock часы
     */
    public ResponseService(Clock clock) {
        this.clock = clock;
        this.parser = new DateTimeParser();
        this.buttons = new Button();
        this.sessions = new HashMap<>();
        this.storage = new TaskStorage();
        this.saver = new DraftSaver(storage);
        this.commands = new CommandRegistry(clock, buttons, this);
        this.states = new StateHandlerRegistry(buttons);
        registerStates();
    }

    /**
     * Регистрирует обработчики всех состояний.
     */
    private void registerStates() {
        states.register(new IdleStateHandler());
        states.register(new AddTaskWaitTextHandler(buttons));
        states.register(new AddTaskWaitDateHandler(buttons, parser));
        states.register(new AddTaskWaitTimeHandler(buttons, parser));
        states.register(new AddTaskWaitDeadlineHandler(buttons, parser, saver));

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
                buttons, deleteChoser, storage));
        states.register(new DeleteTaskWaitListNumberHandler(
                buttons, deleteChoser, storage));

        EditTaskWaitIdOrDateHandler.TaskChoser editChoser =
                this::chooseForEdit;
        states.register(new EditTaskWaitIdOrDateHandler(
                buttons, editChoser, storage));
        states.register(new EditTaskWaitListNumberHandler(
                buttons, editChoser, storage));

        states.register(new EditTaskWaitNewTextHandler(storage));
        states.register(new EditTaskWaitNewDateTimeHandler(
                buttons, parser, storage));
        states.register(new EditTaskWaitNewDeadlineHandler(
                buttons, parser, storage));
        states.register(new MarkDoneWaitNumbersHandler(buttons, storage));
    }

    /**
     * Обрабатывает текстовое сообщение.
     *
     * @param chatId ID чата
     * @param text   текст сообщения
     * @return ответы бота
     */
    public List<BotResponse> handleMessage(long chatId, String text) {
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
     * Обрабатывает нажатие кнопки.
     *
     * @param chatId   ID чата
     * @param actionId идентификатор кнопки
     * @return ответы бота
     */
    public List<BotResponse> handleAction(long chatId, String actionId) {
        UserSession session = session(chatId);
        Optional<ButtonAction> maybeAction = buttons.fromId(actionId);
        if (maybeAction.isEmpty()) {
            return List.of(new BotResponse(Messages.STALE));
        }
        return handleAction(session, maybeAction.get());
    }

    /**
     * Выбирает действие кнопки по состоянию.
     * @param session сессия
     * @param action  кнопка
     * @return ответы бота
     */
    private List<BotResponse> handleAction(UserSession session,
                                           ButtonAction action) {
        State state = session.getState();

        if (action == ButtonAction.CANCEL && state != State.IDLE) {
            session.reset();
            return List.of(new BotResponse(Messages.CANCELLED));
        }
        return switch (state) {
            case ADD_TASK_ASK_TIME -> handleAskTime(session, action);
            case ADD_TASK_ASK_DEADLINE -> handleAskDeadline(session, action);
            case EDIT_TASK_WAIT_FIELD -> handleEditField(session, action);
            case MARK_DONE_WAIT_BUTTON -> handleMarkDoneButton(session, action);
            case DELETE_TASK_CONFIRM -> handleDeleteConfirm(session, action);
            case SHOW_TASKLIST_WAIT_DATE,
                 DELETE_TASK_WAIT_ID_OR_DATE,
                 EDIT_TASK_WAIT_ID_OR_DATE -> handleDayChoice(session, action);
            default -> List.of(new BotResponse(Messages.STALE));
        };
    }

    /**
     * Ответ на вопрос о времени начала.
     * @param session сессия
     * @param action  кнопка
     * @return ответы бота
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
     * Ответ на вопрос о дедлайне.
     * @param session сессия
     * @param action  кнопка
     * @return ответы бота
     */
    private List<BotResponse> handleAskDeadline(UserSession session,
                                                ButtonAction action) {
        if (action == ButtonAction.YES) {
            return ask(session, State.ADD_TASK_WAIT_DEADLINE,
                    buttons.cancel("⏳ Введите дедлайн: ДД.ММ.ГГГГ ЧЧ:ММ, "
                            + "или только ДД.ММ.ГГГГ, или только ЧЧ:ММ"));
        }
        if (action == ButtonAction.NO) {
            saver.save(session);
            return List.of(new BotResponse(Messages.TASK_ADDED));
        }
        return List.of(new BotResponse(Messages.STALE));
    }

    /**
     * Выбор изменяемого поля.
     * @param session сессия
     * @param action  кнопка
     * @return ответы бота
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
     * Начинает пометку выполненных.
     * @param session сессия
     * @param action  кнопка
     * @return ответы бота
     */
    private List<BotResponse> handleMarkDoneButton(UserSession session,
                                                   ButtonAction action) {
        if (action != ButtonAction.MARK_DONE) {
            return List.of(new BotResponse(Messages.STALE));
        }
        return ask(session, State.MARK_DONE_WAIT_NUMBERS,
                buttons.cancel("Выберите номер/номера задач в списке, "
                        + "которые необходимо пометить выполненными. "
                        + "Если задач несколько, введите номера через пробел."));
    }

    /**
     * Удаляет задачу после подтверждения.
     * @param session сессия
     * @param action  кнопка
     * @return ответы бота
     */
    private List<BotResponse> handleDeleteConfirm(UserSession session,
                                                  ButtonAction action) {
        if (action != ButtonAction.DELETE_CONFIRM) {
            return List.of(new BotResponse(Messages.STALE));
        }
        try {
            storage.deleteTask(session.getChatId(),
                    session.getPendingTaskId());
            session.reset();
            return List.of(new BotResponse(Messages.TASK_DELETED));
        } catch (TaskNotFoundException e) {
            session.reset();
            return List.of(new BotResponse(Messages.NOT_FOUND));
        }
    }

    /**
     * Обрабатывает выбор дня.
     * @param session сессия
     * @param action  кнопка
     * @return ответы бота
     */
    private List<BotResponse> handleDayChoice(UserSession session,
                                              ButtonAction action) {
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
     * Определяет состояние ввода даты.
     * @param flow сценарий
     * @return состояние
     */
    private State customDateState(Flow flow) {
        return switch (flow) {
            case SHOW -> State.SHOW_TASKLIST_WAIT_CUSTOM_DATE;
            case DELETE -> State.DELETE_TASK_WAIT_CUSTOM_DATE;
            case EDIT, MARK_DONE -> State.EDIT_TASK_WAIT_CUSTOM_DATE;
        };
    }

    /**
     * Просит подтвердить удаление задачи.
     * @param session сессия
     * @param task    задача
     * @return ответы бота
     */
    private List<BotResponse> chooseForDelete(UserSession session, Task task) {
        session.setPendingTaskId(task.getId());
        return ask(session, State.DELETE_TASK_CONFIRM,
                buttons.deleteConfirm(
                        "Удалить задачу «" + task.getText() + "» ?"));
    }

    /**
     * Спрашивает, что изменить в задаче.
     * @param session сессия
     * @param task    задача
     * @return ответы бота
     */
    private List<BotResponse> chooseForEdit(UserSession session, Task task) {
        session.setPendingTaskId(task.getId());
        return ask(session, State.EDIT_TASK_WAIT_FIELD,
                buttons.editField("Что изменить?"));
    }

    /**
     * Переводит диалог в новое состояние и задает вопрос.
     * @param session сессия
     * @param next    новое состояние
     * @param message сообщение
     * @return ответы бота
     */
    @Override
    public List<BotResponse> ask(UserSession session, State next,
                                 BotResponse message) {
        session.setState(next);
        return List.of(message);
    }

    /**
     * Показывает задачи за день.
     * @param session сессия
     * @param date    дата
     * @param flow    сценарий
     * @return ответы бота
     */
    @Override
    public List<BotResponse> showDay(UserSession session, LocalDate date,
                                     Flow flow) {
        List<Task> tasks = storage.getTasksByDate(
                session.getChatId(), date);
        String day = parser.format(date);

        if (tasks.isEmpty()) {
            session.reset();
            if (flow == Flow.MARK_DONE) {
                return List.of(new BotResponse(
                        "📋 На " + day + " нет невыполненных задач."));
            }
            return List.of(new BotResponse(
                    "📋 На " + day + " задач нет."));
        }

        List<Task> displayTasks = tasks.stream()
                .filter(task -> flow != Flow.MARK_DONE || !task.isDone())
                .toList();

        if (displayTasks.isEmpty() && flow == Flow.MARK_DONE) {
            session.reset();
            return List.of(new BotResponse(
                    "📋 На " + day + " нет невыполненных задач."));
        }

        String header = String.format(Messages.LIST_HEADER, day);
        String body = IntStream.range(0, displayTasks.size())
                .mapToObj(i -> formatTask(displayTasks.get(i), i + 1))
                .collect(Collectors.joining("\n"));

        session.setSelectedDate(date);

        if (flow == Flow.SHOW || flow == Flow.MARK_DONE) {
            session.setState(State.MARK_DONE_WAIT_BUTTON);
            return List.of(buttons.markDone(header + "\n" + body));
        }

        boolean delete = flow == Flow.DELETE;
        session.setState(delete
                ? State.DELETE_TASK_WAIT_LIST_NUMBER
                : State.EDIT_TASK_WAIT_LIST_NUMBER);
        return List.of(
                new BotResponse(header + "\n" + body),
                buttons.cancel("Напишите номер задачи, которую хотите "
                        + (delete ? "удалить." : "изменить.")));
    }

    /**
     * Формирует строку задачи для списка.
     * @param task   задача
     * @param number номер в списке
     * @return строка списка
     */
    private String formatTask(Task task, int number) {
        String startTime = task.getStartTime() != null
                ? " " + task.getStartTime()
                : "";
        String deadline = "";
        if (task.getDeadlineDate() != null) {
            deadline = " → дедлайн " + parser.format(task.getDeadlineDate());
            if (task.getDeadlineTime() != null) {
                deadline += " " + task.getDeadlineTime();
            }
        }
        String status = task.isDone() ? "✅" : "⭕";
        return String.format("%d. %s - %d - %s%s%s - %s",
                number, task.getText(), task.getId(),
                parser.format(task.getDate()), startTime, deadline, status);
    }

    /**
     * Определяет сценарий по состоянию.
     * @param state состояние
     * @return сценарий, если есть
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
     * Находит или создает сессию чата.
     * @param chatId ID чата
     * @return сессия
     */
    private UserSession session(long chatId) {
        return sessions.computeIfAbsent(chatId,
                UserSession::new);
    }
}