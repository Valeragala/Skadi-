package dev.dimasik.client.system.network.proxy;

import com.google.common.net.HostAndPort;
import io.netty.handler.proxy.ProxyHandler;
import io.netty.handler.proxy.Socks4ProxyHandler;
import io.netty.handler.proxy.Socks5ProxyHandler;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

/** An immutable snapshot shared by the settings screen and connection threads. */
public record ProxySettings(boolean enabled, Type type, String address, String username, String password) {
    public enum Type { SOCKS5, SOCKS4 }

    public ProxySettings {
        type = type == null ? Type.SOCKS5 : type;
        address = address == null ? "" : address.trim();
        username = username == null ? "" : username;
        password = password == null ? "" : password;
    }

    public static ProxySettings defaults() {
        return new ProxySettings(false, Type.SOCKS5, "", "", "");
    }

    public HostAndPort endpoint() {
        HostAndPort endpoint = HostAndPort.fromString(address).requireBracketsForIPv6();
        if (endpoint.getHost().isBlank() || !endpoint.hasPort() || endpoint.getPort() < 1
                || endpoint.getHost().chars().anyMatch(c -> Character.isWhitespace(c) || c == '/' || c == '@')) {
            throw new IllegalArgumentException("Укажите адрес:порт, например 127.0.0.1:1080");
        }
        return endpoint;
    }

    public void validate() {
        // Disabling must remain possible even after clearing or mistyping the address.
        if (!enabled) return;
        endpoint();
        if (type == Type.SOCKS5) {
            if (username.isEmpty() != password.isEmpty()) {
                throw new IllegalArgumentException("Заполните логин и пароль или оставьте оба пустыми");
            }
            if (username.getBytes(StandardCharsets.UTF_8).length > 255
                    || password.getBytes(StandardCharsets.UTF_8).length > 255) {
                throw new IllegalArgumentException("Логин и пароль: максимум 255 байт UTF-8");
            }
        } else if (username.indexOf('\0') >= 0) {
            throw new IllegalArgumentException("Логин SOCKS4 содержит недопустимый символ");
        }
    }

    public ProxyHandler createHandler() {
        validate();
        HostAndPort endpoint = endpoint();
        InetSocketAddress socketAddress = new InetSocketAddress(endpoint.getHost(), endpoint.getPort());
        ProxyHandler handler = type == Type.SOCKS4
                ? new Socks4ProxyHandler(socketAddress, username)
                : username.isEmpty() ? new Socks5ProxyHandler(socketAddress)
                : new Socks5ProxyHandler(socketAddress, username, password);
        handler.setConnectTimeoutMillis(10_000);
        return handler;
    }
}
