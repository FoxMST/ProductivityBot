import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.*;

/**
 * Формирует ответы на команды и произвольные сообщения.
 * Реализует логику конечного автомата (FSM) для ведения диалогов.
 * Поддерживает пагинацию списков задач (по 10 на страницу),
 * ведение множества диалогов одновременно (сессии по chatId),
 * команду быстрого наполнения демо-задачами и команду статистики /stat.
 */
public class ResponseService {

    /**
     * Количество задач на одной странице списка.
     */
    private static final int PAGE_SIZE = 10;

    /**
     * Название демо-команды для быстрого наполнения задач.
     */
    private static final String DEMO_COMMAND = "/demo_fill";

    /**
     * Сколько демо-задач создаётся за один вызов {@link #DEMO_COMMAND}.
     */
    private static final int DEMO_TASK_COUNT = 25;

    /**
     * Приветственное сообщение.
     */
    private static final String START_MESSAGE = "👋 Привет! Я бот-продуктивность.\n"
            + "Напиши /help, чтобы увидеть команды.";

    /**
     * Текст справки со списком всех команд.
     */
    private static final String HELP_MESSAGE = "📖 Доступные команды:\n"
            + "/start — начать\n"
            + "/help — справка\n"
            + "/add_task — добавить задачу\n"
            + "/show_tasklist — показать задачи за день\n"
            + "/edit_task — изменить задачу\n"
            + "/delete_task — удалить задачу\n"
            + "/mark_as_done — отметить выполненные на сегодня\n"
            + "/stat — статистика выполнения задач\n"
            + "/demo_fill — заполнить демо-задачами (для проверки пагинации)\n"
            + "Во время любой команды можно нажать ❌ Отмена.\n"
            + "Просто напиши что-нибудь — я повторю.";

    /**
     * Сообщение при отмене текущего действия.
     */
    private static final String CANCEL_MESSAGE = "Черновик задачи удален. Введите любую команду.";

    /**
     * Сообщение, если нажата устаревшая кнопка.
     */
    private static final String STALE_MESSAGE = "Это действие уже недоступно. Введите любую команду.";

    /**
     * Сообщение об ошибке формата даты.
     */
    private static final String BAD_DATE_MESSAGE = "❌ Неправильный формат. Введите ДД.ММ.ГГГГ";

    /**
     * Сообщение об ошибке формата времени.
     */
    private static final String BAD_TIME_MESSAGE = "❌ Неправильный формат. Введите ЧЧ:ММ";

    /**
     * Сообщение, если задача не найдена.
     */
    private static final String NOT_FOUND_MESSAGE = "❌ Задача не найдена.";

    /**
     * Запрос интервала дат для списка задач с дедлайном.
     */
    private static final String ASK_INTERVAL_MESSAGE =
            "Введите интервал в формате ДД.ММ.ГГГГ-ДД.ММ.ГГГГ, чтобы показать "
                    + "задачи с дедлайном за этот период, или выберите диапазон кнопкой:";

    /**
     * Сообщение об ошибке формата интервала дат.
     */
    private static final String BAD_INTERVAL_MESSAGE =
            "❌ Неправильный формат. Введите ДД.ММ.ГГГГ-ДД.ММ.ГГГГ "
                    + "(начало не позже конца) или выберите диапазон кнопкой:";

    /**
     * Запрос даты новой задачи.
     */
    private static final String ASK_DATE_MESSAGE = "📅 Введите дату задачи (ДД.ММ.ГГГГ)";

    /**
     * Просьба отправить голосовое сообщение.
     */
    private static final String ASK_VOICE_MESSAGE = "🎙️ Отправьте голосовое сообщение";

    /**
     * Подсказка, если голосовое сообщение пришло не вовремя.
     */
    private static final String VOICE_NOT_EXPECTED_MESSAGE =
            "🎙️ Голосовое сообщение принимается при добавлении задачи: "
                    + "введите /add_task и нажмите «Записать голосовое сообщение».";

    /**
     * Сообщение, если в голосовом сообщении не нашлось речи.
     */
    private static final String VOICE_NO_SPEECH_MESSAGE =
            "🎙️ Не удалось разобрать речь. Отправьте голосовое сообщение еще раз:";

    /**
     * Запрос номеров задач для пометки выполненными.
     */
    private static final String ASK_DONE_MESSAGE =
            "Выберите номер/номера задач в списке, которые необходимо "
                    + "пометить выполненными. Если задач несколько введите "
                    + "номера через пробел.";

    /**
     * Запрос интервала дат для произвольного периода статистики.
     */
    private static final String ASK_STAT_INTERVAL_MESSAGE =
            "Введите интервал в формате ДД.ММ.ГГГГ-ДД.ММ.ГГГГ, "
                    + "чтобы показать статистику за этот период";

    /**
     * Сообщение об ошибке формата даты статистики.
     */
    private static final String BAD_STAT_DATE_MESSAGE =
            "❌ Неправильный формат. Введите ДД.ММ.ГГГГ-ДД.ММ.ГГГГ";

    /**
     * Сообщение об ошибке обратного интервала статистики.
     */
    private static final String BAD_STAT_RANGE_MESSAGE =
            "❌ Неправильный формат. Введите ДД.ММ.ГГГГ-ДД.ММ.ГГГГ "
                    + "(начало не позже конца)";

    /**
     * Контекст выполняемой команды.
     */
    private enum Flow {
        /**
         * Просмотр списка задач.
         */
        SHOW,
        /**
         * Удаление задачи.
         */
        DELETE,
        /**
         * Редактирование задачи.
         */
        EDIT,
        /**
         * Пометка задач выполненными.
         */
        MARK_DONE
    }

