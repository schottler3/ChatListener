package friends.chatListener;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.util.Map;
import java.util.concurrent.CompletionStage;

public class Socket {
    private final Logger log = LoggerFactory.getLogger(getClass());
    private final ObjectMapper mapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newHttpClient();
    private WebSocket webSocket;
    private final StringBuilder textBuffer = new StringBuilder();

    // Internal Jackson POJOs to strictly isolate raw JSON parsing
    @JsonIgnoreProperties(ignoreUnknown = true)
    private record TwitchMsg(Meta metadata, Payload payload) {}
    @JsonIgnoreProperties(ignoreUnknown = true)
    private record Meta(@JsonProperty("message_type") String type) {}
    @JsonIgnoreProperties(ignoreUnknown = true)
    private record Payload(Session session, Event event) {}
    @JsonIgnoreProperties(ignoreUnknown = true)
    private record Session(String id) {}
    @JsonIgnoreProperties(ignoreUnknown = true)
    private record Event(@JsonProperty("chatter_user_name") String user, Message message) {}
    @JsonIgnoreProperties(ignoreUnknown = true)
    private record Message(String text) {}

    private String botUsername;

    public void connect(String clientId, String botUsername, String token, String broadcasterId, String userId, java.util.function.BiConsumer<String, String> messageHandler) {
        log.info("Initiating connection to Twitch EventSub WebSocket...");

        this.botUsername = botUsername;

        httpClient.newWebSocketBuilder()
                .buildAsync(URI.create("wss://eventsub.wss.twitch.tv/ws"), new WebSocket.Listener() {
                    @Override
                    public void onOpen(WebSocket ws) {
                        log.info("Connected to Twitch WebSocket server. Awaiting verification context...");
                        webSocket = ws;
                        ws.request(1);
                    }

                    @Override
                    public CompletionStage<?> onText(WebSocket ws, CharSequence data, boolean last) {
                        textBuffer.append(data);
                        if (last) {
                            String fullPayload = textBuffer.toString();
                            textBuffer.setLength(0);
                            handleIncomingFrame(fullPayload, clientId, token, broadcasterId, userId, messageHandler);
                        }
                        ws.request(1);
                        return null;
                    }

                    @Override
                    public void onError(WebSocket ws, Throwable error) {
                        log.error("Twitch WebSocket encountered an error pipeline break", error);
                    }

                    @Override
                    public CompletionStage<?> onClose(WebSocket ws, int statusCode, String reason) {
                        log.warn("Twitch connection terminated by remote server. Status: {}, Reason: {}", statusCode, reason);
                        return null;
                    }
                });
    }

    public void disconnect() {
        if (webSocket != null) {
            log.info("Manually breaking downstream socket connection.");
            webSocket.sendClose(WebSocket.NORMAL_CLOSURE, "Goodbye");
        }
    }

    private void handleIncomingFrame(String json, String clientId, String token, String broadcasterId, String userId, java.util.function.BiConsumer<String, String> messageHandler) {
        try {
            TwitchMsg msg = mapper.readValue(json, TwitchMsg.class);
            String msgType = msg.metadata().type();

            if ("session_welcome".equals(msgType)) {
                String sessionId = msg.payload().session().id();
                log.info("Session verified. Requesting backend chat stream dispatch mapping...");
                subscribeToChannelChat(sessionId, clientId, token, broadcasterId, userId);
            } else if ("notification".equals(msgType)) {
                Event chatEvent = msg.payload().event();

                if(chatEvent.user().equalsIgnoreCase(botUsername)){
                    return;
                }

                messageHandler.accept(chatEvent.user(), chatEvent.message().text());
            }
        } catch (Exception e) {
            log.error("Failed downstream payload tracking mapping process: {}", e.getMessage());
        }
    }

    private void subscribeToChannelChat(String sessionId, String clientId, String token, String broadcasterId, String userId) throws Exception {
        Map<String, Object> bodyMap = Map.of(
                "type", "channel.chat.message",
                "version", "1",
                "condition", Map.of(
                        "broadcaster_user_id", broadcasterId,
                        "user_id", userId
                ),
                "transport", Map.of(
                        "method", "websocket",
                        "session_id", sessionId
                )
        );

        String jsonPayload = mapper.writeValueAsString(bodyMap);

        // FIXED: Replaced "https://twitch.tv" with the proper endpoint URI
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://api.twitch.tv/helix/eventsub/subscriptions"))
                .header("Client-Id", clientId)
                .header("Authorization", "Bearer " + token)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                .build();

        httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenAccept(response -> {
                    if (response.statusCode() == 202) {
                        log.info("Successfully established downstream subscription data pipeline mapping.");
                    } else {
                        log.error("Subscription mapping sequence failed with code: {}. Body: {}", response.statusCode(), response.body());
                    }
                });
    }
}
