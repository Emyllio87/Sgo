package br.ueg.sgo.model;

import br.ueg.sgo.model.Funcionario;
import br.ueg.sgo.model.Obra;
import br.ueg.sgo.model.Pagamento;

import br.ueg.sgo.model.StatusDiaria;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "diaria")
@Getter
@Setter
@NoArgsConstructor
public class Diaria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "obra_id", nullable = false)
    private Obra obra;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "funcionario_id", nullable = false)
    private Funcionario funcionario;

    @Column(nullable = false)
    private LocalDate data;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal valor;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal adicional = BigDecimal.ZERO;

    @Column(length = 300)
    private String observacao;

    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm = LocalDateTime.now();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusDiaria status = StatusDiaria.ABERTA;

    @jakarta.persistence.ManyToOne(fetch = FetchType.LAZY)
    @com.fasterxml.jackson.annotation.JsonIgnore
    @JoinColumn(name = "pagamento_id")
    private Pagamento pagamento;

    /** Período do fechamento ao qual a diária pertence (somente leitura/API). */
    @Transient
    private LocalDate periodoInicio;

    /** Período do fechamento ao qual a diária pertence (somente leitura/API). */
    @Transient
    private LocalDate periodoFim;

    public BigDecimal total() {
        return valor.add(adicional);
    }
}
