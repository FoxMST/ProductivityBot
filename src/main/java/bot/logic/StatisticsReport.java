package bot.logic;

import bot.model.Task;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Текст статистики выполнения задач за период.
 */
public class StatisticsReport {

    /**
     * Форматирование дат.
     */
    private final DateTimeParser parser;

    /**
     * @param parser форматирование дат
     */
    public StatisticsReport(DateTimeParser parser) {
        this.parser = parser;
    }

    /**
     * @param tasks задачи периода
     * @param from  первая дата
     * @param to    последняя дата
     * @param now   текущий момент, нужен для подсчета просроченных
     * @return готовый текст отчета
     */
    public String build(List<Task> tasks, LocalDate from, LocalDate to,
                        LocalDateTime now) {
        String header = "📊 Статистика задач за " + parser.format(from)
                + "-" + parser.format(to);
        if (tasks.isEmpty()) {
            return header + ": статистика отсутствует.";
        }
        long done = tasks.stream().filter(Task::isDone).count();
        long overdue = tasks.stream()
                .filter(task -> isOverdue(task, now))
                .count();
        long percent = Math.round(done * 100.0 / tasks.size());
        return String.join("\n",
                header + ":",
                "💬 Всего задач было: " + tasks.size(),
                "✅ Выполнено: " + done,
                "⭕ Не выполнено: " + (tasks.size() - done),
                "⚠️ Просрочено: " + overdue,
                "🏹 Процент выполнения: " + percent + "%.",
                "📌 Первый самый продуктивный день: " + bestDay(tasks));
    }

    private String bestDay(List<Task> tasks) {
        Map<LocalDate, Long> doneByDate = tasks.stream()
                .filter(Task::isDone)
                .collect(Collectors.groupingBy(
                        Task::getDate, TreeMap::new, Collectors.counting()));
        LocalDate best = null;
        long bestCount = 0;
        for (Map.Entry<LocalDate, Long> entry : doneByDate.entrySet()) {
            if (entry.getValue() > bestCount) {
                best = entry.getKey();
                bestCount = entry.getValue();
            }
        }
        if (best == null) {
            return "нет выполненных задач.";
        }
        return parser.format(best) + " (" + bestCount + " задач).";
    }

    private boolean isOverdue(Task task, LocalDateTime now) {
        LocalDate date = task.getDeadlineDate();
        if (task.isDone() || date == null) {
            return false;
        }
        LocalTime time = task.getDeadlineTime();
        if (time == null) {
            return date.isBefore(now.toLocalDate());
        }
        return LocalDateTime.of(date, time).isBefore(now);
    }
}