    /**
     * Хранилище задач.
     */
    private final TaskStorage storage;
    /**
     * Часы для получения текущего времени (позволяет тестировать).
     */
    private final Clock clock;
    /**
     * Форматтер для даты.
     */
    private final DateTimeFormatter dateFormat;
    /**
     * Форматтер для времени.
     */
    private final DateTimeFormatter timeFormat;
    /**
     * Форматтер для ввода дат статистики: принимает день и месяц
     * как с ведущим нулём, так и без него (например, 07.12.2026 и 7.12.2026).
     */
    private final DateTimeFormatter statDateFormat;
    /**
     * Множество доступных текстовых команд.
     */
    private final Set<String> commands;
    /**
     * Генератор кнопок.
     */
    private final Button buttons;
    /**
     * Сессии пользователей по их chatId.
     */
    private final Map<Long, UserSession> sessions;

    /**
     * Создает сервис с системными часами и пустым хранилищем.
     */
    public ResponseService() {
        this(Clock.systemDefaultZone(), new TaskStorage());
    }

    /**
     * Создает сервис с заданными часами и хранилищем.
     *
     * @param clock   часы
     * @param storage хранилище задач
     */
    public ResponseService(Clock clock, TaskStorage storage) {
        this.clock = clock;
        this.storage = storage;
        this.dateFormat = DateTimeFormatter.ofPattern("dd.MM.uuuu").withResolverStyle(ResolverStyle.STRICT);
        this.timeFormat = DateTimeFormatter.ofPattern("HH:mm");
        this.statDateFormat = DateTimeFormatter.ofPattern("d.M.uuuu").withResolverStyle(ResolverStyle.STRICT);
        this.commands = new HashSet<>(Arrays.asList(
                "/start", "/help", "/add_task", "/show_tasklist",
                "/delete_task", "/edit_task", "/mark_as_done", "/stat",
                DEMO_COMMAND));
        this.buttons = new Button();
        this.sessions = new HashMap<>();
    }

    /**
     * Обрабатывает текстовое сообщение от пользователя.
     *
     * @param chatId ID чата пользователя
     * @param text   текст сообщения
     * @return список ответов бота
     */
    public synchronized List<BotResponse> handleMessage(long chatId, String text) {
        UserSession s = sessions.computeIfAbsent(chatId, id -> new UserSession());
        State state = s.getState();
        String command = extractCommand(text);

        if (commands.contains(command)) {
            return runCommand(command, s);
        }

        switch (state) {
            case ADD_TASK_WAIT_TEXT:
                s.setPendingText(text);
                return ask(s, State.ADD_TASK_WAIT_DATE, buttons.cancel("📅 Введите дату задачи (ДД.ММ.ГГГГ)"));
            case ADD_TASK_WAIT_DATE:
                return handleAddTaskDate(s, text);
            case ADD_TASK_WAIT_TIME:
                return handleAddTaskTime(s, text);
            case ADD_TASK_WAIT_DEADLINE:
                return handleAddTaskDeadline(s, text);
            case EDIT_TASK_WAIT_NEW_TEXT:
                try {
                    storage.updateTaskText(s.getPendingTaskId(), text);
                    return finish(s, "✅ Задача обновлена.");
                } catch (IllegalArgumentException e) {
                    return finish(s, NOT_FOUND_MESSAGE);
                }
            case EDIT_TASK_WAIT_NEW_DATETIME:
                return handleEditDateTime(s, text);
            case EDIT_TASK_WAIT_NEW_DEADLINE:
                return handleEditDeadline(s, text);
            case MARK_DONE_WAIT_NUMBERS:
            case DEADLINE_MARK_WAIT_NUMBERS:
                return handleMarkDoneNumbers(s, text);
            case SHOW_DEADLINE_WAIT_INTERVAL:
                return handleDeadlineInterval(s, text);
            case STAT_WAIT_PERIOD:
                return reply(buttons.statPeriodChoice(
                        "Выберите период кнопками или нажмите ❌ Отмена."));
            case STAT_WAIT_CUSTOM_PERIOD:
                return handleStatisticsInterval(s, text);
            case IDLE:
                return reply(new BotResponse("Вы ввели: «" + text + "»"));
            case SHOW_TASKLIST_WAIT_CUSTOM_DATE:
            case DELETE_TASK_WAIT_CUSTOM_DATE:
            case EDIT_TASK_WAIT_CUSTOM_DATE:
                return onDateInput(s, text);
            case DELETE_TASK_WAIT_ID_OR_DATE:
            case EDIT_TASK_WAIT_ID_OR_DATE:
                return onIdInput(s, text);
            case DELETE_TASK_WAIT_LIST_NUMBER:
            case EDIT_TASK_WAIT_LIST_NUMBER:
                return onNumberInput(s, text);
            default:
                return reply(buttons.cancel("Выберите действие кнопками или нажмите ❌ Отмена."));
        }
    }

