package br.ueg.sgo.model;

import java.util.EnumSet;
import java.util.Set;

/**
 * Telas que podem ser liberadas individualmente para um usuário.
 *
 * <p>O perfil ADMIN tem acesso total e não depende desta lista. Usuários com
 * perfil USUARIO recebem exatamente as permissões marcadas pelo administrador.
 * Os perfis antigos (GESTOR, FINANCEIRO e ALMOXARIFADO) continuam existindo para
 * compatibilidade com dados já gravados e recebem um conjunto padrão.</p>
 */
public enum Permissao {

    PAINEL("Painel"),
    DIARIAS("Diárias"),
    PAGAMENTOS("Pagamentos"),
    GASTOS("Gastos"),
    COMPRAS("Pedidos e Solicitação de Pagamento"),
    PRESTACOES("Prestação de contas"),
    FERRAMENTAS("Ferramentas"),
    LOCACOES("Locação de ferramentas"),
    OBRAS("Obras"),
    FORNECEDORES("Fornecedores"),
    FUNCIONARIOS("Funcionários");

    private final String rotulo;

    Permissao(String rotulo) {
        this.rotulo = rotulo;
    }

    public String getRotulo() {
        return rotulo;
    }

    /** Permissões concedidas automaticamente aos perfis antigos. */
    public static Set<Permissao> padrao(Perfil perfil) {
        return switch (perfil) {
            case ADMIN -> EnumSet.allOf(Permissao.class);
            case GESTOR, FINANCEIRO -> EnumSet.of(PAINEL, DIARIAS, PAGAMENTOS, GASTOS,
                    COMPRAS, PRESTACOES, LOCACOES);
            case ALMOXARIFADO -> EnumSet.of(PAINEL, COMPRAS, FERRAMENTAS, LOCACOES);
            case USUARIO -> EnumSet.noneOf(Permissao.class);
        };
    }
}
