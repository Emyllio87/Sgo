package br.ueg.sgo.controller;

import br.ueg.sgo.config.Sessao;
import br.ueg.sgo.model.Ferramenta;
import br.ueg.sgo.model.FerramentaObra;
import br.ueg.sgo.service.FerramentaService;
import br.ueg.sgo.service.RelatorioService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class FerramentaController {

    private final FerramentaService ferramentas;
    private final RelatorioService relatorios;

    public FerramentaController(FerramentaService ferramentas, RelatorioService relatorios) {
        this.ferramentas = ferramentas;
        this.relatorios = relatorios;
    }

    public record FerramentaRequest(String nome, String unidade, String observacao) {
    }

    @GetMapping("/obras/{obraId}/ferramentas")
    public List<FerramentaService.FerramentaView> listar(Sessao sessao,
                                                         @PathVariable Long obraId) {
        return ferramentas.listar(sessao, obraId);
    }

    @GetMapping("/obras/{obraId}/ferramentas/pdf")
    public ResponseEntity<byte[]> pdf(Sessao sessao, @PathVariable Long obraId) {
        var obra = ferramentas.buscarObra(sessao, obraId);
        var lista = ferramentas.listar(sessao, obraId);
        byte[] pdf = relatorios.ferramentas(obra, lista, sessao.nome());
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"ferramentas-obra-" + obraId + ".pdf\"")
                .body(pdf);
    }

    @PostMapping("/ferramentas")
    public Ferramenta cadastrar(Sessao sessao,
                                @RequestBody FerramentaRequest req) {
        return ferramentas.cadastrar(sessao, req.nome(), req.unidade(), req.observacao());
    }

    @PutMapping("/ferramentas/{id}")
    public Ferramenta atualizar(Sessao sessao, @PathVariable Long id,
                                @RequestBody FerramentaRequest req) {
        return ferramentas.atualizar(sessao, id, req.nome(), req.unidade(), req.observacao());
    }

    @DeleteMapping("/ferramentas/{id}")
    public void excluir(Sessao sessao, @PathVariable Long id) {
        ferramentas.excluir(sessao, id);
    }

    @PutMapping("/ferramentas/{id}/obras/{obraId}")
    public FerramentaObra ajustar(Sessao sessao,
                                  @PathVariable Long id, @PathVariable Long obraId,
                                  @RequestParam int quantidade) {
        return ferramentas.ajustar(sessao, id, obraId, quantidade);
    }
}