    /**
     * Обрабатывает нажатие inline-кнопки.
     *
     * @param chatId   ID чата пользователя
     * @param actionId идентификатор нажатой кнопки
     * @return список ответов бота
     */
    public synchronized List<BotResponse> handleAction(long chatId, String actionId) {
        UserSession s = sessions.computeIfAbsent(chatId, id -> new UserSession());
        State state = s.getState();
        ButtonAction action = buttons.fromId(actionId);

        if (action == ButtonAction.CANCEL && state != State.IDLE) {
            return finish(s, CANCEL_MESSAGE);
        }

        if (state == State.STAT_WAIT_PERIOD && action != null) {
            LocalDate today = LocalDate.now(clock);
            if (action == ButtonAction.STAT_TODAY) {
                return showStatistics(s, today, today);
            }
            if (action == ButtonAction.STAT_LAST_7_DAYS) {
                return showStatistics(s, today.minusDays(6), today);
            }
            if (action == ButtonAction.STAT_THIS_MONTH) {
                return showStatistics(s,
                        today.withDayOfMonth(1),
                        today.withDayOfMonth(today.lengthOfMonth()));
            }
            if (action == ButtonAction.STAT_CUSTOM_PERIOD) {
                return ask(s, State.STAT_WAIT_CUSTOM_PERIOD,
                        buttons.cancel(ASK_STAT_INTERVAL_MESSAGE));
            }
        }

        if (action == ButtonAction.PREV_PAGE
                || action == ButtonAction.NEXT_PAGE
                || action == ButtonAction.PAGE_INFO) {
            if (s.getTotalPages() > 0 && !s.getDisplayedTasks().isEmpty()) {
                if (action == ButtonAction.PREV_PAGE && s.getCurrentPage() > 1) {
                    s.setCurrentPage(s.getCurrentPage() - 1);
                }
                if (action == ButtonAction.NEXT_PAGE && s.getCurrentPage() < s.getTotalPages()) {
                    s.setCurrentPage(s.getCurrentPage() + 1);
                }
                return reply(generateListResponse(s));
            }
            return reply(new BotResponse(STALE_MESSAGE));
        }

        if (state == State.ADD_TASK_ASK_TIME) {
            if (action == ButtonAction.YES) {
                return ask(s, State.ADD_TASK_WAIT_TIME,
                        buttons.cancel("⏰ Введите рекомендуемое время начала (ЧЧ:ММ)"));
            }
            if (action == ButtonAction.NO) {
                return ask(s, State.ADD_TASK_ASK_DEADLINE,
                        buttons.yesNo("Добавить дедлайн к задаче?"));
            }
        }

        if (state == State.ADD_TASK_ASK_DEADLINE) {
            if (action == ButtonAction.YES) {
                return ask(s, State.ADD_TASK_WAIT_DEADLINE,
                        buttons.cancel("⏳ Введите дедлайн: ДД.ММ.ГГГГ ЧЧ:ММ, или только ДД.ММ.ГГГГ, или только ЧЧ:ММ"));
            }
            if (action == ButtonAction.NO) {
                return createTask(s);
            }
        }

        if (state == State.EDIT_TASK_WAIT_FIELD && action != null) {
            if (action == ButtonAction.EDIT_TEXT) {
                return ask(s, State.EDIT_TASK_WAIT_NEW_TEXT, buttons.cancel("Введите новый текст"));
            }
            if (action == ButtonAction.EDIT_DATETIME) {
                return ask(s, State.EDIT_TASK_WAIT_NEW_DATETIME,
                        buttons.cancel("Введите новую дату и/или время (ДД.ММ.ГГГГ ЧЧ:ММ)"));
            }
            if (action == ButtonAction.EDIT_DEADLINE) {
                return ask(s, State.EDIT_TASK_WAIT_NEW_DEADLINE,
                        buttons.cancel("Введите новый дедлайн (ДД.ММ.ГГГГ ЧЧ:ММ) или только его часть"));
            }
        }

        if (action == ButtonAction.MARK_DONE && state == State.MARK_DONE_WAIT_BUTTON) {
            return ask(s, State.MARK_DONE_WAIT_NUMBERS, buttons.cancel(ASK_DONE_MESSAGE));
        }

        if (state == State.DELETE_TASK_CONFIRM && action == ButtonAction.DELETE_CONFIRM) {
            return deleteTask(s, s.getPendingTaskId());
        }

        if (state == State.SHOW_TASKLIST_WAIT_DATE && action == ButtonAction.ONLY_DEADLINE) {
            return ask(s, State.SHOW_DEADLINE_WAIT_INTERVAL,
                    buttons.intervalChoice(ASK_INTERVAL_MESSAGE));
        }

        if (state == State.SHOW_DEADLINE_WAIT_INTERVAL) {
            LocalDate today = LocalDate.now(clock);
            if (action == ButtonAction.WEEK) {
                return showDeadlineTasks(s, today, today.plusDays(6));
            }
            if (action == ButtonAction.TWO_WEEKS) {
                return showDeadlineTasks(s, today, today.plusDays(13));
            }
            if (action == ButtonAction.MONTH) {
                return showDeadlineTasks(s, today, today.plusMonths(1));
            }
        }

        if (state == State.DEADLINE_MARK_WAIT_BUTTON && action == ButtonAction.MARK_DONE) {
            return ask(s, State.DEADLINE_MARK_WAIT_NUMBERS, buttons.cancel(ASK_DONE_MESSAGE));
        }

        if (state == State.ADD_TASK_WAIT_TEXT && action == ButtonAction.RECORD_VOICE) {
            return ask(s, State.ADD_TASK_WAIT_VOICE, buttons.cancel(ASK_VOICE_MESSAGE));
        }

        if (state == State.ADD_TASK_CONFIRM_VOICE) {
            if (action == ButtonAction.YES) {
                return ask(s, State.ADD_TASK_WAIT_DATE,
                        buttons.cancel(ASK_DATE_MESSAGE));
            }
            if (action == ButtonAction.NO) {
                return ask(s, State.ADD_TASK_WAIT_VOICE,
                        buttons.cancel(ASK_VOICE_MESSAGE));
            }
        }

        if (isDayChoiceState(state) && action != null) {
            Flow flow = flowOf(state);
            switch (action) {
                case TODAY:
                    return showDay(s, LocalDate.now(clock), flow);
                case TOMORROW:
                    return showDay(s, LocalDate.now(clock).plusDays(1), flow);
                case CUSTOM_DATE:
                    State next = flow == Flow.SHOW
                            ? State.SHOW_TASKLIST_WAIT_CUSTOM_DATE
                            : flow == Flow.DELETE
                            ? State.DELETE_TASK_WAIT_CUSTOM_DATE
                            : State.EDIT_TASK_WAIT_CUSTOM_DATE;
                    return ask(s, next, buttons.cancel("Введите дату (ДД.ММ.ГГГГ)"));
                default:
                    break;
            }
        }

        return reply(new BotResponse(STALE_MESSAGE));
    }

