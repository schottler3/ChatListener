package friends.chatListener;

import io.javalin.Javalin;
import io.javalin.config.JavalinConfig;
import io.javalin.http.UnauthorizedResponse;
import org.jetbrains.annotations.NotNull;

import java.security.InvalidParameterException;
import java.util.List;
import java.util.Map;

public class Api {

    @NotNull
    private final ChatListener plugin;
    private Javalin app;
    private final AuthFlow auth;

    public Api(@NotNull ChatListener chatListener) {
        this.plugin = chatListener;
        this.auth =  new AuthFlow(chatListener);
    }

    public void startEndpoints() {
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        Thread.currentThread().setContextClassLoader(getClass().getClassLoader());

        app = Javalin.create(config -> {
            config.jetty.host = "localhost";

            // Auth guard on all routes
            config.routes.before(ctx -> {

                if (ctx.path().equals("/authorize")) return;

                String auth = ctx.header("Authorization");
                if (!"Bearer my-secret-token".equals(auth)) {
                    throw new UnauthorizedResponse();
                }
            });

            startAuthorize(config);

        }).start(3000);

        Thread.currentThread().setContextClassLoader(cl);
    }

    public void stopEndpoints(){
        if (app != null) {
            app.stop();
        }
    }

    private void startAuthorize(JavalinConfig config){
        config.routes.get("/authorize", ctx -> {

            Map<String, List<String>> params = ctx.queryParamMap();

            if (plugin.getConfig().getString("application_token") == null) {
                plugin.getConfig().set("application_token", AuthFlow.getApplicationToken());
                plugin.saveConfig();
            }

            if(params.containsKey("state")){

                String state = params.get("state").getFirst();

                String code;
                if(!params.containsKey("code")) {
                    throw new InvalidParameterException("Missing code");
                }

                if(state.equals(AuthFlow.getPlayerState())){
                    code = params.get("code").getFirst();

                    String token = AuthFlow.getUserToken(code);

                    plugin.getConfig().set("twitch_user_token", token);

                    String playerUsername = plugin.getConfig().getString("twitch_username");
                    String id = AuthFlow.getUserId(playerUsername, token);

                    plugin.getConfig().set("twitch_user_id", id);

                    plugin.saveConfig();
                } else if(state.equals(AuthFlow.getBotState())){
                    code = params.get("code").getFirst();

                    String token = AuthFlow.getUserToken(code);

                    plugin.getConfig().set("twitch_bot_token", token);

                    String botUsername = plugin.getConfig().getString("twitch_bot_username");
                    String id = AuthFlow.getUserId(botUsername, token);

                    plugin.getConfig().set("twitch_bot_id", id);

                    plugin.saveConfig();
                } else {
                    throw new UnauthorizedResponse();
                }

                plugin.reloadConfig();
            }
        });
    }

}
