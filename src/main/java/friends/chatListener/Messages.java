package friends.chatListener;

import com.fasterxml.jackson.databind.ObjectMapper;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class Messages {

    private final ChatListener plugin;
    private final String clientId;
    private final Logger log = LoggerFactory.getLogger(getClass());

    public Messages(ChatListener chatListener){

        this.plugin = chatListener;

        clientId = chatListener.getConfig().getString("twitch_client_id");
    }

    public void sendMessage(String broadcasterId, String senderId, String message, String token) {
        try {
            ObjectMapper mapper = new ObjectMapper();

            String body = mapper.createObjectNode()
                    .put("broadcaster_id", broadcasterId)
                    .put("sender_id", senderId)
                    .put("message", message)
                    .toString();

            log.info("broadcaster_id: {}, sender_id: {}", broadcasterId, senderId);
            log.info("body: {}", body);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.twitch.tv/helix/chat/messages"))
                    .header("Authorization", "Bearer " + token)
                    .header("Client-Id", clientId)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();

            try (HttpClient client = HttpClient.newHttpClient()) {
                HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
                log.info(response.body());
            }
        } catch (Exception ex) {
            log.error(ex.getMessage(), ex);
        }
    }

    public void sendChat(String user, String message){

        Component prefix = Component.text("[Twitch] ").color(NamedTextColor.DARK_PURPLE);
        Component username = Component.text(user).color(NamedTextColor.GOLD);
        Component separator = Component.text(": ").color(NamedTextColor.GRAY);
        Component chatText = Component.text(message).color(NamedTextColor.WHITE);

        Component finalMessage = prefix
            .append(username)
            .append(separator)
            .append(chatText);

        plugin.getServer().sendMessage(finalMessage);
    }

}