    /**
     * Обрабатывает распознанный текст голосового сообщения. Принимается,
     * пока бот ждет текст новой задачи (после /add_task); в других состояниях
     * бот подсказывает, как пользоваться голосовым вводом.
     *
     * @param chatId         ID чата пользователя
     * @param recognizedText текст, распознанный из голосового сообщения
     * @return вопрос «Правильно ли сформулирована задача?» с кнопками Да/Нет/Отмена,
     * просьба записать сообщение еще раз (если речи не нашлось)
     * или подсказка (если голосовое пришло не вовремя)
     */
    public synchronized List<BotResponse> handleVoiceText(long chatId,
                                                          String recognizedText) {
        UserSession s = sessions.computeIfAbsent(chatId, id -> new UserSession());
        State state = s.getState();
        if (state != State.ADD_TASK_WAIT_TEXT && state != State.ADD_TASK_WAIT_VOICE) {
            return reply(new BotResponse(VOICE_NOT_EXPECTED_MESSAGE));
        }
        if (recognizedText == null || recognizedText.isBlank()) {
            return ask(s, State.ADD_TASK_WAIT_VOICE,
                    buttons.cancel(VOICE_NO_SPEECH_MESSAGE));
        }
        s.setPendingText(recognizedText.trim());
        return ask(s, State.ADD_TASK_CONFIRM_VOICE, buttons.yesNo(
                "🗳️ Правильно ли сформулирована задача? Если выберете нет, "
                        + "то я предложу перезаписать аудио:\n“"
                        + s.getPendingText() + "”"));
    }

    /**
     * Сообщает пользователю, что голосовое сообщение обработать не удалось
     * (слишком длинное, ошибка скачивания или распознавания). Если бот ждет
     * голосовое сообщение, состояние сохраняется, и его можно записать заново.
     *
     * @param chatId  ID чата пользователя
     * @param problem что именно пошло не так, текст для пользователя
     * @return сообщение с кнопкой отмены, а вне добавления задачи — просто сообщение
     */
    public synchronized List<BotResponse> handleVoiceError(long chatId, String problem) {
        UserSession s = sessions.computeIfAbsent(chatId, id -> new UserSession());
        State state = s.getState();
        if (state != State.ADD_TASK_WAIT_TEXT && state != State.ADD_TASK_WAIT_VOICE) {
            return reply(new BotResponse(VOICE_NOT_EXPECTED_MESSAGE));
        }
        return ask(s, State.ADD_TASK_WAIT_VOICE, buttons.cancel(
                "❌ " + problem + " Отправьте голосовое сообщение еще раз:"));
    }

    /**
     * Запускает выполнение команды.
     *
     * @param command команда
     * @param s       сессия пользователя
     * @return ответы бота
     */
    private List<BotResponse> runCommand(String command, UserSession s) {
        reset(s);
        switch (command) {
            case "/start":
                return reply(new BotResponse(START_MESSAGE));
            case "/help":
                return reply(new BotResponse(HELP_MESSAGE));
            case "/add_task":
                return ask(s, State.ADD_TASK_WAIT_TEXT,
                        buttons.textInputWithVoice("📝 Введите текст задачи"));
            case "/show_tasklist":
                return ask(s, State.SHOW_TASKLIST_WAIT_DATE,
                        buttons.showDayChoice("За какой день показать задачи?"));
            case "/delete_task":
                return ask(s, State.DELETE_TASK_WAIT_ID_OR_DATE,
                        buttons.dayChoice("Отправьте ID задачи или выберите день для удаления:"));
            case "/mark_as_done":
                return showDay(s, LocalDate.now(clock), Flow.MARK_DONE);
            case "/stat":
                return ask(s, State.STAT_WAIT_PERIOD,
                        buttons.statPeriodChoice("За какой период показать статистику?"));
            case DEMO_COMMAND:
                return fillDemoTasks(s);
            default:
                return ask(s, State.EDIT_TASK_WAIT_ID_OR_DATE,
                        buttons.dayChoice("Отправьте ID задачи или выберите день для редактирования:"));
        }
    }

    /**
     * Наполняет хранилище демонстрационными задачами на сегодняшний день.
     * Используется для быстрой проверки пагинации и списка дедлайнов
     * без ручного ввода десятков задач. Каждая третья задача получает
     * дедлайн на ближайшие дни — это позволяет также проверить
     * фильтр «⏳ Только с дедлайном».
     * <p>
     * Метод создаёт {@link #DEMO_TASK_COUNT} задач. Хранилище
     * in-memory, поэтому после перезапуска бота демо-данные исчезнут.
     *
     * @param s сессия пользователя
     * @return ответы бота
     */
    private List<BotResponse> fillDemoTasks(UserSession s) {
        LocalDate today = LocalDate.now(clock);
        for (int i = 1; i <= DEMO_TASK_COUNT; i++) {
            if (i % 3 == 0) {
                LocalDate deadlineDate = today.plusDays((i % 5) + 1);
                storage.addTask("Демо-задача " + i, today, null,
                        deadlineDate, LocalTime.of(18, 0));
            } else {
                storage.addTask("Демо-задача " + i, today);
            }
        }
        return finish(s, "✅ Добавлено " + DEMO_TASK_COUNT + " демо-задач на "
                + dateFormat.format(today) + ".\n"
                + "Откройте /show_tasklist → «Сегодня» — увидите пагинацию "
                + "и 3 страницы.\n"
                + "Кнопка «⏳ Только с дедлайном» покажет задачи с дедлайном.");
    }

    /**
     * Обрабатывает ввод даты при добавлении задачи.
     *
     * @param s    сессия
     * @param text введённый текст
     * @return ответы бота
     */
    private List<BotResponse> handleAddTaskDate(UserSession s, String text) {
        try {
            s.setSelectedDate(LocalDate.parse(text.trim(), dateFormat));
            return ask(s, State.ADD_TASK_ASK_TIME,
                    buttons.yesNo("Добавить рекомендуемое время начала?"));
        } catch (DateTimeParseException e) {
            return reply(buttons.cancel(BAD_DATE_MESSAGE));
        }
    }

    /**
     * Обрабатывает ввод времени начала.
     *
     * @param s    сессия
     * @param text введённый текст
     * @return ответы бота
     */
    private List<BotResponse> handleAddTaskTime(UserSession s, String text) {
        try {
            s.setPendingTime(LocalTime.parse(text.trim(), timeFormat));
            return ask(s, State.ADD_TASK_ASK_DEADLINE, buttons.yesNo("Добавить дедлайн к задаче?"));
        } catch (DateTimeParseException e) {
            return reply(buttons.cancel(BAD_TIME_MESSAGE));
        }
    }

