package br.ueg.sgo.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "ferramenta")
@Getter
@Setter
@NoArgsConstructor
public class Ferramenta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120, unique = true)
    private String nome;

    @Column(nullable = false, length = 20)
    private String unidade = "UN";

    @Column(length = 300)
    private String observacao;

    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm = LocalDateTime.now();

    public Ferramenta(String nome, String unidade, String observacao) {
        this.nome = nome;
        this.unidade = unidade;
        this.observacao = observacao;
    }
}
