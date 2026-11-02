package br.ueg.sgo.controller;

import br.ueg.sgo.config.Sessao;
import br.ueg.sgo.model.Obra;
import br.ueg.sgo.service.ObraService;
import br.ueg.sgo.service.Pagina;
import br.ueg.sgo.service.Paginacao;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/obras")
public class ObraController {

    private final ObraService obras;

    public ObraController(ObraService obras) {
        this.obras = obras;
    }

    public record ObraRequest(String nome, String endereco) {
    }

    @GetMapping
    public List<Obra> obras(Sessao sessao,
                            @RequestParam(defaultValue = "false") boolean todos,
                            @RequestParam(required = false) Long obraId,
                            @RequestParam(required = false) Integer pagina,
                            @RequestParam(required = false) Integer tamanho,
                            HttpServletResponse response) {
        Pagina<Obra> resultado = Paginacao.paginar(
                obras.listarObras(sessao, todos, obraId), pagina, tamanho);
        Paginacao.cabecalhos(response, resultado);
        return resultado.itens();
    }

    @PostMapping
    public Obra criarObra(Sessao sessao, @RequestBody ObraRequest req) {
        return obras.criarObra(sessao, req.nome(), req.endereco());
    }

    @PutMapping("/{id}")
    public Obra atualizarObra(Sessao sessao, @PathVariable Long id, @RequestBody ObraRequest req) {
        return obras.atualizarObra(sessao, id, req.nome(), req.endereco());
    }

    @DeleteMapping("/{id}")
    public void excluirObra(Sessao sessao, @PathVariable Long id) {
        obras.excluirObra(sessao, id);
    }

    @PatchMapping("/{id}/inativar")
    public void inativarObra(Sessao sessao, @PathVariable Long id) {
        obras.inativarObra(sessao, id);
    }

    @PatchMapping("/{id}/reativar")
    public void reativarObra(Sessao sessao, @PathVariable Long id) {
        obras.reativarObra(sessao, id);
    }
}
