package dev.dimasik.client.system.social;

import dev.dimasik.client.system.core.CustomBase;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;

public class IrcInboundHandler extends SimpleChannelInboundHandler<CustomBase> {
   protected void channelRead0(ChannelHandlerContext var1, CustomBase var2) throws Exception {
      var2.m_2589();
   }
}
