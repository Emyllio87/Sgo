package br.ueg.sgo.model;

import br.ueg.sgo.model.StatusUsuario;
import br.ueg.sgo.model.TipoDocumento;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "fornecedor")
@Getter
@Setter
@NoArgsConstructor
public class Fornecedor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 160)
    private String nome;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_documento", nullable = false, length = 4)
    private TipoDocumento tipoDocumento;

    @Column(nullable = false, length = 14, unique = true)
    private String documento;

    @Column(length = 160)
    private String contato;

    @Column(length = 20)
    private String telefone;

    @Column(length = 160)
    private String email;

    @com.fasterxml.jackson.annotation.JsonProperty(access = com.fasterxml.jackson.annotation.JsonProperty.Access.WRITE_ONLY)
    @Column(name = "tipo_chave_pix", length = 20)
    private String tipoChavePix;

    @com.fasterxml.jackson.annotation.JsonProperty(access = com.fasterxml.jackson.annotation.JsonProperty.Access.WRITE_ONLY)
    @Column(name = "chave_pix", length = 120)
    private String chavePix;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusUsuario status = StatusUsuario.ATIVO;

    public boolean isAtivo() {
        return status == StatusUsuario.ATIVO;
    }

    public boolean temContato() {
        return (telefone != null && !telefone.isBlank()) || (email != null && !email.isBlank());
    }
}
