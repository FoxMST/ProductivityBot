package bot.logic.command;

import bot.logic.DateTimeParser;
import bot.model.UserSession;
import bot.ui.BotResponse;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Команда /demo_fill: наполняет список для проверки пагинации и дедлайнов.
 */
public class DemoFillCommand implements Command {

    /**
     * Количество демо-задач.
     */
    private static final int TASK_COUNT = 25;

    /**
     * Часы для текущей даты.
     */
    private final Clock clock;
    /**
     * Форматирование дат.
     */
    private final DateTimeParser parser = new DateTimeParser();

    /**
     * @param clock часы для текущей даты
     */
    public DemoFillCommand(Clock clock) {
        this.clock = clock;
    }

    @Override
    public String name() {
        return "/demo_fill";
    }

    @Override
    public List<BotResponse> execute(UserSession session) {
        LocalDate today = LocalDate.now(clock);
        for (int i = 1; i <= TASK_COUNT; i++) {
            if (i % 3 == 0) {
                session.getStorage().addTask("Демо-задача " + i, today, null,
                        today.plusDays(i % 5 + 1), LocalTime.of(18, 0));
            } else {
                session.getStorage().addTask("Демо-задача " + i, today);
            }
        }
        return List.of(new BotResponse("✅ Добавлено " + TASK_COUNT
                + " демо-задач на " + parser.format(today) + ".\n"
                + "Откройте /show_tasklist → «Сегодня» — увидите 3 страницы.\n"
                + "Кнопка «⏳ Только с дедлайном» покажет задачи с дедлайном."));
    }
}
