package br.ueg.sgo.model;

import br.ueg.sgo.model.Obra;

import br.ueg.sgo.model.CategoriaGasto;
import br.ueg.sgo.model.OrigemGasto;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "gasto")
@Getter
@Setter
@NoArgsConstructor
public class Gasto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "obra_id", nullable = false)
    private Obra obra;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private CategoriaGasto categoria;

    @Column(nullable = false, length = 200)
    private String descricao;

    @Column(name = "fornecedor_nome", length = 160)
    private String fornecedorNome;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal valor;

    @Column(nullable = false)
    private LocalDate data;

    @Enumerated(EnumType.STRING)
    @Column(name = "origem_tipo", nullable = false, length = 20)
    private OrigemGasto origemTipo;

    @Column(name = "origem_id", nullable = false)
    private Long origemId;
}
