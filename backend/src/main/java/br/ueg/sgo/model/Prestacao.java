package br.ueg.sgo.model;

import br.ueg.sgo.model.Obra;

import br.ueg.sgo.model.StatusPrestacao;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "prestacao")
@Getter
@Setter
@NoArgsConstructor
public class Prestacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "obra_id", nullable = false)
    private Obra obra;

    @Column(nullable = false, length = 160)
    private String titulo;

    @Column(name = "data_abertura", nullable = false)
    private LocalDate dataAbertura;

    @Column(name = "valor_recebido", nullable = false, precision = 12, scale = 2)
    private BigDecimal valorRecebido;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusPrestacao status = StatusPrestacao.ABERTA;

    @Column(name = "criado_por")
    private Long criadoPor;

    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm = LocalDateTime.now();

    @OneToMany(mappedBy = "prestacao", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("numero asc")
    private List<PrestacaoLancamento> lancamentos = new ArrayList<>();

    public BigDecimal totalDespesas() {
        return lancamentos.stream()
                .map(PrestacaoLancamento::getValor)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal saldo() {
        return valorRecebido.subtract(totalDespesas());
    }
}
