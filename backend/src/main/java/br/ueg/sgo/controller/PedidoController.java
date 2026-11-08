package br.ueg.sgo.controller;

import br.ueg.sgo.config.Sessao;
import br.ueg.sgo.model.PedidoOrcamento;
import br.ueg.sgo.model.DestinatarioTipo;
import br.ueg.sgo.service.PedidoService;
import br.ueg.sgo.service.Pagina;
import br.ueg.sgo.service.Paginacao;
import br.ueg.sgo.service.RelatorioService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/pedidos")
public class PedidoController {

    private final PedidoService pedidos;
    private final RelatorioService relatorios;

    public PedidoController(PedidoService pedidos, RelatorioService relatorios) {
        this.pedidos = pedidos;
        this.relatorios = relatorios;
    }

    public record PedidoRequest(Long obraId, DestinatarioTipo destinatarioTipo, Long fornecedorId,
                                String destinatarioNome, String contato,
                                String solicitanteNome, String solicitanteTelefone,
                                List<PedidoService.ItemPedido> itens) {
    }

    public record LinkResponse(String link, String texto) {
    }

    public record TextoResponse(String texto) {
    }

    public record EnvioWhatsappResponse(boolean enviado, String idMensagem) {
    }

    @PostMapping
    public PedidoOrcamento criarPedido(Sessao sessao,
                                       @RequestBody PedidoRequest req) {
        return pedidos.criarPedido(sessao, req.obraId(), req.destinatarioTipo(),
                req.fornecedorId(), req.destinatarioNome(), req.contato(),
                req.solicitanteNome(), req.solicitanteTelefone(), req.itens());
    }

    @GetMapping("/{id}")
    public PedidoOrcamento buscarPedido(Sessao sessao, @PathVariable Long id) {
        return pedidos.buscarPedido(sessao, id);
    }

    @PutMapping("/{id}")
    public PedidoOrcamento atualizarPedido(Sessao sessao, @PathVariable Long id,
                                           @RequestBody PedidoRequest req) {
        return pedidos.atualizarPedido(sessao, id, req.destinatarioTipo(),
                req.fornecedorId(), req.destinatarioNome(), req.contato(),
                req.solicitanteNome(), req.solicitanteTelefone(), req.itens());
    }

    @DeleteMapping("/{id}")
    public void excluirPedido(Sessao sessao, @PathVariable Long id) {
        pedidos.excluirPedido(sessao, id);
    }

    @GetMapping
    public List<PedidoOrcamento> listarPedidos(Sessao sessao,
                                               @RequestParam(required = false) Long obraId,
                                               @RequestParam(required = false) Integer pagina,
                                               @RequestParam(required = false) Integer tamanho,
                                               HttpServletResponse response) {
        Pagina<PedidoOrcamento> resultado = Paginacao.paginar(
                pedidos.listarPedidos(sessao, obraId), pagina, tamanho);
        Paginacao.cabecalhos(response, resultado);
        return resultado.itens();
    }

    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> pdfPedido(Sessao sessao, @PathVariable Long id) {
        PedidoOrcamento pedido = pedidos.buscarPedido(sessao, id);
        byte[] pdf = relatorios.pedido(pedido, sessao.nome());
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"" + pedido.getNumero() + ".pdf\"")
                .body(pdf);
    }

    @PostMapping("/{id}/cancelar")
    public void cancelarPedido(Sessao sessao, @PathVariable Long id) {
        pedidos.cancelarPedido(sessao, id);
    }

    @PostMapping("/{id}/reativar")
    public PedidoOrcamento reativarPedido(Sessao sessao, @PathVariable Long id) {
        return pedidos.reativarPedido(sessao, id);
    }

    @GetMapping("/{id}/whatsapp")
    public LinkResponse whatsapp(Sessao sessao, @PathVariable Long id) {
        PedidoOrcamento pedido = pedidos.buscarPedido(sessao, id);
        return new LinkResponse(pedidos.linkWhatsapp(pedido), pedidos.textoWhatsapp(pedido));
    }

    @GetMapping("/{id}/texto")
    public TextoResponse texto(Sessao sessao, @PathVariable Long id) {
        PedidoOrcamento pedido = pedidos.buscarPedido(sessao, id);
        return new TextoResponse(pedidos.textoWhatsapp(pedido));
    }

    @PostMapping("/{id}/whatsapp/enviar")
    public EnvioWhatsappResponse enviarWhatsapp(Sessao sessao, @PathVariable Long id) {
        var resultado = pedidos.enviarWhatsapp(sessao, id);
        return new EnvioWhatsappResponse(true, resultado.idMensagem());
    }
}
