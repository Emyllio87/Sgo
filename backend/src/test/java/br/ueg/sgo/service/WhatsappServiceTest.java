package br.ueg.sgo.service;

import br.ueg.sgo.exception.RegraNegocioException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class WhatsappServiceTest {

    private final RestTemplate http = new RestTemplate();

    private final MockRestServiceServer servidor =
            MockRestServiceServer.bindTo(http).build();

    @Test
    @DisplayName("CT84 - envio pela Cloud API monta a requisição e devolve o id")
    void enviaPelaApi() {
        servidor.expect(requestTo("https://graph.facebook.com/v20.0/123456/messages"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer token-teste"))
                .andExpect(jsonPath("$.messaging_product").value("whatsapp"))
                .andExpect(jsonPath("$.to").value("5562999990000"))
                .andExpect(jsonPath("$.type").value("text"))
                .andExpect(jsonPath("$.text.body").value("Olá, pedido PO-0001"))
                .andRespond(withSuccess("""
                        {"messages":[{"id":"wamid.ABC"}]}
                        """, MediaType.APPLICATION_JSON));

        WhatsappService servico = new WhatsappService(http, "token-teste", "123456", "v20.0");

        WhatsappService.Resultado resultado = servico.enviar("(62) 99999-0000", "Olá, pedido PO-0001");

        servidor.verify();
        assertThat(resultado.idMensagem()).isEqualTo("wamid.ABC");
    }

    @Test
    @DisplayName("CT89 - envio de PDF faz upload da mídia e envia como documento")
    void enviaDocumentoPelaApi() {
        servidor.expect(requestTo("https://graph.facebook.com/v20.0/123456/media"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer token-teste"))
                .andRespond(withSuccess("""
                        {"id":"media-123"}
                        """, MediaType.APPLICATION_JSON));

        servidor.expect(requestTo("https://graph.facebook.com/v20.0/123456/messages"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer token-teste"))
                .andExpect(jsonPath("$.messaging_product").value("whatsapp"))
                .andExpect(jsonPath("$.to").value("5562999990000"))
                .andExpect(jsonPath("$.type").value("document"))
                .andExpect(jsonPath("$.document.id").value("media-123"))
                .andExpect(jsonPath("$.document.filename").value("PO-0001.pdf"))
                .andRespond(withSuccess("""
                        {"messages":[{"id":"wamid.DOC"}]}
                        """, MediaType.APPLICATION_JSON));

        WhatsappService servico = new WhatsappService(http, "token-teste", "123456", "v20.0");

        WhatsappService.Resultado resultado = servico.enviarDocumento("(62) 99999-0000",
                "%PDF-1.4".getBytes(StandardCharsets.UTF_8), "PO-0001.pdf", "Pedido PO-0001");

        servidor.verify();
        assertThat(resultado.idMensagem()).isEqualTo("wamid.DOC");
    }

    @Test
    @DisplayName("CT85 - sem credenciais a integração é recusada com mensagem clara")
    void semCredenciais() {
        WhatsappService servico = new WhatsappService(http, "", "", "v20.0");

        assertThat(servico.configurado()).isFalse();
        assertThatThrownBy(() -> servico.enviar("62999990000", "oi"))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("não configurada");
    }

    @Test
    @DisplayName("CT86 - falha da API vira erro de negócio")
    void falhaDaApi() {
        servidor.expect(requestTo("https://graph.facebook.com/v20.0/123456/messages"))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("""
                                {"error":{"message":"Invalid token"}}
                                """));

        WhatsappService servico = new WhatsappService(http, "token-ruim", "123456", "v20.0");

        assertThatThrownBy(() -> servico.enviar("62999990000", "oi"))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("falha ao enviar WhatsApp");
    }

    @Test
    @DisplayName("CT87 - telefone sem dígitos é recusado")
    void telefoneInvalido() {
        WhatsappService servico = new WhatsappService(http, "token", "123", "v20.0");

        assertThatThrownBy(() -> servico.enviar("sem número", "oi"))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("sem telefone");
    }

    @Test
    @DisplayName("CT88 - normalização prefixa 55 quando necessário")
    void normalizaTelefone() {
        assertThat(WhatsappService.normalizarTelefone("(62) 99999-0000")).isEqualTo("5562999990000");
        assertThat(WhatsappService.normalizarTelefone("5562999990000")).isEqualTo("5562999990000");
        assertThat(WhatsappService.normalizarTelefone(null)).isEmpty();
    }
}
