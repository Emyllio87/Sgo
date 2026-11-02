package br.ueg.sgo.controller;

import br.ueg.sgo.config.Sessao;
import br.ueg.sgo.model.Funcionario;
import br.ueg.sgo.service.FuncionarioService;
import br.ueg.sgo.model.StatusUsuario;
import br.ueg.sgo.service.Pagina;
import br.ueg.sgo.service.Paginacao;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api")
public class FuncionarioController {

    private final FuncionarioService funcionarios;

    public FuncionarioController(FuncionarioService funcionarios) {
        this.funcionarios = funcionarios;
    }

    public record FuncionarioRequest(String nome, String cpf, String funcao, String telefone,
                                     BigDecimal valorDiaria, String tipoChavePix, String chavePix) {
    }

    public record FuncionarioView(Long id, Long obraId, String nome, String cpf, String funcao,
                                  String telefone, BigDecimal valorDiaria, String tipoChavePix,
                                  String chavePix, StatusUsuario status) {
        static FuncionarioView de(Funcionario f, boolean verPix) {
            return new FuncionarioView(f.getId(), f.getObra().getId(), f.getNome(), f.getCpf(),
                    f.getFuncao(), f.getTelefone(), f.getValorDiaria(),
                    verPix ? f.getTipoChavePix() : null,
                    verPix ? f.getChavePix() : null, f.getStatus());
        }
    }

    @GetMapping("/obras/{obraId}/funcionarios")
    public List<FuncionarioView> funcionarios(Sessao sessao,
                                              @PathVariable Long obraId,
                                              @RequestParam(defaultValue = "true") boolean ativos,
                                              @RequestParam(required = false) Integer pagina,
                                              @RequestParam(required = false) Integer tamanho,
                                              HttpServletResponse response) {
        Pagina<Funcionario> resultado = Paginacao.paginar(
                funcionarios.listarFuncionarios(sessao, obraId, ativos), pagina, tamanho);
        Paginacao.cabecalhos(response, resultado);
        return resultado.itens().stream()
                .map(f -> FuncionarioView.de(f, sessao.podeVerPix()))
                .toList();
    }

    @PostMapping("/obras/{obraId}/funcionarios")
    public FuncionarioView criarFuncionario(Sessao sessao,
                                            @PathVariable Long obraId,
                                            @RequestBody FuncionarioRequest req) {
        return FuncionarioView.de(funcionarios.criarFuncionario(sessao, obraId, req.nome(), req.cpf(),
                req.funcao(), req.telefone(), req.valorDiaria(), req.tipoChavePix(), req.chavePix()),
                sessao.podeVerPix());
    }

    @PutMapping("/funcionarios/{id}")
    public FuncionarioView atualizarFuncionario(Sessao sessao, @PathVariable Long id,
                                                @RequestBody FuncionarioRequest req) {
        return FuncionarioView.de(funcionarios.atualizarFuncionario(sessao, id, req.nome(), req.cpf(),
                req.funcao(), req.telefone(), req.valorDiaria(), req.tipoChavePix(), req.chavePix()),
                sessao.podeVerPix());
    }

    @PatchMapping("/funcionarios/{id}/inativar")
    public void inativarFuncionario(Sessao sessao, @PathVariable Long id) {
        funcionarios.inativarFuncionario(sessao, id);
    }

    @PatchMapping("/funcionarios/{id}/reativar")
    public void reativarFuncionario(Sessao sessao, @PathVariable Long id) {
        funcionarios.reativarFuncionario(sessao, id);
    }

    @DeleteMapping("/funcionarios/{id}")
    public void excluirFuncionario(Sessao sessao, @PathVariable Long id) {
        funcionarios.excluirFuncionario(sessao, id);
    }
}
