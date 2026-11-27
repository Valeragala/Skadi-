package dev.dimasik.client.system.network;


import com.google.gson.JsonObject;

public record ProtocolMessage(ProtocolOpcode opcode, JsonObject data) {
}
