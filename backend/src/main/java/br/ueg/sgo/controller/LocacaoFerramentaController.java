package br.ueg.sgo.controller;

import br.ueg.sgo.config.Sessao;
import br.ueg.sgo.model.RecorrenciaLocacao;
import br.ueg.sgo.model.StatusLocacao;
import br.ueg.sgo.service.LocacaoFerramentaService;
import br.ueg.sgo.service.RelatorioService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api")
public class LocacaoFerramentaController {

    private final LocacaoFerramentaService locacoes;
    private final RelatorioService relatorios;

    public LocacaoFerramentaController(LocacaoFerramentaService locacoes,
                                       RelatorioService relatorios) {
        this.locacoes = locacoes;
        this.relatorios = relatorios;
    }

    public record LocacaoRequest(Long obraId, Long fornecedorId, String descricao,
                                 BigDecimal quantidade, String unidade, BigDecimal valor,
                                 RecorrenciaLocacao recorrencia,
                                 LocalDate dataInicio, LocalDate dataVencimento) {
    }

    public record StatusRequest(StatusLocacao status) {
    }

    @GetMapping("/obras/{obraId}/locacoes")
    public List<LocacaoFerramentaService.LocacaoView> listar(Sessao sessao,
                                                             @PathVariable Long obraId) {
        return locacoes.listar(sessao, obraId);
    }

    @GetMapping("/obras/{obraId}/locacoes/pdf")
    public ResponseEntity<byte[]> pdf(Sessao sessao, @PathVariable Long obraId) {
        var obra = locacoes.buscarObra(sessao, obraId);
        var lista = locacoes.listar(sessao, obraId);
        byte[] pdf = relatorios.locacoes(obra, lista, sessao.nome());
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"locacoes-obra-" + obraId + ".pdf\"")
                .body(pdf);
    }

    @PostMapping("/locacoes")
    public LocacaoFerramentaService.LocacaoView criar(Sessao sessao,
                                                      @RequestBody LocacaoRequest req) {
        return locacoes.criar(sessao, req.obraId(), req.fornecedorId(), req.descricao(),
                req.quantidade(), req.unidade(), req.valor(), req.recorrencia(),
                req.dataInicio(), req.dataVencimento());
    }

    @PutMapping("/locacoes/{id}")
    public LocacaoFerramentaService.LocacaoView atualizar(Sessao sessao, @PathVariable Long id,
                                                          @RequestBody LocacaoRequest req) {
        return locacoes.atualizar(sessao, id, req.obraId(), req.fornecedorId(), req.descricao(),
                req.quantidade(), req.unidade(), req.valor(), req.recorrencia(),
                req.dataInicio(), req.dataVencimento());
    }

    @PatchMapping("/locacoes/{id}/status")
    public LocacaoFerramentaService.LocacaoView atualizarStatus(
            Sessao sessao, @PathVariable Long id, @RequestBody StatusRequest req) {
        return locacoes.atualizarStatus(sessao, id, req.status());
    }

    @PatchMapping("/locacoes/{id}/enviar-pagamento")
    public LocacaoFerramentaService.LocacaoView enviarParaPagamento(
            Sessao sessao, @PathVariable Long id) {
        return locacoes.enviarParaPagamento(sessao, id);
    }

    @PatchMapping("/locacoes/{id}/encerrar")
    public LocacaoFerramentaService.LocacaoView encerrar(Sessao sessao, @PathVariable Long id) {
        return locacoes.encerrar(sessao, id);
    }

    @PatchMapping("/locacoes/{id}/reabrir")
    public LocacaoFerramentaService.LocacaoView reabrir(Sessao sessao, @PathVariable Long id) {
        return locacoes.reabrir(sessao, id);
    }

    @DeleteMapping("/locacoes/{id}")
    public void excluir(Sessao sessao, @PathVariable Long id) {
        locacoes.excluir(sessao, id);
    }
}
