package br.ueg.sgo.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "categoria_despesa")
@Getter
@Setter
@NoArgsConstructor
public class CategoriaDespesaCadastro {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 80, unique = true)
    private String nome;

    public CategoriaDespesaCadastro(String nome) {
        this.nome = nome;
    }
}
