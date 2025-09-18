package com.javarush.telegram;

import com.javarush.telegram.ChatGPTService;
import com.javarush.telegram.DialogMode;
import com.javarush.telegram.MultiSessionTelegramBot;
import com.javarush.telegram.UserInfo;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.api.objects.*;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

import java.util.ArrayList;

public class TinderBoltApp extends MultiSessionTelegramBot {
    public static final String TELEGRAM_BOT_NAME = "emka_test_ai_tinder_bot"; //TODO: добавь имя бота в кавычках
    public static final String TELEGRAM_BOT_TOKEN = "8074147056:AAEgRxrfjvBr4rjcl9nzYzYYGRuvslnNpsE"; //TODO: добавь токен бота в кавычках
    public static final String OPEN_AI_TOKEN = "javcgknGzsQ2Hpv/Ox5/mEBt7jGZ9odEzk0d18IOaiI7kZO0GoWcatc1JMWuW+cZMw7KNEcSPPfJGOtkB5xmhKKVSHR7Oa/004F9C2eDQw2QnGq5nHX9QtYk4Ge9k+VPqgm+21HRqWwHfGpvNNoj5ZtytYrKXB3jv6MxFNeVNSkI6UbY1JO0hn1U7vIG45MSb0UpjfFsf/nG/M1IpLb2b5OlGC0UgMzeSRSpup+dqCs8wWidM="; //TODO: добавь токен ChatGPT в кавычках
    private ChatGPTService chatGPT = new ChatGPTService(OPEN_AI_TOKEN);
    private DialogMode currentMode = null;
    private ArrayList<String> list = new ArrayList<>();

    private UserInfo me;
    private UserInfo she;
    private int questionCount;


    public TinderBoltApp() {
        super(TELEGRAM_BOT_NAME, TELEGRAM_BOT_TOKEN);
    }

