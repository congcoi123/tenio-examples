package com.tenio.examples.example15;

import com.tenio.common.data.DataCollection;
import com.tenio.common.data.zero.ZeroMap;
import com.tenio.core.command.client.AbstractClientCommandHandler;
import com.tenio.core.command.client.ClientCommandPolicy;
import com.tenio.core.command.client.ExecutionMode;
import com.tenio.core.entity.Player;
import com.tenio.core.handler.AbstractHandler;
import com.tenio.core.handler.event.EventConnectionEstablishedResult;
import com.tenio.core.handler.event.EventPlayerLogin;
import com.tenio.core.network.entity.session.Session;
import com.tenio.core.entity.define.result.ConnectionEstablishedResult;
import com.tenio.spring.boot.annotation.ClientCommand;
import com.tenio.spring.boot.annotation.Component;
import com.tenio.spring.boot.annotation.EventHandler;

/** TenIO protocol for the local leaderboard demo. */
public final class LeaderboardNetwork {

    private static final String PROFILE = "spring-leaderboard";
    static final short SUBMIT_SCORE = 1;

    private LeaderboardNetwork() {
    }

    /** Extracts a short operation code from application ZeroMap requests. */
    @Component(profile = PROFILE)
    public static final class CommandPolicy implements ClientCommandPolicy {

        /** {@inheritDoc} */
        @Override
        public CommandRequest applyPolicy(DataCollection message) {
            if (message instanceof ZeroMap request
                    && request.containsKey("op")
                    && request.getZeroElement("op").getData() instanceof Short operation) {
                return new CommandRequest(operation, request);
            }
            return null;
        }
    }

    /** Admits a local demonstration player and confirms login over TCP. */
    @EventHandler(profile = PROFILE)
    public static final class Login extends AbstractHandler
            implements EventConnectionEstablishedResult<DataCollection>, EventPlayerLogin<Player> {

        /** {@inheritDoc} */
        @Override
        public void onConnectionEstablishedResult(Session session, DataCollection data,
                                                   ConnectionEstablishedResult result) {
            if (result == ConnectionEstablishedResult.SUCCESS && data instanceof ZeroMap request
                    && request.containsKey("name")
                    && request.getZeroElement("name").getData() instanceof String name
                    && ScoreService.isValidPlayerName(name)) {
                api().login(name, session);
            }
        }

        /** {@inheritDoc} */
        @Override
        public void onPlayerLogin(Player player) {
            response().setContent(map().putString("kind", "welcome"))
                    .setRecipientPlayer(player).write();
        }
    }

    /** Records points through the same transactional service used by HTTP. */
    @ClientCommand(value = SUBMIT_SCORE, name = "Submit score", profile = PROFILE,
            execution = ExecutionMode.SESSION,
            requestsPerSecond = 2, burst = 4)
    public static final class SubmitScore extends AbstractClientCommandHandler<Player, DataCollection> {

        private final ScoreService scores;

        SubmitScore(ScoreService scores) {
            this.scores = scores;
        }

        /** {@inheritDoc} */
        @Override
        public void execute(Player player, DataCollection data) {
            var request = (ZeroMap) data;
            var reply = map();
            if (request.containsKey("points")
                    && request.getZeroElement("points").getData() instanceof Integer points) {
                try {
                    var score = scores.submit(player.getIdentity(), points);
                    reply.putString("kind", "score-saved").putLong("id", score.id())
                            .putInteger("points", score.points());
                } catch (IllegalArgumentException exception) {
                    reply.putString("kind", "error").putString("message", exception.getMessage());
                }
            } else {
                reply.putString("kind", "error").putString("message", "Expected integer points");
            }
            response().setContent(reply).setRecipientPlayer(player).write();
        }
    }
}
