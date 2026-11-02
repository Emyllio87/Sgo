package br.ueg.sgo.model;

public enum Perfil {
    /** Acesso total e administração de usuários/configurações. */
    ADMIN,
    /** Usuário com permissões de tela escolhidas individualmente. */
    USUARIO,
    /** Perfis antigos, mantidos para compatibilidade com dados existentes. */
    GESTOR, FINANCEIRO, ALMOXARIFADO
}
