package br.ueg.sgo.model;

import br.ueg.sgo.model.CategoriaDespesa;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "prestacao_lancamento")
@Getter
@Setter
@NoArgsConstructor
public class PrestacaoLancamento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @com.fasterxml.jackson.annotation.JsonIgnore
    @JoinColumn(name = "prestacao_id", nullable = false)
    private Prestacao prestacao;

    @Column(nullable = false)
    private int numero;

    @Column(nullable = false, length = 200)
    private String descricao;

    @Column(nullable = false)
    private LocalDate data;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal valor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private CategoriaDespesa categoria;

    @Column(name = "categoria_nome", length = 80)
    private String categoriaNome;

    @Column(name = "anexo_caminho", length = 300)
    private String anexoCaminho;

    @Column(name = "anexo_tipo", length = 40)
    private String anexoTipo;

    @Column(name = "anexo_tamanho")
    private Long anexoTamanho;
}
