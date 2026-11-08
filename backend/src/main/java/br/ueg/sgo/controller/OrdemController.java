package br.ueg.sgo.controller;

import br.ueg.sgo.config.Sessao;
import br.ueg.sgo.model.OrdemCompra;
import br.ueg.sgo.service.OrdemService;
import br.ueg.sgo.model.Pagamento;
import br.ueg.sgo.exception.NaoEncontradoException;
import br.ueg.sgo.service.AnexoService;
import br.ueg.sgo.service.Pagina;
import br.ueg.sgo.service.Paginacao;
import br.ueg.sgo.service.PdfPreview;
import br.ueg.sgo.service.RelatorioService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/ordens")
public class OrdemController {

    private final OrdemService ordens;
    private final AnexoService anexos;
    private final RelatorioService relatorios;

    public OrdemController(OrdemService ordens,
                           AnexoService anexos,
                           RelatorioService relatorios) {
        this.ordens = ordens;
        this.anexos = anexos;
        this.relatorios = relatorios;
    }

    public record OrdemRequest(Long obraId, Long pedidoId, Long fornecedorId,
                               BigDecimal valorTotal, String anexoCaminho, String anexoTipo,
                               Long anexoTamanho, String descricao, String assunto) {

        public OrdemRequest(Long obraId, Long pedidoId, Long fornecedorId, BigDecimal valorTotal,
                            String anexoCaminho, String anexoTipo, Long anexoTamanho) {
            this(obraId, pedidoId, fornecedorId, valorTotal, anexoCaminho, anexoTipo,
                    anexoTamanho, null, null);
        }
    }

    public record AnexoRequest(String caminho, String tipo) {
    }

    public record OrdemUpdateRequest(Long fornecedorId, BigDecimal valorTotal, String descricao,
                                     String assunto) {

        public OrdemUpdateRequest(Long fornecedorId, BigDecimal valorTotal) {
            this(fornecedorId, valorTotal, null, null);
        }
    }

    public record LinkResponse(String link, String texto) {
    }

    public record EnvioWhatsappResponse(boolean enviado, String idMensagem) {
    }

    @GetMapping
    public List<OrdemCompra> listarOrdens(Sessao sessao,
                                          @RequestParam(required = false) Long obraId,
                                          @RequestParam(required = false) Integer pagina,
                                          @RequestParam(required = false) Integer tamanho,
                                          HttpServletResponse response) {
        Pagina<OrdemCompra> resultado = Paginacao.paginar(
                ordens.listarOrdens(sessao, obraId), pagina, tamanho);
        Paginacao.cabecalhos(response, resultado);
        return resultado.itens();
    }

    @PostMapping
    public OrdemCompra criarOrdem(Sessao sessao,
                                  @RequestBody OrdemRequest req) {
        return ordens.criarOrdem(sessao, req.obraId(), req.pedidoId(),
                req.fornecedorId(), req.valorTotal(), req.anexoCaminho(), req.anexoTipo(),
                req.anexoTamanho(), req.descricao(), req.assunto());
    }

    @GetMapping("/{id}")
    public OrdemCompra buscarOrdem(Sessao sessao, @PathVariable Long id) {
        return ordens.buscarOrdem(sessao, id);
    }

    @PutMapping("/{id}")
    public OrdemCompra atualizar(Sessao sessao, @PathVariable Long id,
                                 @RequestBody OrdemUpdateRequest req) {
        return ordens.atualizar(sessao, id, req.fornecedorId(), req.valorTotal(),
                req.descricao(), req.assunto());
    }

    @PostMapping("/{id}/aprovar")
    public Pagamento aprovar(Sessao sessao, @PathVariable Long id) {
        return ordens.aprovar(sessao, id);
    }

    @PostMapping("/{id}/cancelar")
    public void cancelar(Sessao sessao, @PathVariable Long id) {
        ordens.cancelar(sessao, id);
    }

    @PutMapping("/{id}/anexo")
    public OrdemCompra trocarAnexo(Sessao sessao,
                                   @PathVariable Long id,
                                   @RequestBody AnexoRequest req) {
        return ordens.trocarAnexo(sessao, id, req.caminho(), req.tipo());
    }

