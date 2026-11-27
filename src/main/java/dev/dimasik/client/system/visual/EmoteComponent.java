package dev.dimasik.client.system.visual;

import dev.dimasik.client.system.core.CustomBase;
import dev.dimasik.client.system.core.CustomComponent;
import dev.dimasik.client.system.network.SessionMessage;
import dev.dimasik.client.system.social.IrcMode;

import java.util.function.Consumer;

public final class EmoteComponent extends CustomBase {
   private final SessionMessage.Class_8QwRzQunfxrDe6RE f_12924;
   private final Consumer<SessionMessage> f_12925;
   private static final String f_12926 = "dimasik_emote_v1";

   public EmoteComponent(String var1, SessionMessage.Class_8QwRzQunfxrDe6RE var2, Consumer<SessionMessage> var3) {
      super(
         new CustomComponent(
            f_12926, var2 == SessionMessage.Class_8QwRzQunfxrDe6RE.PARTY ? IrcMode.PARTY_ONLY : IrcMode.ALL_USERS, var1
         )
      );
      this.f_12924 = var2;
      this.f_12925 = var3;
   }

   @Override
   public void m_2589() {
      SessionMessage var1 = SessionMessage.decode(this.m_2590().m_6193());
      if (var1 != null && var1.scope() == this.f_12924 && this.f_12925 != null) {
         this.f_12925.accept(var1);
      }
   }

   public SessionMessage.Class_8QwRzQunfxrDe6RE m_4660() {
      return this.f_12924;
   }
}
