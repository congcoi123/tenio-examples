/*
The MIT License

Copyright (c) 2016-2027 kong <congcoi123@gmail.com>

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in
all copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
THE SOFTWARE.
*/

package com.tenio.examples.example0;

import com.tenio.common.data.DataCollection;
import com.tenio.common.data.msgpack.element.MsgPackMap;
import com.tenio.common.data.zero.ZeroMap;
import com.tenio.core.ApplicationLauncher;
import com.tenio.core.bootstrap.annotation.Bootstrap;
import com.tenio.core.bootstrap.annotation.EventHandler;
import com.tenio.core.bootstrap.annotation.Setting;
import com.tenio.core.configuration.CoreConfiguration;
import com.tenio.core.configuration.define.CoreConfigurationType;
import com.tenio.core.entity.Player;
import com.tenio.core.entity.define.result.ConnectionAdmission;
import com.tenio.core.handler.AbstractHandler;
import com.tenio.core.handler.event.EventConnectionEstablishedResult;
import com.tenio.core.handler.event.EventPlayerLogin;
import com.tenio.core.handler.event.EventReceivedMessageFromPlayer;
import com.tenio.core.handler.event.EventServerInitialization;
import com.tenio.core.network.entity.connection.ReliableConnection;
import com.tenio.examples.server.SharedEventKey;
import java.util.Map;

/**
 * Echoes client messages and demonstrates configuration overrides.
 */
@Bootstrap
@EventHandler
public final class TestSimpleServer extends AbstractHandler implements EventConnectionEstablishedResult<ZeroMap>,
        EventPlayerLogin<Player>, EventReceivedMessageFromPlayer<Player, DataCollection>,
        EventServerInitialization {

  private static final String DEFAULT_GREETING = "Welcome to server";

  /**
   * Runs the server with an optional XML path and command-line overrides.
   *
   * @param params TenIO startup arguments
   */

  public static void main(String[] params) {
    ApplicationLauncher.run(TestSimpleServer.class, params);
  }

  @Override
  public void onServerInitialization(String serverName) {
    if (isInfoEnabled()) {
      var tcp = ((CoreConfiguration) configuration()).configuredStreams().get("game");
      var address = configuration().getString(CoreConfigurationType.SERVER_ADDRESS);
      var endpoint = tcp == null ? "disabled" : address + ":" + tcp.config().port();
      info("SIMPLE SERVER", serverName + " | TCP " + endpoint + " | " + greeting());
    }
  }

  @Override
  public void onConnectionEstablishedResult(ConnectionAdmission<ZeroMap> admission) {
    if (admission.isRefused() || admission.message().isEmpty()) {
      return;
    }
    ReliableConnection connection = admission.connection().orElseThrow();
    ZeroMap message = admission.message().orElseThrow();
    api().login(message.getString(SharedEventKey.KEY_PLAYER_LOGIN), connection);
  }

  @Override
  public void onPlayerLogin(Player player) {
    var parcel = map().putString(SharedEventKey.KEY_PLAYER_LOGIN,
            String.format("%s: %s", greeting(), player.getIdentity()));

    response().setContent(parcel).setRecipientPlayer(player).write();
  }

  private String greeting() {
    return ((SimpleConfiguration) configuration()).greeting;
  }

  /**
   * Reads the example's greeting from TenIO extension properties.
   */
  @Setting
  public static final class SimpleConfiguration extends CoreConfiguration {

    private String greeting;

    @Override
    protected void extend(Map<String, String> properties) {
      greeting = properties.getOrDefault("greeting", DEFAULT_GREETING);
    }
  }

  @Override
  public void onReceivedMessageFromPlayer(Player player, DataCollection message) {
    DataCollection parcel = null;
    if (message instanceof ZeroMap request) {
      parcel = map().putString(SharedEventKey.KEY_CLIENT_SERVER_ECHO,
              String.format("Echo(%s): %s", player.getIdentity(),
                      request.getString(SharedEventKey.KEY_CLIENT_SERVER_ECHO)));
    } else if (message instanceof MsgPackMap request) {
      parcel = msgmap().putString(SharedEventKey.KEY_CLIENT_SERVER_ECHO,
              String.format("Echo(%s): %s", player.getIdentity(),
                      request.getString(SharedEventKey.KEY_CLIENT_SERVER_ECHO)));
    }

    response().setContent(parcel).setRecipientPlayer(player).write();
  }
}
