package ee.taltech.examplegame.server.game;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import ee.taltech.examplegame.server.game.object.Enemy;
import ee.taltech.examplegame.server.game.object.Player;
import message.dto.ChatMessageState;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;

import static constant.Constants.ROOM_GARDEROBE;
import static constant.Constants.ROOM_MAIN_HALL;

public class BotChatService {
    private static final int MAX_MESSAGES = 40;
    private static final int MAX_VISIBLE_HISTORY = 8;
    private static final int MAX_PLAYER_MESSAGE_LENGTH = 180;
    private static final long TAUNT_COOLDOWN_MS = 30000L;
    private static final long BOT_REPLY_COOLDOWN_MS = 30000L;
    private static final String DEFAULT_OPENAI_BASE_URL = "https://api.openai.com/v1/chat/completions";
    private static final String DEFAULT_MODEL = "gpt-4o-mini";

    private final CopyOnWriteArrayList<ChatMessageState> messages = new CopyOnWriteArrayList<>();
    private final Map<Integer, Long> lastTauntAtByRoom = new ConcurrentHashMap<>();
    private final Map<Integer, Long> lastReplyAtByEnemy = new ConcurrentHashMap<>();
    private final Map<Integer, String> lastBotMessageByEnemy = new ConcurrentHashMap<>();
    private final ExecutorService replyExecutor = Executors.newSingleThreadExecutor();
    private final HttpClient httpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(10))
        .build();
    private final Gson gson = new Gson();

    public void addPlayerMessage(Player player, String text, List<Enemy> enemies) {
        String normalizedText = normalizeText(text);
        if (normalizedText.isBlank()) {
            return;
        }

        addMessage(createMessage(player.getId(), playerName(player), normalizedText, player.getRoomId(), false));

        selectEnemyForRoom(enemies, player.getRoomId()).ifPresent(respondingEnemy -> {
            long now = System.currentTimeMillis();
            long lastReplyAt = lastReplyAtByEnemy.getOrDefault(respondingEnemy.getId(), 0L);
            if (now - lastReplyAt < BOT_REPLY_COOLDOWN_MS) {
                return;
            }
            lastReplyAtByEnemy.put(respondingEnemy.getId(), now);

            List<ChatMessageState> roomHistory = getRecentRoomHistory(player.getRoomId());
            replyExecutor.submit(() -> {
                String reply = ensureUniqueBotMessage(
                    respondingEnemy.getId(),
                    generateBotReply(player, normalizedText, roomHistory),
                    player.getRoomId(),
                    player.getLives()
                );
                addMessage(createMessage(respondingEnemy.getId(), enemyName(), reply, player.getRoomId(), true));
            });
        });
    }

    public void maybeSendTaunt(Player target, Enemy enemy) {
        if (target.getLives() <= 0 || enemy.getLives() <= 0) {
            return;
        }

        long now = System.currentTimeMillis();
        long lastTauntAt = lastTauntAtByRoom.getOrDefault(enemy.getRoomId(), 0L);
        if (now - lastTauntAt < TAUNT_COOLDOWN_MS) {
            return;
        }

        if (ThreadLocalRandom.current().nextFloat() > 0.018f) {
            return;
        }

        lastTauntAtByRoom.put(enemy.getRoomId(), now);
        String taunt = ensureUniqueBotMessage(
            enemy.getId(),
            pickFallbackTaunt(target.getRoomId(), target.getLives(), enemy.getId()),
            target.getRoomId(),
            target.getLives()
        );
        addMessage(createMessage(
            enemy.getId(),
            enemyName(),
            taunt,
            enemy.getRoomId(),
            true
        ));
    }

    public List<ChatMessageState> snapshot() {
        return messages.stream()
            .sorted(Comparator.comparingLong(ChatMessageState::getCreatedAt))
            .toList();
    }

    public void dispose() {
        replyExecutor.shutdownNow();
    }

    private ChatMessageState createMessage(int speakerId, String author, String text, int roomId, boolean bot) {
        ChatMessageState message = new ChatMessageState();
        message.setSpeakerId(speakerId);
        message.setAuthor(author);
        message.setText(text);
        message.setRoomId(roomId);
        message.setBot(bot);
        message.setCreatedAt(System.currentTimeMillis());
        return message;
    }

    private void addMessage(ChatMessageState message) {
        messages.add(message);
        if (message.isBot()) {
            lastBotMessageByEnemy.put(message.getSpeakerId(), message.getText());
        }
        while (messages.size() > MAX_MESSAGES) {
            messages.removeFirst();
        }
    }

    private String normalizeText(String text) {
        String normalized = Objects.requireNonNullElse(text, "").trim().replaceAll("\\s+", " ");
        if (normalized.length() <= MAX_PLAYER_MESSAGE_LENGTH) {
            return normalized;
        }
        return normalized.substring(0, MAX_PLAYER_MESSAGE_LENGTH);
    }

    private List<ChatMessageState> getRecentRoomHistory(int roomId) {
        List<ChatMessageState> roomMessages = messages.stream()
            .filter(message -> message.getRoomId() == roomId)
            .sorted(Comparator.comparingLong(ChatMessageState::getCreatedAt))
            .toList();

        int fromIndex = Math.max(0, roomMessages.size() - MAX_VISIBLE_HISTORY);
        return new ArrayList<>(roomMessages.subList(fromIndex, roomMessages.size()));
    }

    private java.util.Optional<Enemy> selectEnemyForRoom(List<Enemy> enemies, int roomId) {
        return enemies.stream()
            .filter(enemy -> enemy.getLives() > 0)
            .filter(enemy -> enemy.getRoomId() == roomId)
            .findFirst();
    }

    private String generateBotReply(Player player, String playerText, List<ChatMessageState> roomHistory) {
        String apiKey = System.getenv("OPENAI_API_KEY");
        if (apiKey == null || apiKey.isBlank()) {
            return fallbackReply(playerText, player.getRoomId(), player.getLives());
        }

        try {
            String reply = requestOpenAiReply(apiKey, player, playerText, roomHistory);
            if (reply == null || reply.isBlank()) {
                return fallbackReply(playerText, player.getRoomId(), player.getLives());
            }
            return trimReply(reply);
        } catch (Exception ignored) {
            return fallbackReply(playerText, player.getRoomId(), player.getLives());
        }
    }

    private String ensureUniqueBotMessage(int enemyId, String candidate, int roomId, int playerLives) {
        String normalizedCandidate = normalizeText(candidate);
        String lastMessage = lastBotMessageByEnemy.get(enemyId);
        if (!normalizedCandidate.equalsIgnoreCase(lastMessage == null ? "" : lastMessage)) {
            return normalizedCandidate;
        }

        return pickFallbackTaunt(roomId, playerLives, enemyId);
    }

    private String requestOpenAiReply(
        String apiKey,
        Player player,
        String playerText,
        List<ChatMessageState> roomHistory
    ) throws IOException, InterruptedException {
        JsonObject payload = new JsonObject();
        payload.addProperty("model", System.getenv().getOrDefault("OPENAI_MODEL", DEFAULT_MODEL));

        JsonArray messagesJson = new JsonArray();
        messagesJson.add(systemPrompt(player));
        for (ChatMessageState roomMessage : roomHistory) {
            JsonObject historyMessage = new JsonObject();
            historyMessage.addProperty("role", roomMessage.isBot() ? "assistant" : "user");
            historyMessage.addProperty("content", roomMessage.getAuthor() + ": " + roomMessage.getText());
            messagesJson.add(historyMessage);
        }

        JsonObject userMessage = new JsonObject();
        userMessage.addProperty("role", "user");
        userMessage.addProperty(
            "content",
            "Player says: " + playerText + ". Reply as the enemy bot in one short chat line."
        );
        messagesJson.add(userMessage);

        payload.add("messages", messagesJson);
        payload.addProperty("temperature", 0.9);
        payload.addProperty("max_tokens", 40);

        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(System.getenv().getOrDefault("OPENAI_BASE_URL", DEFAULT_OPENAI_BASE_URL)))
            .header("Content-Type", "application/json")
            .header("Authorization", "Bearer " + apiKey)
            .timeout(Duration.ofSeconds(20))
            .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(payload), StandardCharsets.UTF_8))
            .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            return null;
        }

        JsonObject root = gson.fromJson(response.body(), JsonObject.class);
        JsonArray choices = root.getAsJsonArray("choices");
        if (choices == null || choices.isEmpty()) {
            return null;
        }

        JsonObject message = choices.get(0).getAsJsonObject().getAsJsonObject("message");
        return message == null ? null : message.get("content").getAsString();
    }

    private JsonObject systemPrompt(Player player) {
        JsonObject systemMessage = new JsonObject();
        systemMessage.addProperty("role", "system");
        systemMessage.addProperty(
            "content",
            "You are " + enemyName() + ", an enemy bot in a small multiplayer shooter. " +
                "Reply in short in-game chat messages, under 12 words, with light trash talk. " +
                "No slurs, no hate speech, no roleplay narration, no emojis. " +
                "Current room: " + roomName(player.getRoomId()) + ". Player HP: " + player.getLives() + "."
        );
        return systemMessage;
    }

    private String fallbackReply(String playerText, int roomId, int playerLives) {
        String lowered = playerText.toLowerCase();
        if (lowered.contains("hello") || lowered.contains("hi")) {
            return "Keep talking. It won't save you.";
        }
        if (playerLives <= 10) {
            return "One more hit and you're done.";
        }
        return pickFallbackTaunt(roomId, playerLives, -1);
    }

    private String pickFallbackTaunt(int roomId, int playerLives, int enemyId) {
        List<String> taunts = switch (roomId) {
            case ROOM_GARDEROBE -> List.of(
                "You are so weak!",
                "Wrong room, easy target.",
                "Your aim is embarrassing."
            );
            case ROOM_MAIN_HALL -> List.of(
                "You look lost already.",
                "This hall is your last checkpoint.",
                "Try surviving longer than a minute."
            );
            default -> List.of(
                "You should have stayed outside.",
                "You're not ready for this fight.",
                "Run while you still can.",
                playerLives <= 10 ? "You are barely standing." : "I see an easy kill."
            );
        };

        String lastMessage = lastBotMessageByEnemy.get(enemyId);
        List<String> filteredTaunts = taunts.stream()
            .filter(taunt -> !taunt.equalsIgnoreCase(lastMessage == null ? "" : lastMessage))
            .toList();

        List<String> pool = filteredTaunts.isEmpty() ? taunts : filteredTaunts;
        return pool.get(ThreadLocalRandom.current().nextInt(pool.size()));
    }

    private String trimReply(String reply) {
        String normalized = normalizeText(reply.replace('"', ' ').replace('\n', ' '));
        if (normalized.length() <= 120) {
            return normalized;
        }
        return normalized.substring(0, 120);
    }

    private String playerName(Player player) {
        return "Player-" + player.getId();
    }

    private String enemyName() {
        return "Enemy";
    }

    private String roomName(int roomId) {
        return switch (roomId) {
            case ROOM_GARDEROBE -> "Garderobe";
            case ROOM_MAIN_HALL -> "Main Hall";
            default -> "Street";
        };
    }
}
