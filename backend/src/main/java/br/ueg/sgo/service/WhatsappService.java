package br.ueg.sgo.service;

import br.ueg.sgo.exception.RegraNegocioException;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Envio de mensagens pela WhatsApp Cloud API (Meta).
 *
 * A integração é opcional: sem WHATSAPP_TOKEN e WHATSAPP_PHONE_ID o sistema
 * continua funcionando com o link wa.me gerado no atendimento manual.
 */
@Service
public class WhatsappService {

    private final RestTemplate http;
    private final String token;
    private final String phoneId;
    private final String apiVersion;

    @Autowired
    public WhatsappService(RestTemplateBuilder builder,
                           @Value("${sgo.whatsapp.token:}") String token,
                           @Value("${sgo.whatsapp.phone-id:}") String phoneId,
                           @Value("${sgo.whatsapp.api-version:v20.0}") String apiVersion) {
        this(builder.build(), token, phoneId, apiVersion);
    }

    WhatsappService(RestTemplate http, String token, String phoneId, String apiVersion) {
        this.http = http;
        this.token = token;
        this.phoneId = phoneId;
        this.apiVersion = apiVersion;
    }

    public record Resultado(String idMensagem) {
    }

    public boolean configurado() {
        return token != null && !token.isBlank() && phoneId != null && !phoneId.isBlank();
    }

    public Resultado enviar(String telefone, String texto) {
        if (!configurado()) {
            throw new RegraNegocioException("integração de WhatsApp não configurada");
        }
        String numero = normalizarTelefone(telefone);
        if (numero.isEmpty()) {
            throw new RegraNegocioException("destinatário sem telefone para WhatsApp");
        }
        if (texto == null || texto.isBlank()) {
            throw new RegraNegocioException("mensagem vazia");
        }

        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("messaging_product", "whatsapp");
        corpo.put("recipient_type", "individual");
        corpo.put("to", numero);
        corpo.put("type", "text");
        corpo.put("text", Map.of("preview_url", false, "body", texto));

        return enviarCorpo(corpo);
    }

    public Resultado enviarDocumento(String telefone, byte[] arquivo, String nomeArquivo, String legenda) {
        if (!configurado()) {
            throw new RegraNegocioException("integração de WhatsApp não configurada");
        }
        String numero = normalizarTelefone(telefone);
        if (numero.isEmpty()) {
            throw new RegraNegocioException("destinatário sem telefone para WhatsApp");
        }
        if (arquivo == null || arquivo.length == 0) {
            throw new RegraNegocioException("arquivo vazio");
        }

        String nome = nomeArquivo == null || nomeArquivo.isBlank() ? "documento.pdf" : nomeArquivo;
        String midia = enviarMidia(arquivo, nome);

        Map<String, Object> documento = new LinkedHashMap<>();
        documento.put("id", midia);
        documento.put("filename", nome);
        if (legenda != null && !legenda.isBlank()) {
            documento.put("caption", legenda);
        }

        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("messaging_product", "whatsapp");
        corpo.put("recipient_type", "individual");
        corpo.put("to", numero);
        corpo.put("type", "document");
        corpo.put("document", documento);

        return enviarCorpo(corpo);
    }

    private String enviarMidia(byte[] arquivo, String nomeArquivo) {
        HttpHeaders cabecalhos = new HttpHeaders();
        cabecalhos.setContentType(MediaType.MULTIPART_FORM_DATA);
        cabecalhos.setBearerAuth(token);

        MultiValueMap<String, Object> formulario = new LinkedMultiValueMap<>();
        formulario.add("messaging_product", "whatsapp");
        formulario.add("type", MediaType.APPLICATION_PDF_VALUE);
        formulario.add("file", new ByteArrayResource(arquivo) {
            @Override
            public String getFilename() {
                return nomeArquivo;
            }
        });

        try {
            ResponseEntity<JsonNode> resposta = http.postForEntity(
                    "https://graph.facebook.com/{versao}/{telefoneId}/media",
                    new HttpEntity<>(formulario, cabecalhos), JsonNode.class, apiVersion, phoneId);
            JsonNode corpoResposta = resposta.getBody();
            String id = corpoResposta == null ? null : corpoResposta.path("id").asText(null);
            if (id == null || id.isBlank()) {
                throw new RegraNegocioException("falha ao enviar WhatsApp: mídia sem identificador");
            }
            return id;
        } catch (RestClientException falha) {
            throw new RegraNegocioException("falha ao enviar WhatsApp: " + falha.getMessage());
        }
    }

    private Resultado enviarCorpo(Map<String, Object> corpo) {
        HttpHeaders cabecalhos = new HttpHeaders();
        cabecalhos.setContentType(MediaType.APPLICATION_JSON);
        cabecalhos.setBearerAuth(token);

        try {
            ResponseEntity<JsonNode> resposta = http.postForEntity(
                    "https://graph.facebook.com/{versao}/{telefoneId}/messages",
                    new HttpEntity<>(corpo, cabecalhos), JsonNode.class, apiVersion, phoneId);
            JsonNode corpoResposta = resposta.getBody();
            String id = corpoResposta == null ? null : corpoResposta.path("messages").path(0).path("id").asText(null);
            return new Resultado(id);
        } catch (RestClientException falha) {
            throw new RegraNegocioException("falha ao enviar WhatsApp: " + falha.getMessage());
        }
    }

    public static String normalizarTelefone(String telefone) {
        String digitos = telefone == null ? "" : telefone.replaceAll("\\D", "");
        if (digitos.isEmpty()) {
            return "";
        }
        if (!digitos.startsWith("55")) {
            digitos = "55" + digitos;
        }
        return digitos;
    }
}