    /**
     * Обрабатывает ввод дедлайна.
     *
     * @param s    сессия
     * @param text введённый текст
     * @return ответы бота
     */
    private List<BotResponse> handleAddTaskDeadline(UserSession s, String text) {
        try {
            String[] parts = text.trim().split("\\s+");
            LocalDate dDate = null;
            LocalTime dTime = null;
            for (String part : parts) {
                if (part.contains(".")) {
                    dDate = LocalDate.parse(part, dateFormat);
                } else if (part.contains(":")) {
                    dTime = LocalTime.parse(part, timeFormat);
                }
            }
            if (dDate == null && dTime != null) {
                dDate = s.getSelectedDate();
            }
            if (dDate == null && dTime == null) {
                throw new Exception("Empty input");
            }
            s.setPendingDeadlineDate(dDate);
            s.setPendingDeadlineTime(dTime);
            return createTask(s);
        } catch (Exception e) {
            return reply(buttons.cancel("❌ Ошибка. Введите ДД.ММ.ГГГГ ЧЧ:ММ, "
                    + "или только ДД.ММ.ГГГГ, или только ЧЧ:ММ"));
        }
    }

    /**
     * Сохраняет задачу из черновика.
     *
     * @param s сессия
     * @return ответы бота
     */
    private List<BotResponse> createTask(UserSession s) {
        storage.addTask(
                s.getPendingText(),
                s.getSelectedDate(),
                s.getPendingTime(),
                s.getPendingDeadlineDate(),
                s.getPendingDeadlineTime());
        return finish(s, "✅ Задача добавлена.");
    }

    /**
     * Обрабатывает редактирование даты/времени.
     *
     * @param s    сессия
     * @param text введённый текст
     * @return ответы бота
     */
    private List<BotResponse> handleEditDateTime(UserSession s, String text) {
        try {
            Task task = storage.getTaskById(s.getPendingTaskId());
            LocalDate date = task.getDate();
            LocalTime time = task.getStartTime();
            boolean changed = false;
            String[] parts = text.trim().split("\\s+");
            for (String part : parts) {
                if (part.contains(".")) {
                    date = LocalDate.parse(part, dateFormat);
                    changed = true;
                }
                if (part.contains(":")) {
                    time = LocalTime.parse(part, timeFormat);
                    changed = true;
                }
            }
            if (!changed) {
                throw new Exception("Empty input");
            }
            storage.updateTaskDateTime(s.getPendingTaskId(), date, time);
            return finish(s, "✅ Задача обновлена.");
        } catch (IllegalArgumentException e) {
            return finish(s, NOT_FOUND_MESSAGE);
        } catch (Exception e) {
            return reply(buttons.cancel("❌ Ошибка. Введите дату и/или время (ДД.ММ.ГГГГ ЧЧ:ММ)"));
        }
    }

    /**
     * Обрабатывает редактирование дедлайна.
     *
     * @param s    сессия
     * @param text введённый текст
     * @return ответы бота
     */
    private List<BotResponse> handleEditDeadline(UserSession s, String text) {
        try {
            Task task = storage.getTaskById(s.getPendingTaskId());
            LocalDate date = task.getDeadlineDate();
            LocalTime time = task.getDeadlineTime();
            boolean changed = false;
            String[] parts = text.trim().split("\\s+");
            for (String part : parts) {
                if (part.contains(".")) {
                    date = LocalDate.parse(part, dateFormat);
                    changed = true;
                }
                if (part.contains(":")) {
                    time = LocalTime.parse(part, timeFormat);
                    changed = true;
                }
            }
            if (!changed) {
                throw new Exception("Empty input");
            }
            storage.updateTaskDeadline(s.getPendingTaskId(), date, time);
            return finish(s, "✅ Задача обновлена.");
        } catch (IllegalArgumentException e) {
            return finish(s, NOT_FOUND_MESSAGE);
        } catch (Exception e) {
            return reply(buttons.cancel("❌ Ошибка. Введите дату и/или время (ДД.ММ.ГГГГ ЧЧ:ММ)"));
        }
    }

    /**
     * Помечает задачи выполненными по их номерам в показанном списке.
     * После пометки сессия остаётся в режиме списка (на той же странице),
     * чтобы пользователь сразу увидел результат: задачи с проставленными
     * отметками ✅, пагинацию и кнопку «Пометить выполненные» для
     * продолжения. Список не пересоздаётся — мутированные задачи уже
     * лежат в сессии, их {@code isDone} обновлён в хранилище.
     *
     * @param s    сессия
     * @param text номера задач через пробел
     * @return ответы бота
     */
    private List<BotResponse> handleMarkDoneNumbers(UserSession s, String text) {
        List<Task> displayTasks = s.getDisplayedTasks();
        if (displayTasks.isEmpty()) {
            return finish(s, "❌ Список задач устарел. Откройте его заново.");
        }
        String[] parts = text.trim().split("\\s+");
        int count = 0;
        for (String part : parts) {
            try {
                int num = Integer.parseInt(part);
                if (num >= 1 && num <= displayTasks.size()) {
                    Task task = displayTasks.get(num - 1);
                    if (!task.isDone()) {
                        try {
                            storage.markTaskDone(task.getId());
                            count++;
                        } catch (IllegalArgumentException e) {
                            // задача могла быть удалена параллельно — пропускаем
                        }
                    }
                }
            } catch (NumberFormatException ignored) {
                // нечисловой токен пропускаем
            }
        }
        if (count == 0) {
            return reply(buttons.cancel("❌ Неверные номера. Попробуйте еще раз:"));
        }
        s.setState(s.isDeadlineList()
                ? State.DEADLINE_MARK_WAIT_BUTTON
                : State.MARK_DONE_WAIT_BUTTON);
        String prefix = "✅ Помечено задач: " + count + ". Список обновлён:";
        return reply(generateListResponse(s, prefix));
    }

