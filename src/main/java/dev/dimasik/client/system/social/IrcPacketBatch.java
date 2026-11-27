package dev.dimasik.client.system.social;

import dev.dimasik.client.system.chat.ChatComponent;
import dev.dimasik.client.system.chat.ChatComponent2;
import dev.dimasik.client.system.network.AuthPacket;
import dev.dimasik.client.system.network.EncryptionPacket;
import dev.dimasik.client.system.network.PingPacket;
import dev.dimasik.client.system.network.UpdatePacket;

import java.util.ArrayList;

public class IrcPacketBatch extends ArrayList<IrcPacket> {
   public IrcPacketBatch() {
      this.add(new AuthPacket(""));
      this.add(new PingPacket());
      this.add(new ChatComponent2(""));
      this.add(new EncryptionPacket());
      this.add(new ChatComponent());
      this.add(new PartyUpdatePacket());
      this.add(new UpdatePacket());
   }
}
