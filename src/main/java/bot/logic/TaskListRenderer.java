package bot.logic;

import bot.model.ButtonAction;
import bot.model.State;
import bot.model.Task;
import bot.model.TaskListView;
import bot.model.UserSession;
import bot.ui.BotResponse;
import bot.ui.Button;

/**
 * Формирует сообщение с текущей страницей списка задач.
 */
public class TaskListRenderer {

    /**
     * Кнопки.
     */
    private final Button buttons;
    /**
     * Форматирование дат.
     */
    private final DateTimeParser parser;

    /**
     * @param buttons кнопки
     * @param parser  форматирование дат
     */
    public TaskListRenderer(Button buttons, DateTimeParser parser) {
        this.buttons = buttons;
        this.parser = parser;
    }

    /**
     * @param session сессия, в которой есть список
     * @return страница списка с кнопками по текущему состоянию
     */
    public BotResponse render(UserSession session) {
        TaskListView view = session.getListView().orElseThrow();
        StringBuilder text = new StringBuilder(view.getTitle());
        if (view.getTotalPages() > 1) {
            text.append(" (").append(view.getFromIndex() + 1)
                    .append("–").append(view.getToIndex())
                    .append(" из ").append(view.getTasks().size()).append(")");
        }
        text.append(":");
        for (int i = view.getFromIndex(); i < view.getToIndex(); i++) {
            text.append("\n").append(formatTask(view.getTasks().get(i), i + 1));
        }

        State state = session.getState();
        ButtonAction bottom = switch (state) {
            case MARK_DONE_WAIT_BUTTON, MARK_DONE_WAIT_NUMBERS,
                 DEADLINE_MARK_WAIT_BUTTON, DEADLINE_MARK_WAIT_NUMBERS ->
                    ButtonAction.MARK_DONE;
            case DELETE_TASK_WAIT_LIST_NUMBER, EDIT_TASK_WAIT_LIST_NUMBER ->
                    ButtonAction.CANCEL;
            default -> null;
        };
        if (state == State.DELETE_TASK_WAIT_LIST_NUMBER) {
            text.append("\n\nНапишите номер задачи, которую хотите удалить.");
        }
        if (state == State.EDIT_TASK_WAIT_LIST_NUMBER) {
            text.append("\n\nНапишите номер задачи, которую хотите изменить.");
        }
        return buttons.taskList(text.toString(), view.getPage(),
                view.getTotalPages(), bottom);
    }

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
        return String.format("%d. %s - %d - %s%s%s - %s",
                number, task.getText(), task.getId(),
                parser.format(task.getDate()), startTime, deadline,
                task.isDone()
                        ? "✅"
                        : "⭕");
    }
}
