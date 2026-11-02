package br.ueg.sgo.config;

import br.ueg.sgo.model.Perfil;

import java.util.Set;

public record Sessao(long usuarioId, String nome, Perfil perfil, Set<Long> obras,
                     Long obraAtual, boolean deveTrocarSenha) {

    public boolean isAdmin() {
        return perfil == Perfil.ADMIN;
    }

    public boolean temObra(long obraId) {
        return isAdmin() || obras.contains(obraId);
    }

    public boolean podeVerPix() {
        return perfil == Perfil.ADMIN || perfil == Perfil.FINANCEIRO;
    }
}
