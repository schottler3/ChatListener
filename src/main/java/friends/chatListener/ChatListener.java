package friends.chatListener;

import friends.chatListener.commandCenter.Commands;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ChatListener extends JavaPlugin {

    private Logger log = LoggerFactory.getLogger(getClass());
    private Api api;
    private Socket bot = new Socket();

    private boolean isRunning;

    @Override
    public void onEnable() {
        api = new Api(this);

        getCommand("twitch").setExecutor(new Commands(this));

        Messages messages = new Messages(this);
        getServer().getPluginManager().registerEvents(new ChatEventListener(messages, this), this);

        String botToken = this.getConfig().getString("twitch_bot_token");
        String botId = this.getConfig().getString("twitch_bot_id");
        String clientId = this.getConfig().getString("twitch_client_id");
        String broadcasterId = this.getConfig().getString("twitch_user_id");
        String botUsername = this.getConfig().getString("twitch_bot_username");

        try {
            bot.connect(clientId, botUsername, botToken, broadcasterId, botId, (user, text) -> {
                if (getIsRunning()) {
                    Bukkit.getScheduler().runTask(this, () -> {
                        messages.sendChat(user, text);
                    });
                }
            });
        } catch (Exception e) {
            log.error("Could not connect to TwitchBot!", e);
        }

        isRunning = false;


        api.startEndpoints();
    }

    @Override
    public void onDisable() {
        api.stopEndpoints();
        bot.disconnect();
        isRunning = false;
    }

    public void startChat() {
        this.isRunning = true;
    }

    public void stopChat() {
        this.isRunning = false;
    }

    public boolean getIsRunning() {
        return isRunning;
    }
}
