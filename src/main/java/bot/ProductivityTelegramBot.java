package bot;

import bot.logic.ResponseService;
import bot.ui.BotResponse;
import bot.ui.ResponseButton;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.AnswerCallbackQuery;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageReplyMarkup;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Telegram-слой бота.
 */
public class ProductivityTelegramBot extends TelegramLongPollingBot {

    /**
     * Имя бота в Telegram.
     */
    private final String username;
    /**
     * Логика формирования ответов.
     */
    private final ResponseService botLogic;

    /**
     * Создает Telegram-адаптер с указанными учётными данными:
     *
     * @param token    токен бота
     * @param username имя бота
     */
    public ProductivityTelegramBot(String token, String username) {
        super(token);
        this.username = username;
        this.botLogic = new ResponseService();
    }

    /**
     * Возвращает имя бота.
     * @return имя бота
     */
    @Override
    public String getBotUsername() {

        return username;
    }

    /**
     * Обрабатывает обновление от Telegram.
     * @param update обновление
     */
    @Override
    public void onUpdateReceived(Update update) {
        if (update.hasMessage() && update.getMessage().hasText()) {
            long chatId = update.getMessage().getChatId();
            send(chatId, botLogic.handleMessage(chatId,
                    update.getMessage().getText()));
        } else if (update.hasCallbackQuery()) {
            handleCallback(update.getCallbackQuery());
        }
    }

    /**
     * Обрабатывает нажатие кнопки.
     * @param query нажатие
     */
    private void handleCallback(CallbackQuery query) {
        long chatId = query.getMessage().getChatId();

        try {
            execute(AnswerCallbackQuery.builder()
                    .callbackQueryId(query.getId())
                    .build());
        } catch (TelegramApiException e) {
            System.err.println("Не удалось ответить на callback: "
                    + e.getMessage());
            e.printStackTrace();
        }

        try {
            execute(EditMessageReplyMarkup.builder()
                    .chatId(String.valueOf(chatId))
                    .messageId(query.getMessage().getMessageId())
                    .replyMarkup(InlineKeyboardMarkup.builder()
                            .keyboard(Collections.emptyList())
                            .build())
                    .build());
        } catch (TelegramApiException e) {
            System.err.println("Не удалось убрать кнопки: " + e.getMessage());
            e.printStackTrace();
        }

        send(chatId, botLogic.handleAction(chatId, query.getData()));
    }

    /**
     * Отправляет ответы в чат.
     * @param chatId    ID чата
     * @param responses ответы
     */
    private void send(long chatId, List<BotResponse> responses) {
        for (BotResponse response : responses) {
            SendMessage message = new SendMessage(
                    String.valueOf(chatId), response.getText());
            InlineKeyboardMarkup markup = toMarkup(response);
            if (markup != null) {
                message.setReplyMarkup(markup);
            }
            try {
                execute(message);
            } catch (TelegramApiException e) {
                System.err.println("Не удалось отправить сообщение в чат "
                        + chatId + ": " + e.getMessage());
                e.printStackTrace();
            }
        }
    }

    /**
     * Переводит кнопки ответа в клавиатуру Telegram.
     * @param response ответ
     * @return клавиатура или null
     */
    private InlineKeyboardMarkup toMarkup(BotResponse response) {
        if (response.getKeyboard().isEmpty()) {
            return null;
        }
        List<List<InlineKeyboardButton>> keyboard = new ArrayList<>();
        for (List<ResponseButton> row : response.getKeyboard()) {
            List<InlineKeyboardButton> tgRow = new ArrayList<>();
            for (ResponseButton button : row) {
                tgRow.add(InlineKeyboardButton.builder()
                        .text(button.getText())
                        .callbackData(button.getActionId())
                        .build());
            }
            keyboard.add(tgRow);
        }
        return InlineKeyboardMarkup.builder().keyboard(keyboard).build();
    }
}