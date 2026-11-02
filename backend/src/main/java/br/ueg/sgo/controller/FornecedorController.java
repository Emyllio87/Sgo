package br.ueg.sgo.controller;

import br.ueg.sgo.config.Sessao;
import br.ueg.sgo.model.Fornecedor;
import br.ueg.sgo.service.FornecedorService;
import br.ueg.sgo.model.StatusUsuario;
import br.ueg.sgo.model.TipoDocumento;
import br.ueg.sgo.service.Pagina;
import br.ueg.sgo.service.Paginacao;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/fornecedores")
public class FornecedorController {

    private final FornecedorService fornecedores;

    public FornecedorController(FornecedorService fornecedores) {
        this.fornecedores = fornecedores;
    }

    public record FornecedorRequest(String nome, TipoDocumento tipoDocumento, String documento,
                                    String contato, String telefone, String email,
                                    String tipoChavePix, String chavePix, Set<Long> obras) {
    }

    public record FornecedorView(Long id, String nome, TipoDocumento tipoDocumento, String documento,
                                 String contato, String telefone, String email,
                                 String tipoChavePix, String chavePix, StatusUsuario status,
                                 Set<Long> obras) {
        static FornecedorView de(Fornecedor f, boolean verPix) {
            return new FornecedorView(f.getId(), f.getNome(), f.getTipoDocumento(), f.getDocumento(),
                    f.getContato(), f.getTelefone(), f.getEmail(),
                    verPix ? f.getTipoChavePix() : null,
                    verPix ? f.getChavePix() : null, f.getStatus(),
                    f.getObras().stream().map(obra -> obra.getId())
                            .collect(java.util.stream.Collectors.toCollection(java.util.LinkedHashSet::new)));
        }
    }

    @GetMapping
    public List<FornecedorView> fornecedores(Sessao sessao,
                                             @RequestParam(defaultValue = "false") boolean todos,
                                             @RequestParam(required = false) Long obraId,
                                             @RequestParam(required = false) Integer pagina,
                                             @RequestParam(required = false) Integer tamanho,
                                             HttpServletResponse response) {
        Pagina<Fornecedor> resultado = Paginacao.paginar(
                fornecedores.listarFornecedores(sessao, todos, obraId), pagina, tamanho);
        Paginacao.cabecalhos(response, resultado);
        return resultado.itens().stream()
                .map(f -> FornecedorView.de(f, sessao.podeVerPix()))
                .toList();
    }

    @PostMapping
    public FornecedorView criarFornecedor(Sessao sessao,
                                          @RequestBody FornecedorRequest req) {
        return FornecedorView.de(fornecedores.criarFornecedor(sessao, req.nome(), req.tipoDocumento(),
                req.documento(), req.telefone(), req.email(), req.tipoChavePix(), req.chavePix(),
                req.contato(), req.obras()), sessao.podeVerPix());
    }

    @PutMapping("/{id}")
    public FornecedorView atualizarFornecedor(Sessao sessao, @PathVariable Long id,
                                              @RequestBody FornecedorRequest req) {
        return FornecedorView.de(fornecedores.atualizarFornecedor(sessao, id, req.nome(),
                req.tipoDocumento(), req.documento(), req.telefone(), req.email(),
                req.tipoChavePix(), req.chavePix(), req.contato(), req.obras()), sessao.podeVerPix());
    }

    @PatchMapping("/{id}/inativar")
    public void inativarFornecedor(Sessao sessao, @PathVariable Long id) {
        fornecedores.inativarFornecedor(sessao, id);
    }

    @PatchMapping("/{id}/reativar")
    public void reativarFornecedor(Sessao sessao, @PathVariable Long id) {
        fornecedores.reativarFornecedor(sessao, id);
    }

    @DeleteMapping("/{id}")
    public void excluirFornecedor(Sessao sessao, @PathVariable Long id) {
        fornecedores.excluirFornecedor(sessao, id);
    }
}
