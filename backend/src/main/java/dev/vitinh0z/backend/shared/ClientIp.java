package dev.vitinh0z.backend.shared;

import jakarta.servlet.http.HttpServletRequest;

import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.HexFormat;

// Chave de "quem é" para limites por IP. No IPv6 usa só o /64: uma única conexão
// costuma ter um /64 inteiro e trocaria de endereço à vontade para furar o limite.
// Atrás de proxy, o IP certo vem de server.forward-headers-strategy=native.
public final class ClientIp {

    private ClientIp() {
    }

    public static String de(HttpServletRequest request) {
        return chave(request.getRemoteAddr());
    }

    static String chave(String ip) {
        try {
            // remoteAddr é sempre um IP literal: getByName não faz consulta DNS.
            InetAddress endereco = InetAddress.getByName(ip);
            if (endereco instanceof Inet6Address) {
                return "v6:" + HexFormat.of().formatHex(endereco.getAddress(), 0, 8);
            }
            return endereco.getHostAddress();
        } catch (UnknownHostException e) {
            return ip;
        }
    }
}
