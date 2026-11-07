package br.ueg.sgo.controller;

import br.ueg.sgo.config.Sessao;
import br.ueg.sgo.model.Diaria;
import br.ueg.sgo.model.Funcionario;
import br.ueg.sgo.model.Obra;
import br.ueg.sgo.model.Pagamento;
import br.ueg.sgo.service.DiariaService;
import br.ueg.sgo.service.Pagina;
import br.ueg.sgo.service.Paginacao;
import br.ueg.sgo.service.RelatorioService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api")
public class DiariaController {

    private final DiariaService diarias;
    private final RelatorioService relatorios;

    public DiariaController(DiariaService diarias, RelatorioService relatorios) {
        this.diarias = diarias;
        this.relatorios = relatorios;
    }

    public record LancamentoRequest(Long funcionarioId,
                                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data,
                                    BigDecimal valor, BigDecimal adicional, String observacao) {
    }

    public record LancamentoTodosRequest(Long obraId,
                                         @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data,
                                         BigDecimal valor, BigDecimal adicional, String observacao) {
    }

    public record FechamentoRequest(Long funcionarioId,
                                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
                                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim) {
    }

    public record FechamentoTodosRequest(Long obraId,
                                         @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
                                         @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim) {
    }

    public record EdicaoRequest(Long funcionarioId,
                                @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data,
                                BigDecimal valor, BigDecimal adicional, String observacao) {
    }

    public record LancamentoResponse(Diaria diaria, boolean avisoDuplicidade) {
    }

    @GetMapping("/funcionarios/{funcionarioId}/diarias/abertas")
    public List<Diaria> abertas(Sessao sessao,
                                @PathVariable Long funcionarioId) {
        return diarias.abertas(sessao, funcionarioId);
    }

    @GetMapping("/diarias/abertas")
    public List<Diaria> abertasDaObra(Sessao sessao,
                                      @RequestParam(required = false) Long obraId) {
        return diarias.abertasPorObra(sessao, obraId);
    }

    @GetMapping("/diarias/abertas/pdf")
    public ResponseEntity<byte[]> pdfAbertas(Sessao sessao,
                                             @RequestParam(required = false) Long obraId,
                                             @RequestParam(required = false) Long funcionarioId) {
        Obra obra = diarias.buscarObra(sessao, obraId);
        List<Diaria> lista = funcionarioId != null
                ? diarias.abertas(sessao, funcionarioId)
                : diarias.abertasPorObra(sessao, obra.getId());
        byte[] pdf = relatorios.pagamentoDiarias(obra, lista, sessao.podeVerPix(), sessao.nome());
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"pagamento-diarias-" + obra.getId() + ".pdf\"")
                .body(pdf);
    }

    @GetMapping("/funcionarios/{funcionarioId}/diarias/historico")
    public List<Diaria> historico(Sessao sessao,
                                  @PathVariable Long funcionarioId,
                                  @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
                                  @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim,
                                  @RequestParam(required = false) Integer pagina,
                                  @RequestParam(required = false) Integer tamanho,
                                  HttpServletResponse response) {
        Pagina<Diaria> resultado = diarias.historico(sessao, funcionarioId, inicio, fim, pagina, tamanho);
        Paginacao.cabecalhos(response, resultado);
        response.setHeader("X-Total-Valor",
                diarias.totalHistorico(sessao, funcionarioId, inicio, fim).toPlainString());
        return resultado.itens();
    }

    @GetMapping("/funcionarios/{funcionarioId}/diarias/pdf")
    public ResponseEntity<byte[]> pdf(Sessao sessao,
                                      @PathVariable Long funcionarioId,
                                      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
                                      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim) {
        Funcionario funcionario = diarias.buscarFuncionario(sessao, funcionarioId);
        List<Diaria> lista = diarias.historico(sessao, funcionarioId, inicio, fim);
        byte[] pdf = relatorios.diarias(funcionario, lista, inicio, fim, sessao.nome());
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"diarias-" + funcionarioId + ".pdf\"")
                .body(pdf);
    }

    @GetMapping("/diarias/historico")
    public List<Diaria> historicoDaObra(Sessao sessao,
                                        @RequestParam(required = false) Long obraId,
                                        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
                                        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim,
                                        @RequestParam(required = false) Integer pagina,
                                        @RequestParam(required = false) Integer tamanho,
                                        HttpServletResponse response) {
        Pagina<Diaria> resultado = diarias.historicoPorObra(sessao, obraId, inicio, fim, pagina, tamanho);
        Paginacao.cabecalhos(response, resultado);
        response.setHeader("X-Total-Valor",
                diarias.totalHistoricoPorObra(sessao, obraId, inicio, fim).toPlainString());
        return resultado.itens();
    }

    @GetMapping("/diarias/pdf")
    public ResponseEntity<byte[]> pdfDaObra(Sessao sessao,
                                            @RequestParam(required = false) Long obraId,
                                            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
                                            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim) {
        Obra obra = diarias.buscarObra(sessao, obraId);
        List<Diaria> lista = diarias.historicoPorObra(sessao, obra.getId(), inicio, fim);
        byte[] pdf = relatorios.diariasDaObra(obra, lista, inicio, fim, sessao.nome());
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"diarias-obra-" + obra.getId() + ".pdf\"")
                .body(pdf);
    }

    @PostMapping("/diarias")
    public LancamentoResponse lancar(Sessao sessao,
                                     @RequestBody LancamentoRequest req) {
        DiariaService.ResultadoLancamento resultado = diarias.lancar(sessao,
                req.funcionarioId(), req.data(), req.valor(), req.adicional(), req.observacao());
        return new LancamentoResponse(resultado.diaria(), resultado.avisoDuplicidade());
    }

    @PostMapping("/diarias/todos")
    public DiariaService.ResultadoLancamentoTodos lancarParaTodos(Sessao sessao,
                                                                  @RequestBody LancamentoTodosRequest req) {
        return diarias.lancarParaTodos(sessao, req.obraId(), req.data(),
                req.valor(), req.adicional(), req.observacao());
    }

    @PostMapping("/diarias/fechar")
    public Pagamento fechar(Sessao sessao,
                            @RequestBody FechamentoRequest req) {
        return diarias.fechar(sessao, req.funcionarioId(), req.inicio(), req.fim());
    }

    @PostMapping("/diarias/fechar-todos")
    public List<Pagamento> fecharTodos(Sessao sessao,
                                       @RequestBody FechamentoTodosRequest req) {
        return diarias.fecharTodos(sessao, req.obraId(), req.inicio(), req.fim());
    }

    @PostMapping("/diarias/reabrir/{pagamentoId}")
    public void reabrir(Sessao sessao, @PathVariable Long pagamentoId) {
        diarias.reabrir(sessao, pagamentoId);
    }

    @PatchMapping("/diarias/{diariaId}")
    public Diaria editar(Sessao sessao,
                         @PathVariable Long diariaId,
                         @RequestBody EdicaoRequest req) {
        return diarias.editar(sessao, diariaId, req.funcionarioId(), req.data(),
                req.valor(), req.adicional(), req.observacao());
    }

    @DeleteMapping("/diarias/{diariaId}")
    public void excluir(Sessao sessao, @PathVariable Long diariaId) {
        diarias.excluir(sessao, diariaId);
    }
}
