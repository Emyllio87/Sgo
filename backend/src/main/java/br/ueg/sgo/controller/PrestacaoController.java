package br.ueg.sgo.controller;

import br.ueg.sgo.exception.NaoEncontradoException;

import br.ueg.sgo.config.Sessao;
import br.ueg.sgo.model.Prestacao;
import br.ueg.sgo.model.PrestacaoLancamento;
import br.ueg.sgo.model.CategoriaDespesa;
import br.ueg.sgo.service.AnexoService;
import br.ueg.sgo.service.Pagina;
import br.ueg.sgo.service.Paginacao;
import br.ueg.sgo.service.PrestacaoService;
import br.ueg.sgo.service.RelatorioService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.io.Resource;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/prestacoes")
public class PrestacaoController {

    private final PrestacaoService prestacoes;
    private final AnexoService anexos;
    private final RelatorioService relatorios;

    public PrestacaoController(PrestacaoService prestacoes,
                               AnexoService anexos, RelatorioService relatorios) {
        this.prestacoes = prestacoes;
        this.anexos = anexos;
        this.relatorios = relatorios;
    }

    public record AberturaRequest(Long obraId, String titulo,
                                  @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataAbertura,
                                  BigDecimal valorRecebido) {
    }

    public record LancamentoRequest(String descricao,
                                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data,
                                    BigDecimal valor, CategoriaDespesa categoria,
                                    String categoriaNome, String anexoCaminho,
                                    Long prestacaoAlimentacaoId) {
    }

    @PostMapping
    public Prestacao abrir(Sessao sessao, @RequestBody AberturaRequest req) {
        return prestacoes.abrir(sessao, req.obraId(), req.titulo(),
                req.dataAbertura(), req.valorRecebido());
    }

    @PutMapping("/{id}")
    public Prestacao atualizar(Sessao sessao, @PathVariable Long id,
                               @RequestBody AberturaRequest req) {
        return prestacoes.atualizar(sessao, id, req.titulo(),
                req.dataAbertura(), req.valorRecebido());
    }

    @DeleteMapping("/{id}")
    public void excluirPrestacao(Sessao sessao, @PathVariable Long id) {
        prestacoes.excluirPrestacao(sessao, id);
    }

    @GetMapping
    public java.util.List<Prestacao> listar(Sessao sessao,
                                            @RequestParam(required = false) Long obraId,
                                            @RequestParam(required = false) Integer pagina,
                                            @RequestParam(required = false) Integer tamanho,
                                            HttpServletResponse response) {
        Pagina<Prestacao> resultado = Paginacao.paginar(
                prestacoes.listar(sessao, obraId), pagina, tamanho);
        Paginacao.cabecalhos(response, resultado);
        return resultado.itens();
    }

    @PostMapping("/{id}/lancamentos")
    public PrestacaoLancamento lancar(Sessao sessao,
                                      @PathVariable Long id,
                                      @RequestBody LancamentoRequest req) {
        return prestacoes.lancar(sessao, id, req.descricao(), req.data(),
                req.valor(), req.categoria(), req.categoriaNome(),
                req.anexoCaminho(), req.prestacaoAlimentacaoId());
    }

    @PutMapping("/{id}/lancamentos/{numero}")
    public PrestacaoLancamento atualizarLancamento(Sessao sessao,
                                                   @PathVariable Long id,
                                                   @PathVariable int numero,
                                                   @RequestBody LancamentoRequest req) {
        return prestacoes.atualizarLancamento(sessao, id, numero, req.descricao(), req.data(),
                req.valor(), req.categoria(), req.categoriaNome());
    }

    @PostMapping("/{id}/lancamentos/{numero}/anexo")
    public PrestacaoLancamento enviarAnexo(Sessao sessao,
                                           @PathVariable Long id,
                                           @PathVariable int numero,
                                           @RequestParam("arquivo") MultipartFile arquivo) {
        AnexoService.ArquivoSalvo salvo = anexos.salvar(arquivo);
        return prestacoes.anexar(sessao, id, numero, salvo.caminho(), salvo.tipo(), salvo.tamanho());
    }

    @GetMapping("/{id}/lancamentos/{numero}/anexo")
    public ResponseEntity<Resource> baixarAnexo(Sessao sessao,
                                                @PathVariable Long id,
                                                @PathVariable int numero) {
        PrestacaoLancamento lancamento = prestacoes.buscarLancamento(sessao, id, numero);
        if (lancamento.getAnexoCaminho() == null) {
            throw new br.ueg.sgo.exception.NaoEncontradoException("lançamento sem anexo");
        }
        Resource arquivo = anexos.carregar(lancamento.getAnexoCaminho());
        MediaType tipo = lancamento.getAnexoTipo() == null
                ? MediaType.APPLICATION_OCTET_STREAM
                : MediaType.parseMediaType(lancamento.getAnexoTipo());
        return ResponseEntity.ok()
                .contentType(tipo)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"lancamento-" + numero
                                + extrairExtensao(lancamento.getAnexoCaminho()) + "\"")
                .body(arquivo);
    }

    @DeleteMapping("/{id}/lancamentos/{numero}/anexo")
    public PrestacaoLancamento removerAnexo(Sessao sessao,
                                            @PathVariable Long id,
                                            @PathVariable int numero) {
        return prestacoes.removerAnexo(sessao, id, numero);
    }

    @DeleteMapping("/{id}/lancamentos/{numero}")
    public void excluir(Sessao sessao,
                        @PathVariable Long id, @PathVariable int numero) {
        prestacoes.excluir(sessao, id, numero);
    }

    @GetMapping("/{id}/resumo")
    public PrestacaoService.Resumo resumo(Sessao sessao, @PathVariable Long id) {
        return prestacoes.resumo(sessao, id);
    }

    @PostMapping("/{id}/fechar")
    public PrestacaoService.Resumo fechar(Sessao sessao, @PathVariable Long id) {
        return prestacoes.fechar(sessao, id);
    }

    @PostMapping("/{id}/reabrir")
    public Prestacao reabrir(Sessao sessao, @PathVariable Long id) {
        return prestacoes.reabrir(sessao, id);
    }

    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> pdf(Sessao sessao, @PathVariable Long id) {
        Prestacao prestacao = prestacoes.buscar(sessao, id);
        PrestacaoService.Resumo resumo = prestacoes.resumo(sessao, id);
        byte[] pdf = relatorios.prestacao(prestacao, resumo, sessao.nome());
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"prestacao-" + id + ".pdf\"")
                .body(pdf);
    }

    private String extrairExtensao(String caminho) {
        int ponto = caminho.lastIndexOf('.');
        return ponto < 0 ? "" : caminho.substring(ponto);
    }
}
