package br.ueg.sgo.controller;

import br.ueg.sgo.config.Sessao;
import br.ueg.sgo.model.CategoriaDespesaCadastro;
import br.ueg.sgo.service.CategoriaDespesaService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/categorias-despesa")
public class CategoriaDespesaController {

    private final CategoriaDespesaService categorias;

    public CategoriaDespesaController(CategoriaDespesaService categorias) {
        this.categorias = categorias;
    }

    public record CategoriaRequest(String nome) {
    }

    public record CategoriaView(Long id, String nome) {
        static CategoriaView de(CategoriaDespesaCadastro categoria) {
            return new CategoriaView(categoria.getId(), categoria.getNome());
        }
    }

    @GetMapping
    public List<CategoriaView> listar(Sessao sessao) {
        return categorias.listar(sessao).stream().map(CategoriaView::de).toList();
    }

    @PostMapping
    public CategoriaView criar(Sessao sessao, @RequestBody CategoriaRequest req) {
        return CategoriaView.de(categorias.criar(sessao, req.nome()));
    }

    @PutMapping("/{id}")
    public CategoriaView atualizar(Sessao sessao, @PathVariable Long id,
                                   @RequestBody CategoriaRequest req) {
        return CategoriaView.de(categorias.atualizar(sessao, id, req.nome()));
    }

    @DeleteMapping("/{id}")
    public void excluir(Sessao sessao, @PathVariable Long id) {
        categorias.excluir(sessao, id);
    }
}