    @Override
    public void onUpdateEventReceived(Update update) {
        String message_user = getMessageText();
        if (message_user.equals("/start")) {
            currentMode = DialogMode.MAIN;
            sendPhotoMessage("main");
            String text = loadMessage("main");
            sendTextMessage(text);
            showMainMenu("главное меню бота", "/start",
                    "генерация Tinder-профля \uD83D\uDE0E", "/profile",
                    "сообщение для знакомства \uD83E\uDD70", "/opener",
                    "переписка от вашего имени \uD83D\uDE08", "/message",
                    "переписка со звездами \uD83D\uDD25", "/date",
                    "задать вопрос чату GPT \uD83E\uDDE0", "/gpt");
            return;
        }
        if (message_user.equals("/gpt")) {
            currentMode = DialogMode.GPT;
            sendPhotoMessage("gpt");
            Message msg = sendTextMessage("Подождите пару секунд, chatGPT умает...");
            String text = loadMessage("gpt");
            updateTextMessage(msg, text);
            return;
        }
        if (currentMode == DialogMode.GPT && !isMessageCommand()) {
            String promt = loadPrompt("gpt");
            Message msg = sendTextMessage("Подождите пару секунд, chatGPT умает...");
            String answer = chatGPT.sendMessage(promt, message_user);
            updateTextMessage(msg, answer);
            return;
        }
        //command date
        if (message_user.equals("/date")) {
            currentMode = DialogMode.DATE;
            sendPhotoMessage("date");
            String text = loadMessage("date");
            sendTextButtonsMessage(text,
                    "Ариана Гранде", "date_grande",
                    "Марго Робби", "date_robbie",
                    "Зендея", "date_zendaya",
                    "Райн Гослинг", "date_gosling",
                    "Том Харди", "date_hardy");
            return;
        }
        if (currentMode == DialogMode.DATE && !isMessageCommand()) {
            String query = getCallbackQueryButtonKey();
            if (query.startsWith("date_")) {
                sendPhotoMessage(query);
                sendTextMessage("Отличный выбор!\n Твоя задача пригласить девушку/парня на свидание за 5 сообщений❤\uFE0F");

                String promt = loadPrompt(query);
                chatGPT.setPrompt(promt);
                return;
            }

            Message msg = sendTextMessage("Подождите пару секунд, chatGPT умает...");
            String answer = chatGPT.addMessage(message_user);
            updateTextMessage(msg, answer);
            return;
        }


        //command MESSAGE
        if (message_user.equals("/message")) {
            currentMode = DialogMode.MESSAGE;
            sendPhotoMessage("message");
            sendTextButtonsMessage("Пришлите вашу переписку",
                    "Следующее сообщение", "message_next",
                    "Пригласить на свидание", "message_date");
            return;
        }
        if (currentMode == DialogMode.MESSAGE && !isMessageCommand()) {
            String query = getCallbackQueryButtonKey();
            if (query.startsWith("message_")) {
                String promt = loadPrompt(query);
                String user_chat_history = String.join("\n\n", list);

                Message msg = sendTextMessage("Подождите пару секунд, chatGPT умает...");
                String answer = chatGPT.sendMessage(promt, user_chat_history);
                updateTextMessage(msg, answer);
                return;
            }

            list.add(message_user);
            return;
        }
        // command profile
        if(message_user.equals("/profile")) {
            currentMode = DialogMode.PROFILE;
            sendPhotoMessage("profile");
            me = new UserInfo();
            questionCount = 1;
            sendTextMessage("Сколько Вам лет?");
            return;
        }
        if (currentMode == DialogMode.PROFILE && !isMessageCommand()) {
            switch (questionCount) {
                case 1:
                    me.age = message_user;
                    questionCount = 2;
                    sendTextMessage("Кем вы работаете?");
                    return;

                case 2:
                    me.occupation = message_user;
                    questionCount = 3;
                    sendTextMessage("У Вас есть хобби?");
                    return;
                case 3:
                    me.occupation = message_user;
                    questionCount = 4;
                    sendTextMessage("Что Вам не нравится в людях?");
                    return;
                case 4:
                    me.annoys = message_user;
                    questionCount = 5;
                    sendTextMessage("Цель знакомства?");
                    return;

                case 5:
                    me.goals = message_user;
                    questionCount = 4;
                    sendTextMessage("Что Вам не нравится в людях?");

                    String aboutMyself = me.toString();
                    String promt = loadPrompt("profile");

                    Message msg = sendTextMessage("Подождите пару секунд, chatGPT умает...");
                    String answer = chatGPT.sendMessage(promt, aboutMyself);
                    updateTextMessage(msg,answer);
                    return;
            }
            return;
        }
        //command Opener
        if(message_user.equals("/opener")) {
            currentMode = DialogMode.OPENER;
            sendPhotoMessage("opener");
            she = new UserInfo();
            questionCount = 1;
            sendTextMessage("Имя девушки?");
            return;
        }

        if (currentMode == DialogMode.OPENER && !isMessageCommand()) {
            switch (questionCount) {
                case 1:
                    she.name = message_user;
                    questionCount = 2;
                    sendTextMessage("Сколько ей лет?");
                    return;
               case 2:
                   she.age = message_user;
                   questionCount = 3;
                   sendTextMessage("есть ли у нее хобби и какие?");
                   return;
               case 3:
                   she.hobby = message_user;
                   questionCount = 4;
                   sendTextMessage("Кем она работает?");
                   return;
               case 4:
                   she.occupation = message_user;
                   questionCount = 5;
                   sendTextMessage("Цель знакомства?");
                   return;
               case 5:
                   she.goals = message_user;

                   String aboutFriend = message_user;
                   String promt = loadPrompt("opener");

                   Message msg = sendTextMessage("Подождите пару секунд, chatGPT умает...");
                   String answer = chatGPT.sendMessage(promt, aboutFriend);
                   updateTextMessage(msg,answer);
                   return;
            }
            return;
        }
    }

    public static void main(String[] args) throws TelegramApiException {
        TelegramBotsApi telegramBotsApi = new TelegramBotsApi(DefaultBotSession.class);
        telegramBotsApi.registerBot(new TinderBoltApp());
    }
}
