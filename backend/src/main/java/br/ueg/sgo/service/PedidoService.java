package br.ueg.sgo.service;

import br.ueg.sgo.service.AuditoriaService;
import br.ueg.sgo.config.Sessao;
import br.ueg.sgo.model.Fornecedor;
import br.ueg.sgo.repository.FornecedorRepository;
import br.ueg.sgo.model.Obra;
import br.ueg.sgo.repository.ObraRepository;
import br.ueg.sgo.model.PedidoItem;
import br.ueg.sgo.model.PedidoOrcamento;
import br.ueg.sgo.model.DestinatarioTipo;
import br.ueg.sgo.model.StatusPedido;
import br.ueg.sgo.repository.PedidoRepository;
import br.ueg.sgo.service.SequenciaService;
import br.ueg.sgo.exception.NaoEncontradoException;
import br.ueg.sgo.exception.RegraNegocioException;
import br.ueg.sgo.service.WhatsappService;
import br.ueg.sgo.model.Perfil;
import br.ueg.sgo.model.Permissao;
import br.ueg.sgo.service.AcessoService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class PedidoService {

    private final PedidoRepository pedidos;
    private final FornecedorRepository fornecedores;
    private final ObraRepository obras;
    private final SequenciaService sequencia;
    private final AcessoService acesso;
    private final AuditoriaService auditoria;
    private final WhatsappService whatsapp;
    private final RelatorioService relatorios;

    public PedidoService(PedidoRepository pedidos,
                         FornecedorRepository fornecedores,
                         ObraRepository obras,
                         SequenciaService sequencia,
                         AcessoService acesso,
                         AuditoriaService auditoria,
                         WhatsappService whatsapp,
                         RelatorioService relatorios) {
        this.pedidos = pedidos;
        this.fornecedores = fornecedores;
        this.obras = obras;
        this.sequencia = sequencia;
        this.acesso = acesso;
        this.auditoria = auditoria;
        this.whatsapp = whatsapp;
        this.relatorios = relatorios;
    }

    public record ItemPedido(String descricao, BigDecimal quantidade, String unidade, String observacao) {
    }

    @Transactional
    public PedidoOrcamento criarPedido(Sessao sessao, Long obraId, DestinatarioTipo destinatarioTipo,
                                       Long fornecedorId, String destinatarioNome, String contato,
                                       List<ItemPedido> itens) {
        return criarPedido(sessao, obraId, destinatarioTipo, fornecedorId, destinatarioNome, contato,
                null, null, itens);
    }

    @Transactional
    public PedidoOrcamento criarPedido(Sessao sessao, Long obraId, DestinatarioTipo destinatarioTipo,
                                       Long fornecedorId, String destinatarioNome, String contato,
                                       String solicitanteNome, String solicitanteTelefone,
                                       List<ItemPedido> itens) {
        acesso.exigirAcao(sessao, Permissao.COMPRAS, Perfil.ALMOXARIFADO, Perfil.GESTOR, Perfil.FINANCEIRO, Perfil.ADMIN);
        acesso.exigirObra(sessao, obraId);
        validarItens(itens);

        Obra obra = obras.findById(obraId)
                .orElseThrow(() -> new NaoEncontradoException("obra não encontrada"));

        PedidoOrcamento pedido = new PedidoOrcamento();
        pedido.setObra(obra);
        pedido.setDestinatarioTipo(destinatarioTipo == null ? DestinatarioTipo.AVULSO : destinatarioTipo);
        pedido.setStatus(StatusPedido.ENVIADO);
        pedido.setCriadoPor(sessao.usuarioId());
        aplicarDestinatario(pedido, fornecedorId, destinatarioNome, contato);
        aplicarSolicitante(pedido, solicitanteNome, solicitanteTelefone);
        substituirItens(pedido, itens);

        pedido.setNumero(sequencia.proximoNumero("PO"));
        PedidoOrcamento salvo = pedidos.save(pedido);
        auditoria.registrar("PEDIDO", salvo.getId(), "criado",
                null, salvo.getNumero(), sessao.usuarioId());
        return salvo;
    }

    @Transactional
    public PedidoOrcamento atualizarPedido(Sessao sessao, Long pedidoId, DestinatarioTipo destinatarioTipo,
                                           Long fornecedorId, String destinatarioNome, String contato,
                                           List<ItemPedido> itens) {
        return atualizarPedido(sessao, pedidoId, destinatarioTipo, fornecedorId, destinatarioNome, contato,
                null, null, itens);
    }

    @Transactional
    public PedidoOrcamento atualizarPedido(Sessao sessao, Long pedidoId, DestinatarioTipo destinatarioTipo,
                                           Long fornecedorId, String destinatarioNome, String contato,
                                           String solicitanteNome, String solicitanteTelefone,
                                           List<ItemPedido> itens) {
        acesso.exigirAcao(sessao, Permissao.COMPRAS, Perfil.ALMOXARIFADO, Perfil.GESTOR, Perfil.FINANCEIRO, Perfil.ADMIN);

        PedidoOrcamento pedido = pedidos.findById(pedidoId)
                .orElseThrow(() -> new NaoEncontradoException("pedido não encontrado"));
        acesso.exigirObra(sessao, pedido.getObra().getId());

        if (pedido.getStatus() != StatusPedido.ENVIADO) {
            throw new RegraNegocioException("somente pedido ENVIADO pode ser editado");
        }
        validarItens(itens);

        pedido.setDestinatarioTipo(destinatarioTipo == null ? DestinatarioTipo.AVULSO : destinatarioTipo);
        aplicarDestinatario(pedido, fornecedorId, destinatarioNome, contato);
        aplicarSolicitante(pedido, solicitanteNome, solicitanteTelefone);
        substituirItens(pedido, itens);

        auditoria.registrar("PEDIDO", pedidoId, "alterado", null, pedido.getNumero(), sessao.usuarioId());
        return pedidos.save(pedido);
    }

    @Transactional
    public void excluirPedido(Sessao sessao, Long pedidoId) {
        acesso.exigirAcao(sessao, Permissao.COMPRAS, Perfil.ALMOXARIFADO, Perfil.GESTOR, Perfil.FINANCEIRO, Perfil.ADMIN);

        PedidoOrcamento pedido = pedidos.findById(pedidoId)
                .orElseThrow(() -> new NaoEncontradoException("pedido não encontrado"));
        acesso.exigirObra(sessao, pedido.getObra().getId());

        if (pedido.getStatus() == StatusPedido.VIROU_ORDEM) {
            throw new RegraNegocioException("pedido que gerou ordem não pode ser excluído");
        }
        auditoria.registrar("PEDIDO", pedidoId, "exclusao", pedido.getNumero(), null, sessao.usuarioId());
        pedidos.delete(pedido);
        pedidos.flush();
    }

    private void validarItens(List<ItemPedido> itens) {
        if (itens == null || itens.isEmpty()) {
            throw new RegraNegocioException("adicione ao menos um item");
        }
        for (ItemPedido item : itens) {
            if (item.quantidade() == null || item.quantidade().signum() <= 0) {
                throw new RegraNegocioException("quantidade deve ser maior que zero");
            }
            if (item.descricao() == null || item.descricao().isBlank()) {
                throw new RegraNegocioException("descrição do item é obrigatória");
            }
        }
    }

    private void aplicarDestinatario(PedidoOrcamento pedido, Long fornecedorId,
                                     String destinatarioNome, String contato) {
        if (pedido.getDestinatarioTipo() == DestinatarioTipo.FORNECEDOR) {
            Fornecedor fornecedor = fornecedores.findById(fornecedorId)
                    .orElseThrow(() -> new NaoEncontradoException("fornecedor não encontrado"));
            if (!fornecedor.isAtivo()) {
                throw new RegraNegocioException("fornecedor inativo não aparece em novas seleções");
            }
            if (!fornecedor.temContato()) {
                throw new RegraNegocioException("fornecedor sem contato preenchido");
            }
            pedido.setFornecedor(fornecedor);
            pedido.setDestinatarioNome(fornecedor.getNome());
            pedido.setContato(fornecedor.getTelefone() != null ? fornecedor.getTelefone() : fornecedor.getEmail());
        } else {
            if (destinatarioNome == null || destinatarioNome.isBlank() || contato == null || contato.isBlank()) {
                throw new RegraNegocioException("nome e contato do destinatário são obrigatórios");
            }
            pedido.setFornecedor(null);
            pedido.setDestinatarioNome(destinatarioNome.trim());
            pedido.setContato(contato.trim());
        }
    }

    private void aplicarSolicitante(PedidoOrcamento pedido, String solicitanteNome,
                                    String solicitanteTelefone) {
        pedido.setSolicitanteNome(normalizar(solicitanteNome));
        pedido.setSolicitanteTelefone(normalizar(solicitanteTelefone));
    }

    private String normalizar(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }

    private void substituirItens(PedidoOrcamento pedido, List<ItemPedido> itens) {
        pedido.getItens().clear();
        for (ItemPedido item : itens) {
            pedido.adicionarItem(new PedidoItem(item.descricao().trim(), item.quantidade(),
                    item.unidade() == null || item.unidade().isBlank() ? "UN" : item.unidade(), item.observacao()));
        }
    }

    @Transactional
    public void cancelarPedido(Sessao sessao, Long pedidoId) {
        acesso.exigirAcao(sessao, Permissao.COMPRAS, Perfil.ALMOXARIFADO, Perfil.GESTOR, Perfil.FINANCEIRO, Perfil.ADMIN);

        PedidoOrcamento pedido = pedidos.findById(pedidoId)
                .orElseThrow(() -> new NaoEncontradoException("pedido não encontrado"));
        acesso.exigirObra(sessao, pedido.getObra().getId());

        if (pedido.getStatus() != StatusPedido.ENVIADO) {
            throw new RegraNegocioException("somente pedido ENVIADO pode ser cancelado");
        }
        pedido.setStatus(StatusPedido.CANCELADO);
        pedidos.save(pedido);
        auditoria.registrar("PEDIDO", pedidoId, "status", StatusPedido.ENVIADO, StatusPedido.CANCELADO, sessao.usuarioId());
    }

    @Transactional(readOnly = true)
    public PedidoOrcamento buscarPedido(Sessao sessao, Long pedidoId) {
        PedidoOrcamento pedido = pedidos.findById(pedidoId)
                .orElseThrow(() -> new NaoEncontradoException("pedido não encontrado"));
        acesso.exigirObra(sessao, pedido.getObra().getId());
        return pedido;
    }

    @Transactional(readOnly = true)
    public List<PedidoOrcamento> listarPedidos(Sessao sessao, Long obraId) {
        if (obraId != null) {
            acesso.exigirObra(sessao, obraId);
        }
        return pedidos.findAll().stream()
                .filter(p -> (obraId == null || p.getObra().getId().equals(obraId)))
                .filter(p -> sessao.temObra(p.getObra().getId()))
                .sorted((a, b) -> Long.compare(b.getId(), a.getId()))
                .toList();
    }

    /**
     * Monta o link wa.me com a mensagem do pedido (RF34). Quando o destinatário
     * é avulso, usa o telefone digitado no próprio pedido.
     */
    public String linkWhatsapp(PedidoOrcamento pedido) {
        String telefone = WhatsappService.normalizarTelefone(telefoneWhatsapp(pedido));
        if (telefone.isEmpty()) {
            throw new RegraNegocioException("destinatário sem telefone para WhatsApp");
        }
        return "https://wa.me/" + telefone + "?text="
                + java.net.URLEncoder.encode(textoWhatsapp(pedido), java.nio.charset.StandardCharsets.UTF_8);
    }

    public String telefoneWhatsapp(PedidoOrcamento pedido) {
        if (temTelefone(pedido.getContato())) {
            return pedido.getContato();
        }
        if (pedido.getFornecedor() != null && temTelefone(pedido.getFornecedor().getTelefone())) {
            return pedido.getFornecedor().getTelefone();
        }
        return null;
    }

    private boolean temTelefone(String valor) {
        return valor != null && valor.replaceAll("\\D", "").length() >= 10;
    }

    public String textoWhatsapp(PedidoOrcamento pedido) {
        StringBuilder texto = new StringBuilder();
        texto.append("Olá! Segue pedido de orçamento ").append(pedido.getNumero())
                .append(" da obra ").append(pedido.getObra().getNome()).append(".\n");
        for (PedidoItem item : pedido.getItens()) {
            texto.append("- ").append(item.getQuantidade().stripTrailingZeros().toPlainString())
                    .append(" ").append(item.getUnidade()).append(" ")
                    .append(item.getDescricao()).append("\n");
        }
        texto.append("Obrigado!");
        return texto.toString();
    }

    @Transactional(readOnly = true)
    public WhatsappService.Resultado enviarWhatsapp(Sessao sessao, Long pedidoId) {
        PedidoOrcamento pedido = buscarPedido(sessao, pedidoId);
        byte[] pdf = relatorios.pedido(pedido, sessao.nome());
        return whatsapp.enviarDocumento(telefoneWhatsapp(pedido), pdf,
                pedido.getNumero() + ".pdf",
                "Pedido de orçamento " + pedido.getNumero());
    }
}
