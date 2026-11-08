package br.ueg.sgo.controller;

import br.ueg.sgo.config.Sessao;
import br.ueg.sgo.model.Gasto;
import br.ueg.sgo.model.Obra;
import br.ueg.sgo.model.StatusPagamento;
import br.ueg.sgo.model.TipoPagamento;
import br.ueg.sgo.service.PagamentoService;
import br.ueg.sgo.service.ExportacaoService;
import br.ueg.sgo.service.Pagina;
import br.ueg.sgo.service.Paginacao;
import br.ueg.sgo.service.RelatorioService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api")
public class PagamentoController {

    private static final MediaType CSV = new MediaType("text", "csv", StandardCharsets.UTF_8);

    private final PagamentoService pagamentos;
    private final ExportacaoService exportacao;
    private final RelatorioService relatorios;

    public PagamentoController(PagamentoService pagamentos, ExportacaoService exportacao,
                               RelatorioService relatorios) {
        this.pagamentos = pagamentos;
        this.exportacao = exportacao;
        this.relatorios = relatorios;
    }

    @GetMapping("/pagamentos")
    public List<PagamentoService.PagamentoView> listar(
            Sessao sessao,
            @RequestParam(required = false) TipoPagamento tipo,
            @RequestParam(required = false) StatusPagamento status,
            @RequestParam(required = false) Long obraId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim,
            @RequestParam(required = false) Integer pagina,
            @RequestParam(required = false) Integer tamanho,
            HttpServletResponse response) {
        List<PagamentoService.PagamentoView> todos =
                pagamentos.listar(sessao, tipo, status, obraId, inicio, fim);
        Pagina<PagamentoService.PagamentoView> resultado = Paginacao.paginar(todos, pagina, tamanho);
        Paginacao.cabecalhos(response, resultado);
        return resultado.itens();
    }

    @PostMapping("/pagamentos/{id}/pagar")
    public Gasto pagar(Sessao sessao, @PathVariable Long id,
                       @RequestParam(required = false)
                       @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data) {
        return pagamentos.pagar(sessao, id, data);
    }

    @DeleteMapping("/pagamentos/{id}")
    public void excluir(Sessao sessao, @PathVariable Long id) {
        pagamentos.excluir(sessao, id);
    }

    @GetMapping("/pagamentos/pdf")
    public ResponseEntity<byte[]> pagamentosPdf(
            Sessao sessao,
            @RequestParam(required = false) TipoPagamento tipo,
            @RequestParam(required = false) StatusPagamento status,
            @RequestParam(required = false) Long obraId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim) {
        List<PagamentoService.PagamentoView> lista =
                pagamentos.listar(sessao, tipo, status, obraId, inicio, fim);
        Obra obra = obraId == null ? null : pagamentos.buscarObra(sessao, obraId);
        byte[] pdf = relatorios.pagamentos(lista, obra, tipo, status, inicio, fim, sessao.nome());
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"pagamentos.pdf\"")
                .body(pdf);
    }

    @GetMapping(value = "/pagamentos.csv", produces = "text/csv")
    public ResponseEntity<byte[]> pagamentosCsv(
            Sessao sessao,
            @RequestParam(required = false) TipoPagamento tipo,
            @RequestParam(required = false) StatusPagamento status,
            @RequestParam(required = false) Long obraId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim) {
        return csv(exportacao.pagamentos(sessao, tipo, status, obraId, inicio, fim));
    }

    private ResponseEntity<byte[]> csv(ExportacaoService.ArquivoCsv arquivo) {
        return ResponseEntity.ok()
                .contentType(CSV)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + arquivo.nome() + "\"")
                .body(arquivo.bytes());
    }
}
