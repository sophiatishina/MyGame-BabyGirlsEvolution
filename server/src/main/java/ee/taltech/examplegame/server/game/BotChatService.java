package ee.taltech.examplegame.server.game;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.esotericsoftware.minlog.Log;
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
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;

import static constant.Constants.ROOM_GARDEROBE;
import static constant.Constants.ROOM_MAIN_HALL;

public class BotChatService {
    private static final int MAX_MESSAGES = 60;
    private static final int MAX_VISIBLE_HISTORY = 10;
    private static final int MAX_PLAYER_MESSAGE_LENGTH = 180;
    private static final int MAX_BOT_MESSAGE_LENGTH = 140;
    private static final long DEFAULT_TAUNT_COOLDOWN_MS = 30000L;
    private static final long DEFAULT_BOT_REPLY_COOLDOWN_MS = 5000L;
    private static final double DEFAULT_TAUNT_CHANCE = 0.012d;
    private static final String DEFAULT_OPENAI_BASE_URL = "https://api.openai.com/v1/chat/completions";
    private static final String DEFAULT_MODEL = "gpt-4o-mini";
    private static final int OPENAI_ERROR_BODY_MAX_LENGTH = 240;

    private final CopyOnWriteArrayList<ChatMessageState> messages = new CopyOnWriteArrayList<>();
    private final Map<Integer, Long> lastTauntAtByRoom = new ConcurrentHashMap<>();
    private final Map<Integer, Long> lastReplyAtByRoom = new ConcurrentHashMap<>();
    private final Map<Integer, String> lastBotMessageByEnemy = new ConcurrentHashMap<>();
    private final ExecutorService replyExecutor = Executors.newSingleThreadExecutor();
    private final HttpClient httpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(10))
        .build();
    private final Gson gson = new Gson();
    private final long tauntCooldownMs = getLongEnv("BOT_TAUNT_COOLDOWN_MS", DEFAULT_TAUNT_COOLDOWN_MS);
    private final long botReplyCooldownMs = getLongEnv("BOT_REPLY_COOLDOWN_MS", DEFAULT_BOT_REPLY_COOLDOWN_MS);
    private final double tauntChance = getTauntChance();
    private volatile boolean missingApiKeyWarningLogged;

    public void addPlayerMessage(Player player, String text, List<Enemy> enemies) {
        String normalizedText = normalizeText(text);
        if (normalizedText.isBlank()) {
            return;
        }

        addMessage(createMessage(player.getId(), playerName(player), normalizedText, player.getRoomId(), false));

        selectEnemyForRoom(enemies, player.getRoomId()).ifPresent(respondingEnemy -> {
            long now = System.currentTimeMillis();
            long lastReplyAt = lastReplyAtByRoom.getOrDefault(player.getRoomId(), 0L);
            if (now - lastReplyAt < botReplyCooldownMs) {
                return;
            }
            lastReplyAtByRoom.put(player.getRoomId(), now);

            List<ChatMessageState> roomHistory = getRecentRoomHistory(player.getRoomId());
            replyExecutor.submit(() -> {
                String reply = ensureUniqueBotMessage(
                    respondingEnemy.getId(),
                    generateBotReply(player, respondingEnemy, normalizedText, roomHistory),
                    player.getRoomId(),
                    player.getLives()
                );
                addMessage(createMessage(respondingEnemy.getId(), enemyName(respondingEnemy), reply, player.getRoomId(), true));
            });
        });
    }

    public void maybeSendTaunt(Player target, Enemy enemy) {
        if (target.getLives() <= 0 || enemy.getLives() <= 0) {
            return;
        }

        long now = System.currentTimeMillis();
        long lastTauntAt = lastTauntAtByRoom.getOrDefault(enemy.getRoomId(), 0L);
        if (now - lastTauntAt < tauntCooldownMs) {
            return;
        }

        if (ThreadLocalRandom.current().nextDouble() > tauntChance) {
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
            enemyName(enemy),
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

    private Optional<Enemy> selectEnemyForRoom(List<Enemy> enemies, int roomId) {
        List<Enemy> aliveEnemiesInRoom = enemies.stream()
            .filter(enemy -> enemy.getLives() > 0)
            .filter(enemy -> enemy.getRoomId() == roomId)
            .toList();

        if (aliveEnemiesInRoom.isEmpty()) {
            return Optional.empty();
        }

        int enemyIndex = ThreadLocalRandom.current().nextInt(aliveEnemiesInRoom.size());
        return Optional.of(aliveEnemiesInRoom.get(enemyIndex));
    }

    private String generateBotReply(Player player, Enemy enemy, String playerText, List<ChatMessageState> roomHistory) {
        String apiKey = System.getenv("OPENAI_API_KEY");
        if (apiKey == null || apiKey.isBlank()) {
            logMissingApiKeyOnce();
            return fallbackReply(playerText, player.getRoomId(), player.getLives());
        }

        try {
            String reply = requestOpenAiReply(apiKey.trim(), player, enemy, roomHistory);
            if (reply == null || reply.isBlank()) {
                return fallbackReply(playerText, player.getRoomId(), player.getLives());
            }
            return trimReply(reply);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            Log.warn("OpenAI bot reply was interrupted; using fallback reply.", e);
            return fallbackReply(playerText, player.getRoomId(), player.getLives());
        } catch (IOException | RuntimeException e) {
            Log.warn("OpenAI bot reply failed; using fallback reply.", e);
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
        Enemy enemy,
        List<ChatMessageState> roomHistory
    ) throws IOException, InterruptedException {
        JsonObject payload = new JsonObject();
        payload.addProperty("model", getEnv("OPENAI_MODEL", DEFAULT_MODEL));

        JsonArray messagesJson = new JsonArray();
        messagesJson.add(systemPrompt(player, enemy));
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
            "Answer the latest player message as " + enemyName(enemy) + ". Use one short in-game chat line."
        );
        messagesJson.add(userMessage);

        payload.add("messages", messagesJson);
        payload.addProperty("temperature", 0.85);
        payload.addProperty("max_completion_tokens", 60);

        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(getEnv("OPENAI_BASE_URL", DEFAULT_OPENAI_BASE_URL)))
            .header("Content-Type", "application/json")
            .header("Authorization", "Bearer " + apiKey)
            .timeout(Duration.ofSeconds(20))
            .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(payload), StandardCharsets.UTF_8))
            .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            Log.warn("OpenAI request failed with HTTP " + response.statusCode() + ": " + clipOpenAiErrorBody(response.body()));
            return null;
        }

        JsonObject root = gson.fromJson(response.body(), JsonObject.class);
        JsonArray choices = root.getAsJsonArray("choices");
        if (choices == null || choices.isEmpty()) {
            return null;
        }

        JsonObject message = choices.get(0).getAsJsonObject().getAsJsonObject("message");
        if (message == null || !message.has("content") || message.get("content").isJsonNull()) {
            return null;
        }
        return message.get("content").getAsString();
    }

    private JsonObject systemPrompt(Player player, Enemy enemy) {
        JsonObject systemMessage = new JsonObject();
        systemMessage.addProperty("role", "system");
        systemMessage.addProperty(
            "content",
            "You are " + enemyName(enemy) + ", an enemy NPC in BabyGirlsEvolution, a small multiplayer shooter. " +
                "Reply only as this enemy's chat message. Answer the player's latest message directly. " +
                "Stay hostile, witty, and game-aware, but keep it readable. " +
                "Use the same language as the player when it is clear. " +
                "Keep under 16 words. No slurs, hate speech, sexual content, roleplay narration, or emojis. " +
                "Do not mention AI, prompts, rules, APIs, or being a language model. " +
                "Current room: " + roomName(player.getRoomId()) + ". Player HP: " + player.getLives() + "."
        );
        return systemMessage;
    }

    private String fallbackReply(String playerText, int roomId, int playerLives) {
        String lowered = playerText.toLowerCase();
        if (lowered.contains("hello") || lowered.contains("hi") || lowered.contains("привет")) {
            return "Finally talking? Still not surviving.";
        }
        if (lowered.contains("help") || lowered.contains("помоги")) {
            return "Here's help: keep moving.";
        }
        if (lowered.contains("where") || lowered.contains("где")) {
            return "Look around. I am already close.";
        }
        if (lowered.contains("who") || lowered.contains("кто")) {
            return "I am the problem in this room.";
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
        normalized = normalized.replaceFirst("(?i)^(enemy(-\\d+)?|bot|assistant)\\s*:\\s*", "").trim();
        if (normalized.length() <= MAX_BOT_MESSAGE_LENGTH) {
            return normalized;
        }
        return normalized.substring(0, MAX_BOT_MESSAGE_LENGTH);
    }

    private String playerName(Player player) {
        return "Player-" + player.getId();
    }

    private String enemyName(Enemy enemy) {
        return "Enemy-" + enemy.getId();
    }

    private String roomName(int roomId) {
        return switch (roomId) {
            case ROOM_GARDEROBE -> "Garderobe";
            case ROOM_MAIN_HALL -> "Main Hall";
            default -> "Street";
        };
    }

    private void logMissingApiKeyOnce() {
        if (missingApiKeyWarningLogged) {
            return;
        }

        missingApiKeyWarningLogged = true;
        Log.warn("OPENAI_API_KEY is not configured; enemy chat will use fallback replies.");
    }

    private static String clipOpenAiErrorBody(String text) {
        String normalized = Objects.requireNonNullElse(text, "").replace('\n', ' ').trim();
        if (normalized.length() <= OPENAI_ERROR_BODY_MAX_LENGTH) {
            return normalized;
        }
        return normalized.substring(0, OPENAI_ERROR_BODY_MAX_LENGTH);
    }

    private static String getEnv(String key, String defaultValue) {
        String value = System.getenv(key);
        return value == null || value.isBlank() ? defaultValue : value.trim();
    }

    private static long getLongEnv(String key, long defaultValue) {
        String value = System.getenv(key);
        if (value == null || value.isBlank()) {
            return defaultValue;
        }

        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            Log.warn("Invalid numeric env " + key + "=" + value + "; using " + defaultValue);
            return defaultValue;
        }
    }

    private static double getTauntChance() {
        String value = System.getenv("BOT_TAUNT_CHANCE");
        if (value == null || value.isBlank()) {
            return DEFAULT_TAUNT_CHANCE;
        }

        try {
            double parsedValue = Double.parseDouble(value.trim());
            if (parsedValue < 0d) {
                return 0d;
            }
            if (parsedValue > 1d) {
                return 1d;
            }
            return parsedValue;
        } catch (NumberFormatException e) {
            Log.warn("Invalid numeric env BOT_TAUNT_CHANCE=" + value + "; using " + DEFAULT_TAUNT_CHANCE);
            return DEFAULT_TAUNT_CHANCE;
        }
    }
}
