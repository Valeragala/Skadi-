package dev.dimasik.client.system.network;


import io.netty.channel.Channel;
import io.netty.channel.ChannelPipeline;
import lombok.Generated;

public class NetworkComponent2 {
   private Channel f_17272;
   private ChannelPipeline f_17273;
   private String f_17274;
   private String f_17275;

   @Generated
   public void m_5918(String var1) {
      this.f_17274 = var1;
   }

   @Generated
   public void m_5919(String var1) {
      this.f_17275 = var1;
   }

   @Generated
   public void m_5920(Channel var1) {
      this.f_17272 = var1;
   }

   @Generated
   public void m_5921(ChannelPipeline var1) {
      this.f_17273 = var1;
   }

   @Generated
   public Channel m_5922() {
      return this.f_17272;
   }

   @Generated
   public String m_5923() {
      return this.f_17275;
   }

   @Generated
   public String m_5924() {
      return this.f_17274;
   }

   @Generated
   public ChannelPipeline m_5925() {
      return this.f_17273;
   }
}