    /**
     * Обрабатывает ввод интервала дат для списка задач с дедлайном.
     *
     * @param s    сессия
     * @param text интервал в формате ДД.ММ.ГГГГ-ДД.ММ.ГГГГ
     * @return ответы бота
     */
    private List<BotResponse> handleDeadlineInterval(UserSession s, String text) {
        String[] parts = text.trim().split("-");
        if (parts.length != 2) {
            return reply(buttons.intervalChoice(BAD_INTERVAL_MESSAGE));
        }
        try {
            LocalDate from = LocalDate.parse(parts[0].trim(), dateFormat);
            LocalDate to = LocalDate.parse(parts[1].trim(), dateFormat);
            if (to.isBefore(from)) {
                return reply(buttons.intervalChoice(BAD_INTERVAL_MESSAGE));
            }
            return showDeadlineTasks(s, from, to);
        } catch (DateTimeParseException e) {
            return reply(buttons.intervalChoice(BAD_INTERVAL_MESSAGE));
        }
    }

    /**
     * Обрабатывает ввод произвольного периода статистики.
     * Принимает день и месяц как с ведущим нулём, так и без него.
     *
     * @param s    сессия пользователя
     * @param text интервал в формате ДД.ММ.ГГГГ-ДД.ММ.ГГГГ
     * @return ответы бота
     */
    private List<BotResponse> handleStatisticsInterval(UserSession s, String text) {
        String[] parts = text.trim().split("-", 2);
        if (parts.length != 2) {
            return reply(buttons.cancel(BAD_STAT_DATE_MESSAGE));
        }
        try {
            LocalDate from = LocalDate.parse(parts[0].trim(), statDateFormat);
            LocalDate to = LocalDate.parse(parts[1].trim(), statDateFormat);
            if (to.isBefore(from)) {
                return reply(buttons.cancel(BAD_STAT_RANGE_MESSAGE));
            }
            return showStatistics(s, from, to);
        } catch (DateTimeParseException e) {
            return reply(buttons.cancel(BAD_STAT_DATE_MESSAGE));
        }
    }

    /**
     * Формирует статистику выполнения задач за указанный период.
     * Период включается с обеих сторон.
     *
     * @param s    сессия пользователя
     * @param from первая дата периода
     * @param to   последняя дата периода
     * @return ответы бота
     */
    private List<BotResponse> showStatistics(UserSession s, LocalDate from, LocalDate to) {
        List<Task> tasks = storage.getTasksByDateRange(from, to);
        String period = dateFormat.format(from) + "-" + dateFormat.format(to);

        if (tasks.isEmpty()) {
            return finish(s, "📊 Статистика задач за " + period
                    + ": статистика отсутствует.");
        }

        int total = tasks.size();
        int done = 0;
        int notDone = 0;
        int overdue = 0;

        LocalDate today = LocalDate.now(clock);
        LocalTime nowTime = LocalTime.now(clock);
        TreeMap<LocalDate, Integer> doneByDate = new TreeMap<>();

        for (Task task : tasks) {
            if (task.isDone()) {
                done++;
                Integer current = doneByDate.get(task.getDate());
                if (current == null) {
                    current = 0;
                }
                doneByDate.put(task.getDate(), current + 1);
            } else {
                notDone++;
            }
            if (isOverdue(task, today, nowTime)) {
                overdue++;
            }
        }

        int percent = (int) Math.round(done * 100.0 / total);

        LocalDate bestDate = null;
        int bestCount = 0;
        for (Map.Entry<LocalDate, Integer> entry : doneByDate.entrySet()) {
            if (entry.getValue() > bestCount) {
                bestCount = entry.getValue();
                bestDate = entry.getKey();
            }
        }

        StringBuilder sb = new StringBuilder();
        sb.append("📊 Статистика задач за ").append(period).append(":\n");
        sb.append("💬 Всего задач было: ").append(total).append("\n");
        sb.append("✅ Выполнено: ").append(done).append("\n");
        sb.append("⭕ Не выполнено: ").append(notDone).append("\n");
        sb.append("⚠️ Просрочено: ").append(overdue).append("\n");
        sb.append("🏹 Процент выполнения: ").append(percent).append("%.\n");

        if (bestDate == null) {
            sb.append("📌 Первый самый продуктивный день: нет выполненных задач.");
        } else {
            sb.append("📌 Первый самый продуктивный день: ")
                    .append(dateFormat.format(bestDate))
                    .append(" (").append(bestCount).append(" задач).");
        }

        return finish(s, sb.toString());
    }

    /**
     * Проверяет, является ли задача просроченной на указанный момент.
     * Если у дедлайна нет времени, задача считается просроченной
     * только после наступления следующего дня.
     *
     * @param task    задача
     * @param today   текущая дата
     * @param nowTime текущее время
     * @return {@code true}, если задача не выполнена и дедлайн уже прошёл
     */
    private boolean isOverdue(Task task, LocalDate today, LocalTime nowTime) {
        if (task.isDone()) {
            return false;
        }
        LocalDate deadlineDate = task.getDeadlineDate();
        if (deadlineDate == null) {
            return false;
        }
        if (deadlineDate.isBefore(today)) {
            return true;
        }
        if (deadlineDate.isAfter(today)) {
            return false;
        }
        LocalTime deadlineTime = task.getDeadlineTime();
        return deadlineTime != null && deadlineTime.isBefore(nowTime);
    }

    /**
     * Настраивает показ задач с дедлайном на указанном интервале.
     * Запоминает полный список в сессии и вызывает генерацию страницы.
     *
     * @param s    сессия
     * @param from первая дата интервала
     * @param to   последняя дата интервала
     * @return ответы бота
     */
    private List<BotResponse> showDeadlineTasks(UserSession s, LocalDate from, LocalDate to) {
        List<Task> tasks = storage.getTasksWithDeadline(from, to);
        if (tasks.isEmpty()) {
            String interval = dateFormat.format(from) + "-" + dateFormat.format(to);
            return finish(s, "📋 На интервале " + interval + " задач с дедлайном нет.");
        }
        s.setDisplayedTasks(tasks);
        s.setCurrentPage(1);
        s.setTotalPages(computeTotalPages(tasks.size()));
        s.setDeadlineList(true);
        s.setDeadlineFrom(from);
        s.setDeadlineTo(to);
        s.setState(State.DEADLINE_MARK_WAIT_BUTTON);
        return reply(generateListResponse(s));
    }

