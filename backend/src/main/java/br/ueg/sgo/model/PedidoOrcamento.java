package br.ueg.sgo.model;

import br.ueg.sgo.model.Fornecedor;
import br.ueg.sgo.model.Obra;

import br.ueg.sgo.model.DestinatarioTipo;
import br.ueg.sgo.model.StatusPedido;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "pedido_orcamento")
@Getter
@Setter
@NoArgsConstructor
public class PedidoOrcamento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "obra_id", nullable = false)
    private Obra obra;

    @Column(nullable = false, length = 20, unique = true)
    private String numero;

    @Enumerated(EnumType.STRING)
    @Column(name = "destinatario_tipo", nullable = false, length = 20)
    private DestinatarioTipo destinatarioTipo;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "fornecedor_id")
    private Fornecedor fornecedor;

    @Column(name = "destinatario_nome", length = 160)
    private String destinatarioNome;

    @Column(length = 120)
    private String contato;

    @Column(name = "solicitante_nome", length = 160)
    private String solicitanteNome;

    @Column(name = "solicitante_telefone", length = 20)
    private String solicitanteTelefone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusPedido status = StatusPedido.ENVIADO;

    @Column(name = "criado_por")
    private Long criadoPor;

    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm = LocalDateTime.now();

    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<PedidoItem> itens = new ArrayList<>();

    public void adicionarItem(PedidoItem item) {
        item.setPedido(this);
        itens.add(item);
    }
}
