package br.ueg.sgo.model;

import br.ueg.sgo.model.Fornecedor;
import br.ueg.sgo.model.Obra;
import br.ueg.sgo.model.PedidoOrcamento;

import br.ueg.sgo.model.StatusOrdem;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "ordem_compra")
@Getter
@Setter
@NoArgsConstructor
public class OrdemCompra {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "obra_id", nullable = false)
    private Obra obra;

    @Column(nullable = false, length = 20, unique = true)
    private String numero;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "fornecedor_id", nullable = false)
    private Fornecedor fornecedor;

    @OneToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "pedido_id", unique = true)
    private PedidoOrcamento pedido;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "locacao_id")
    private LocacaoFerramenta locacao;

    @Column(length = 160)
    private String assunto;

    @Column(length = 200)
    private String descricao;

    @Column(name = "valor_total", nullable = false, precision = 12, scale = 2)
    private BigDecimal valorTotal;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusOrdem status = StatusOrdem.CRIADA;

    @Column(name = "anexo_caminho", length = 300)
    private String anexoCaminho;

    @Column(name = "anexo_tipo", length = 40)
    private String anexoTipo;

    @Column(name = "anexo_tamanho")
    private Long anexoTamanho;

    @Column(name = "criado_por")
    private Long criadoPor;

    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm = LocalDateTime.now();

    @JsonProperty("locacaoId")
    public Long getLocacaoId() {
        return locacao == null ? null : locacao.getId();
    }
}