    /**
     * Настраивает показ задач на указанный день и вызывает генерацию страницы.
     * В список попадают все задачи дня, включая уже выполненные (с отметкой ✅).
     *
     * @param s    сессия
     * @param date дата
     * @param flow контекст (просмотр, удаление и т.д.)
     * @return ответы бота
     */
    private List<BotResponse> showDay(UserSession s, LocalDate date, Flow flow) {
        List<Task> tasks = storage.getTasksByDate(date);
        String day = dateFormat.format(date);
        if (tasks.isEmpty()) {
            if (flow == Flow.MARK_DONE) {
                return finish(s, "📋 На " + day + " нет задач.");
            }
            return finish(s, "📋 На " + day + " задач нет.");
        }
        List<Task> displayTasks = new ArrayList<>(tasks);

        s.setDisplayedTasks(displayTasks);
        s.setCurrentPage(1);
        s.setTotalPages(computeTotalPages(displayTasks.size()));
        s.setDeadlineList(false);
        s.setListDate(date);
        s.setSelectedDate(date);

        if (flow == Flow.SHOW || flow == Flow.MARK_DONE) {
            s.setState(State.MARK_DONE_WAIT_BUTTON);
        } else if (flow == Flow.DELETE) {
            s.setState(State.DELETE_TASK_WAIT_LIST_NUMBER);
        } else if (flow == Flow.EDIT) {
            s.setState(State.EDIT_TASK_WAIT_LIST_NUMBER);
        }
        return reply(generateListResponse(s));
    }

    /**
     * Считает количество страниц для указанного числа задач.
     *
     * @param taskCount количество задач
     * @return количество страниц (минимум 1)
     */
    private int computeTotalPages(int taskCount) {
        if (taskCount <= 0) {
            return 1;
        }
        return (taskCount + PAGE_SIZE - 1) / PAGE_SIZE;
    }

    /**
     * Генерирует ответ с текущей страницей списка задач (без префикса).
     *
     * @param s сессия
     * @return ответ бота
     */
    private BotResponse generateListResponse(UserSession s) {
        return generateListResponse(s, null);
    }

    /**
     * Генерирует ответ с текущей страницей списка задач. Если задан
     * {@code prefix}, он выводится отдельным абзацем перед заголовком
     * списка — например, подтверждение «Помечено задач: N».
     *
     * @param s      сессия
     * @param prefix текст перед заголовком списка (может быть {@code null})
     * @return ответ бота
     */
    private BotResponse generateListResponse(UserSession s, String prefix) {
        List<Task> tasks = s.getDisplayedTasks();
        int total = tasks.size();
        int page = s.getCurrentPage();
        int totalPages = s.getTotalPages();
        int start = (page - 1) * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, total);

        StringBuilder sb = new StringBuilder();
        if (prefix != null) {
            sb.append(prefix).append("\n\n");
        }
        if (s.isDeadlineList()) {
            String interval = dateFormat.format(s.getDeadlineFrom())
                    + "-" + dateFormat.format(s.getDeadlineTo());
            sb.append("📋 Задачи с дедлайном на интервале ").append(interval)
                    .append(" в порядке срочности.\n")
                    .append("Формат: (Номер) - (Задача) - (ID) - (Дата, время) - ")
                    .append("(Дедлайн) - (Статус)");
        } else {
            String day = dateFormat.format(s.getListDate());
            sb.append("📋 Задачи на ").append(day)
                    .append(". Формат: (Номер) - (Задача) - (ID) - (Время) - ")
                    .append("(Дедлайн) - (Статус)");
        }
        if (totalPages > 1) {
            sb.append(" (").append(start + 1).append("–").append(end)
                    .append(" из ").append(total).append(")");
        }
        sb.append(":");
        for (int i = start; i < end; i++) {
            appendTaskLine(sb, tasks.get(i), i + 1);
        }

        List<List<ResponseButton>> rows = new ArrayList<>();
        if (totalPages > 1) {
            List<ResponseButton> pageRow = new ArrayList<>();
            pageRow.add(new ResponseButton(ButtonAction.PREV_PAGE.label(), ButtonAction.PREV_PAGE.id()));
            pageRow.add(new ResponseButton(page + "/" + totalPages, ButtonAction.PAGE_INFO.id()));
            pageRow.add(new ResponseButton(ButtonAction.NEXT_PAGE.label(), ButtonAction.NEXT_PAGE.id()));
            rows.add(pageRow);
        }

