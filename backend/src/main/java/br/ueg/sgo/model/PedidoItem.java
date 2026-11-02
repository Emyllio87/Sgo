package br.ueg.sgo.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "pedido_item")
@Getter
@Setter
@NoArgsConstructor
public class PedidoItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @com.fasterxml.jackson.annotation.JsonIgnore
    @JoinColumn(name = "pedido_id", nullable = false)
    private PedidoOrcamento pedido;

    @Column(nullable = false, length = 200)
    private String descricao;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal quantidade;

    @Column(nullable = false, length = 20)
    private String unidade;

    @Column(length = 200)
    private String observacao;

    public PedidoItem(String descricao, BigDecimal quantidade, String unidade, String observacao) {
        this.descricao = descricao;
        this.quantidade = quantidade;
        this.unidade = unidade;
        this.observacao = observacao;
    }
}
