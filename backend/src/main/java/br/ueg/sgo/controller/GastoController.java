package br.ueg.sgo.controller;

import br.ueg.sgo.config.Sessao;
import br.ueg.sgo.model.Gasto;
import br.ueg.sgo.model.Obra;
import br.ueg.sgo.model.CategoriaGasto;
import br.ueg.sgo.service.GastoService;
import br.ueg.sgo.service.ExportacaoService;
import br.ueg.sgo.service.RelatorioService;
import br.ueg.sgo.service.Pagina;
import br.ueg.sgo.service.Paginacao;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

@RestController
@RequestMapping("/api")
public class GastoController {

    private static final MediaType CSV = new MediaType("text", "csv", StandardCharsets.UTF_8);

    private final GastoService gastos;
    private final ExportacaoService exportacao;
    private final RelatorioService relatorios;

    public GastoController(GastoService gastos, ExportacaoService exportacao,
                           RelatorioService relatorios) {
        this.gastos = gastos;
        this.exportacao = exportacao;
        this.relatorios = relatorios;
    }

    @GetMapping("/gastos")
    public GastoService.ListaGastos gastos(
            Sessao sessao,
            @RequestParam(required = false) Long obraId,
            @RequestParam(required = false) CategoriaGasto categoria,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim,
            @RequestParam(required = false) Integer pagina,
            @RequestParam(required = false) Integer tamanho,
            HttpServletResponse response) {
        GastoService.ListaGastos lista = gastos.listar(sessao, obraId, categoria, inicio, fim);
        Pagina<Gasto> resultado = Paginacao.paginar(lista.itens(), pagina, tamanho);
        Paginacao.cabecalhos(response, resultado);
        return new GastoService.ListaGastos(resultado.itens(), lista.total());
    }

    @GetMapping("/gastos/pdf")
    public ResponseEntity<byte[]> gastosPdf(
            Sessao sessao,
            @RequestParam(required = false) Long obraId,
            @RequestParam(required = false) CategoriaGasto categoria,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim) {
        GastoService.ListaGastos lista = gastos.listar(sessao, obraId, categoria, inicio, fim);
        Obra obra = obraId == null ? null : gastos.buscarObra(sessao, obraId);
        byte[] pdf = relatorios.gastos(lista.itens(), lista.total(), obra, categoria,
                inicio, fim, sessao.nome());
        return pdf(pdf, "gastos.pdf");
    }

    @GetMapping(value = "/gastos.csv", produces = "text/csv")
    public ResponseEntity<byte[]> gastosCsv(
            Sessao sessao,
            @RequestParam(required = false) Long obraId,
            @RequestParam(required = false) CategoriaGasto categoria,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim) {
        return csv(exportacao.gastos(sessao, obraId, categoria, inicio, fim));
    }

    private ResponseEntity<byte[]> csv(ExportacaoService.ArquivoCsv arquivo) {
        return ResponseEntity.ok()
                .contentType(CSV)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + arquivo.nome() + "\"")
                .body(arquivo.bytes());
    }

    private ResponseEntity<byte[]> pdf(byte[] conteudo, String nome) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"" + nome + "\"")
                .body(conteudo);
    }
}
