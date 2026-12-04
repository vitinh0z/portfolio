package dev.vitinh0z.backend.shared;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ClientIpTest {

    @Test
    void ipv4_ficaComoEsta() {
        assertThat(ClientIp.chave("203.0.113.7")).isEqualTo("203.0.113.7");
    }

    @Test
    void ipv6_mesmoBarra64_mesmaChave() {
        assertThat(ClientIp.chave("2001:db8:abcd:12::1"))
                .isEqualTo(ClientIp.chave("2001:db8:abcd:12:ffff:ffff:ffff:ffff"))
                .isNotEqualTo(ClientIp.chave("2001:db8:abcd:13::1"));
    }
}
