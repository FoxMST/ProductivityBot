package bot;

import bot.logic.ReminderScheduler;
import bot.logic.ResponseService;
import bot.ui.BotResponse;
import bot.ui.ResponseButton;
import bot.voice.VoiceRecognizer;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.AnswerCallbackQuery;
import org.telegram.telegrambots.meta.api.methods.GetFile;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageReplyMarkup;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;
import org.telegram.telegrambots.meta.api.objects.Message;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.Voice;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Telegram-слой бота.
 * Принимает входящие обновления от Telegram API, передает текст
 * в {@link ResponseService} для формирования ответа
 * и отправляет результат обратно.
 * <p>
 * Также запускает фоновый {@link ReminderScheduler}, который
 * присылает напоминания о дедлайнах.
 */
public class ProductivityTelegramBot extends TelegramLongPollingBot {

    private static final int MAX_VOICE_SECONDS = 30;

    private final String username;
    private final ResponseService botLogic;
    private final VoiceRecognizer recognizer;
    /** Планировщик напоминаний. */
    private final ReminderScheduler reminders;

    public ProductivityTelegramBot(String token, String username) {
        this(token, username, null);
    }

    public ProductivityTelegramBot(String token, String username,
                                   VoiceRecognizer recognizer) {
        super(token);
        this.username = username;
        this.botLogic = new ResponseService();
        this.recognizer = recognizer;
        this.reminders = new ReminderScheduler(botLogic, this::send);
        this.reminders.start();
    }

    @Override
    public String getBotUsername() {
        return username;
    }

    @Override
    public void onUpdateReceived(Update update) {
        if (update.hasMessage() && update.getMessage().hasText()) {
            long chatId = update.getMessage().getChatId();
            String text = update.getMessage().getText();
            send(chatId, botLogic.handleMessage(chatId, text));
        } else if (update.hasMessage() && update.getMessage().hasVoice()) {
            handleVoice(update.getMessage());
        } else if (update.hasCallbackQuery()) {
            handleCallback(update.getCallbackQuery());
        }
    }

    private void handleVoice(Message message) {
        long chatId = message.getChatId();
        Voice voice = message.getVoice();
        if (recognizer == null) {
            send(chatId, botLogic.handleVoiceError(chatId,
                    "Голосовой ввод не настроен."));
            return;
        }
        Integer duration = voice.getDuration();
        if (duration != null && duration > MAX_VOICE_SECONDS) {
            send(chatId, botLogic.handleVoiceError(chatId,
                    "Сообщение длиннее " + MAX_VOICE_SECONDS + " секунд."));
            return;
        }
        try {
            String text = recognizer.recognize(downloadVoice(voice));
            send(chatId, botLogic.handleVoiceText(chatId, text));
        } catch (TelegramApiException | IOException | IllegalArgumentException e) {
            System.err.println("Не удалось распознать голосовое сообщение в чате "
                    + chatId + ": " + e.getMessage());
            send(chatId, botLogic.handleVoiceError(chatId,
                    "Не удалось распознать голосовое сообщение."));
        }
    }

    private byte[] downloadVoice(Voice voice)
            throws TelegramApiException, IOException {
        org.telegram.telegrambots.meta.api.objects.File file =
                execute(new GetFile(voice.getFileId()));
        try (InputStream stream = downloadFileAsStream(file)) {
            return stream.readAllBytes();
        }
    }

    private void handleCallback(CallbackQuery query) {
        long chatId = query.getMessage().getChatId();

        try {
            execute(AnswerCallbackQuery.builder()
                    .callbackQueryId(query.getId()).build());
        } catch (TelegramApiException e) {
            System.err.println("Не удалось ответить на callback: " + e.getMessage());
        }

        try {
            execute(EditMessageReplyMarkup.builder()
                    .chatId(String.valueOf(chatId))
                    .messageId(query.getMessage().getMessageId())
                    .replyMarkup(InlineKeyboardMarkup.builder()
                            .keyboard(new ArrayList<>())
                            .build())
                    .build());
        } catch (TelegramApiException e) {
            System.err.println("Не удалось убрать кнопки: " + e.getMessage());
        }

        send(chatId, botLogic.handleAction(chatId, query.getData()));
    }

    /**
     * Отправляет ответы логики в чат.
     * Используется и для реакции на команды, и для напоминаний.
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
                System.err.println("Не удалось отправить сообщение в чат " + chatId
                        + ": " + e.getMessage());
                e.printStackTrace();
            }
        }
    }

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