package bot.logic;

import bot.model.UserSession;
import bot.storage.TaskStorage;

/**
 * Превращает черновик из сессии в сохраненную задачу.
 */
public class DraftSaver {

    /**
     * Хранилище задач.
     */
    private final TaskStorage storage;

    /**
     * Создает объект, сохраняющий черновики.
     *
     * @param storage хранилище задач
     */
    public DraftSaver(TaskStorage storage) {

        this.storage = storage;
    }

    /**
     * Сохраняет задачу из черновика и сбрасывает сессию.
     *
     * @param session сессия с заполненными текстом и датой
     * @throws IllegalStateException если не заполнены текст или дата
     */
    public void save(UserSession session) {
        if (session.getPendingText().isEmpty()
                || session.getSelectedDate().isEmpty()) {
            throw new IllegalStateException(
                    "Нельзя создать задачу без текста и даты");
        }
        storage.addTask(
                session.getChatId(),
                session.getPendingText().get(),
                session.getSelectedDate().get(),
                session.getPendingTime().orElse(null),
                session.getPendingDeadlineDate().orElse(null),
                session.getPendingDeadlineTime().orElse(null));
        session.reset();
    }
}