        State state = s.getState();
        if (state == State.MARK_DONE_WAIT_BUTTON || state == State.DEADLINE_MARK_WAIT_BUTTON
                || state == State.MARK_DONE_WAIT_NUMBERS || state == State.DEADLINE_MARK_WAIT_NUMBERS) {
            rows.add(Arrays.asList(new ResponseButton(
                    ButtonAction.MARK_DONE.label(), ButtonAction.MARK_DONE.id())));
        } else if (state == State.DELETE_TASK_WAIT_LIST_NUMBER) {
            sb.append("\n\nНапишите номер задачи, которую хотите удалить.");
            rows.add(Arrays.asList(new ResponseButton(
                    ButtonAction.CANCEL.label(), ButtonAction.CANCEL.id())));
        } else if (state == State.EDIT_TASK_WAIT_LIST_NUMBER) {
            sb.append("\n\nНапишите номер задачи, которую хотите изменить.");
            rows.add(Arrays.asList(new ResponseButton(
                    ButtonAction.CANCEL.label(), ButtonAction.CANCEL.id())));
        }
        return new BotResponse(sb.toString(), rows);
    }

    /**
     * Добавляет в буфер строку с описанием одной задачи.
     *
     * @param sb     буфер
     * @param task   задача
     * @param number сквозной номер в полном списке (с 1)
     */
    private void appendTaskLine(StringBuilder sb, Task task, int number) {
        sb.append("\n").append(number).append(". ").append(task.getText())
                .append(" - ").append(task.getId())
                .append(" - ").append(dateFormat.format(task.getDate()));
        if (task.getStartTime() != null) {
            sb.append(" ").append(task.getStartTime());
        }
        if (task.getDeadlineDate() != null) {
            sb.append(" → дедлайн ").append(dateFormat.format(task.getDeadlineDate()));
            if (task.getDeadlineTime() != null) {
                sb.append(" ").append(task.getDeadlineTime());
            }
        }
        sb.append(" - ").append(task.isDone() ? "✅" : "⭕");
    }

    /**
     * Обрабатывает ручной ввод даты для списка.
     *
     * @param s    сессия
     * @param text введённый текст
     * @return ответы бота
     */
    private List<BotResponse> onDateInput(UserSession s, String text) {
        try {
            return showDay(s, LocalDate.parse(text.trim(), dateFormat), flowOf(s.getState()));
        } catch (DateTimeParseException e) {
            return reply(buttons.cancel(BAD_DATE_MESSAGE));
        }
    }

    /**
     * Обрабатывает ввод номера задачи из отображаемого списка.
     *
     * @param s    сессия
     * @param text введённый текст
     * @return ответы бота
     */
    private List<BotResponse> onNumberInput(UserSession s, String text) {
        List<Task> tasks = s.getDisplayedTasks();
        Integer number = parseInt(text);
        if (number == null || number < 1 || number > tasks.size()) {
            return reply(buttons.cancel(
                    "❌ Введите номер задачи из списка (от 1 до " + tasks.size() + ")."));
        }
        return chooseTask(s, tasks.get(number - 1));
    }

    /**
     * Обрабатывает ввод ID задачи.
     *
     * @param s    сессия
     * @param text введённый текст
     * @return ответы бота
     */
    private List<BotResponse> onIdInput(UserSession s, String text) {
        Integer id = parseInt(text);
        Task task = id == null ? null : storage.getTaskById(id);
        if (task == null) {
            String msg = id == null
                    ? "❌ Введите ID задачи (число) или выберите день кнопкой."
                    : "❌ Задача с ID " + id + " не найдена. Введите другой ID или выберите день:";
            return reply(buttons.dayChoice(msg));
        }
        return chooseTask(s, task);
    }

    /**
     * Переходит к работе с выбранной задачей.
     *
     * @param s    сессия
     * @param task задача
     * @return ответы бота
     */
    private List<BotResponse> chooseTask(UserSession s, Task task) {
        s.setPendingTaskId(task.getId());
        if (flowOf(s.getState()) == Flow.EDIT) {
            return ask(s, State.EDIT_TASK_WAIT_FIELD, buttons.editField("Что изменить?"));
        }
        return ask(s, State.DELETE_TASK_CONFIRM,
                buttons.deleteConfirm("Удалить задачу «" + task.getText() + "» ?"));
    }

    /**
     * Удаляет задачу.
     *
     * @param s  сессия
     * @param id ID задачи
     * @return ответы бота
     */
    private List<BotResponse> deleteTask(UserSession s, int id) {
        try {
            storage.deleteTask(id);
            return finish(s, "🗑 Задача удалена.");
        } catch (IllegalArgumentException e) {
            return finish(s, NOT_FOUND_MESSAGE);
        }
    }

    /**
     * Меняет состояние сессии и возвращает вопрос.
     *
     * @param s        сессия
     * @param next     следующее состояние
     * @param question вопрос
     * @return ответы бота
     */
    private List<BotResponse> ask(UserSession s, State next, BotResponse question) {
        s.setState(next);
        return reply(question);
    }

    /**
     * Завершает сценарий и сбрасывает состояние.
     *
     * @param s    сессия
     * @param text текст ответа
     * @return ответы бота
     */
    private List<BotResponse> finish(UserSession s, String text) {
        reset(s);
        return reply(new BotResponse(text));
    }

    /**
     * Сбрасывает сессию в начальное состояние, включая пагинацию.
     *
     * @param s сессия
     */
    private void reset(UserSession s) {
        s.setState(State.IDLE);
        s.setSelectedDate(null);
        s.setPendingTaskId(0);
        s.setPendingText(null);
        s.setPendingTime(null);
        s.setPendingDeadlineDate(null);
        s.setPendingDeadlineTime(null);
        s.setDisplayedTasks(new ArrayList<>());
        s.setCurrentPage(1);
        s.setTotalPages(0);
        s.setDeadlineList(false);
        s.setListDate(null);
        s.setDeadlineFrom(null);
        s.setDeadlineTo(null);
    }

    /**
     * Оборачивает ответы в список.
     *
     * @param responses ответы
     * @return список ответов
     */
    private List<BotResponse> reply(BotResponse... responses) {
        return Arrays.asList(responses);
    }

    /**
     * Проверяет, ожидается ли выбор дня.
     *
     * @param state состояние
     * @return {@code true}, если ожидается выбор дня
     */
    private boolean isDayChoiceState(State state) {
        return state == State.SHOW_TASKLIST_WAIT_DATE
                || state == State.DELETE_TASK_WAIT_ID_OR_DATE
                || state == State.EDIT_TASK_WAIT_ID_OR_DATE;
    }

    /**
     * Определяет контекст по состоянию.
     *
     * @param state состояние
     * @return контекст
     */
    private Flow flowOf(State state) {
        String name = state.name();
        if (name.startsWith("SHOW")) {
            return Flow.SHOW;
        }
        if (name.startsWith("DELETE")) {
            return Flow.DELETE;
        }
        if (name.startsWith("MARK")) {
            return Flow.MARK_DONE;
        }
        return name.startsWith("EDIT") ? Flow.EDIT : null;
    }

    /**
     * Извлекает команду из строки (убирает @username).
     *
     * @param text текст
     * @return команда
     */
    private String extractCommand(String text) {
        String first = text.trim().split("\\s+")[0];
        int at = first.indexOf('@');
        return at > 0 ? first.substring(0, at) : first;
    }

    /**
     * Парсит строку в число.
     *
     * @param text текст
     * @return число или {@code null}, если распарсить не удалось
     */
    private Integer parseInt(String text) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}