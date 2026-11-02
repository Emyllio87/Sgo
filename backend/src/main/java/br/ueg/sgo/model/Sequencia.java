package br.ueg.sgo.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "sequencia")
@Getter
@Setter
@NoArgsConstructor
public class Sequencia {

    @Id
    @Column(length = 30)
    private String nome;

    @Column(nullable = false)
    private long valor;

    public Sequencia(String nome) {
        this.nome = nome;
    }

    public long proximo() {
        this.valor = this.valor + 1;
        return this.valor;
    }
}
