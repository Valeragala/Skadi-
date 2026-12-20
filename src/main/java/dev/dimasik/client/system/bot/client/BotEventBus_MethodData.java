package dev.dimasik.client.system.bot.client;

import java.lang.reflect.Method;

record BotEventBus_MethodData(Object source, Method target, byte priority) {
}
