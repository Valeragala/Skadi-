package dev.dimasik.client.system.core;

import dev.dimasik.client.system.integration.VoiceChatUtils;
import dev.dimasik.client.system.integration.VoiceChatUtils2;

import de.maxhenkel.voicechat.api.VoicechatApi;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.events.ClientSoundEvent;
import de.maxhenkel.voicechat.api.events.ClientVoicechatConnectionEvent;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.MergeClientSoundEvent;
import de.maxhenkel.voicechat.api.events.VoicechatDisableEvent;

public final class FabricCommonCompatibilityComponent implements VoicechatPlugin {
   private static final String f_5087 = "dimasik";

   private static void onClientSound(ClientSoundEvent var0) {
      short[] var1 = VoiceChatUtils.m_7166();
      if (var1 != null) {
         var0.setRawAudio(var1);
      }
   }

   private static void onConnection(ClientVoicechatConnectionEvent var0) {
      VoiceChatUtils2.m_4021(var0.isConnected());
      VoiceChatUtils2.m_4017(var0.isConnected() && var0.getVoicechat().isDisabled());
      if (!var0.isConnected()) {
         VoiceChatUtils.m_7164();
      }
   }

   private static void onDisabled(VoicechatDisableEvent var0) {
      VoiceChatUtils2.m_4017(var0.isDisabled());
      if (var0.isDisabled()) {
         VoiceChatUtils.m_7164();
      }
   }

   private static void onMergeClientSound(MergeClientSoundEvent var0) {
      if (VoiceChatUtils.m_7159()) {
         if (var0.getVoicechat().isDisconnected()) {
            VoiceChatUtils2.m_4021(false);
            VoiceChatUtils.m_7164();
         } else if (var0.getVoicechat().isDisabled()) {
            VoiceChatUtils2.m_4017(true);
            VoiceChatUtils.m_7164();
         } else {
            VoiceChatUtils2.m_4021(true);
            VoiceChatUtils2.m_4017(false);
            short[] var1 = VoiceChatUtils.m_7163(960);
            if (var1 != null) {
               var0.mergeAudio(var1);
            }
         }
      }
   }

   public String getPluginId() {
      return f_5087;
   }

   public void initialize(VoicechatApi var1) {
      VoiceChatUtils2.m_4016(true);
   }

   public void registerEvents(EventRegistration var1) {
      var1.registerEvent(MergeClientSoundEvent.class, FabricCommonCompatibilityComponent::onMergeClientSound);
      var1.registerEvent(ClientSoundEvent.class, FabricCommonCompatibilityComponent::onClientSound);
      var1.registerEvent(ClientVoicechatConnectionEvent.class, FabricCommonCompatibilityComponent::onConnection);
      var1.registerEvent(VoicechatDisableEvent.class, FabricCommonCompatibilityComponent::onDisabled);
   }
}
