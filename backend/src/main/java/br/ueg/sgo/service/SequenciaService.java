package br.ueg.sgo.service;

import br.ueg.sgo.model.Sequencia;
import br.ueg.sgo.repository.SequenciaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

/**
 * Numeração sequencial de pedidos (PO) e solicitações de pagamento (N).
 *
 * A linha da sequência é travada com SELECT ... FOR UPDATE dentro da transação
 * da operação, de modo que dois pedidos simultâneos nunca recebam o mesmo número
 * (RN05). O número nunca é reutilizado, mesmo que o pedido seja cancelado.
 */
@Service
public class SequenciaService {

    private final SequenciaRepository sequencias;

    public SequenciaService(SequenciaRepository sequencias) {
        this.sequencias = sequencias;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public String proximoNumero(String tipo) {
        return proximoNumero(tipo, "-%04d");
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public String proximoNumero(String tipo, String formato) {
        String chave = tipo.toUpperCase(Locale.ROOT);
        Sequencia sequencia = sequencias.travar(chave)
                .orElseGet(() -> sequencias.save(new Sequencia(chave)));
        long valor = sequencia.proximo();
        sequencias.saveAndFlush(sequencia);
        return chave + formato.formatted(valor);
    }
}