    @PostMapping("/{id}/anexo")
    public OrdemCompra enviarAnexo(Sessao sessao,
                                   @PathVariable Long id,
                                   @RequestParam("arquivo") MultipartFile arquivo) {
        AnexoService.ArquivoSalvo salvo = anexos.salvar(arquivo);
        return ordens.trocarAnexo(sessao, id, salvo.caminho(), salvo.tipo(), salvo.tamanho());
    }

    @GetMapping("/{id}/anexo")
    public ResponseEntity<Resource> baixarAnexo(Sessao sessao,
                                                @PathVariable Long id) {
        OrdemCompra ordem = ordens.buscarOrdem(sessao, id);
        if (ordem.getAnexoCaminho() == null) {
            throw new NaoEncontradoException("ordem sem anexo");
        }
        Resource arquivo = anexos.carregar(ordem.getAnexoCaminho());
        MediaType tipo = ordem.getAnexoTipo() == null
                ? MediaType.APPLICATION_OCTET_STREAM
                : MediaType.parseMediaType(ordem.getAnexoTipo());
        return ResponseEntity.ok()
                .contentType(tipo)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"" + ordem.getNumero() + extrairExtensao(ordem.getAnexoCaminho()) + "\"")
                .body(arquivo);
    }

    @GetMapping("/{id}/anexo/preview")
    public ResponseEntity<?> visualizarAnexo(Sessao sessao, @PathVariable Long id) {
        OrdemCompra ordem = ordens.buscarOrdem(sessao, id);
        if (ordem.getAnexoCaminho() == null) {
            throw new NaoEncontradoException("ordem sem anexo");
        }
        String tipo = ordem.getAnexoTipo() == null ? "" : ordem.getAnexoTipo();
        if (tipo.equals(MediaType.APPLICATION_PDF_VALUE)
                || ordem.getAnexoCaminho().toLowerCase().endsWith(".pdf")) {
            byte[] png = PdfPreview.primeiraPaginaPng(
                    anexos.resolver(ordem.getAnexoCaminho()), 120);
            return ResponseEntity.ok()
                    .contentType(MediaType.IMAGE_PNG)
                    .body(png);
        }
        Resource arquivo = anexos.carregar(ordem.getAnexoCaminho());
        MediaType media = tipo.isBlank()
                ? MediaType.APPLICATION_OCTET_STREAM
                : MediaType.parseMediaType(tipo);
        return ResponseEntity.ok()
                .contentType(media)
                .body(arquivo);
    }

    @DeleteMapping("/{id}/anexo")
    public OrdemCompra removerAnexo(Sessao sessao, @PathVariable Long id) {
        return ordens.removerAnexo(sessao, id);
    }

    @PostMapping("/{id}/reativar")
    public OrdemCompra reativar(Sessao sessao, @PathVariable Long id) {
        return ordens.reativar(sessao, id);
    }

    @DeleteMapping("/{id}")
    public void excluir(Sessao sessao, @PathVariable Long id) {
        ordens.excluir(sessao, id);
    }

    @GetMapping("/{id}/whatsapp")
    public LinkResponse whatsapp(Sessao sessao, @PathVariable Long id) {
        OrdemCompra ordem = ordens.buscarOrdem(sessao, id);
        return new LinkResponse(ordens.linkWhatsapp(ordem), ordens.textoWhatsapp(ordem));
    }

    @PostMapping("/{id}/whatsapp/enviar")
    public EnvioWhatsappResponse enviarWhatsapp(Sessao sessao, @PathVariable Long id) {
        var resultado = ordens.enviarWhatsapp(sessao, id);
        return new EnvioWhatsappResponse(true, resultado.idMensagem());
    }

    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> pdf(Sessao sessao, @PathVariable Long id) {
        OrdemCompra ordem = ordens.buscarOrdem(sessao, id);
        byte[] pdf = relatorios.ordemCompra(ordem, sessao.nome());
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"" + ordem.getNumero() + ".pdf\"")
                .body(pdf);
    }

    private String extrairExtensao(String caminho) {
        int ponto = caminho.lastIndexOf('.');
        return ponto < 0 ? "" : caminho.substring(ponto);
    }
}
