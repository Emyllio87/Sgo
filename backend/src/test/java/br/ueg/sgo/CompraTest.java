package br.ueg.sgo;

import br.ueg.sgo.config.Sessao;
import br.ueg.sgo.model.Fornecedor;
import br.ueg.sgo.model.OrdemCompra;
import br.ueg.sgo.model.Obra;
import br.ueg.sgo.model.Pagamento;
import br.ueg.sgo.model.PedidoOrcamento;
import br.ueg.sgo.model.DestinatarioTipo;
import br.ueg.sgo.model.StatusOrdem;
import br.ueg.sgo.model.StatusPagamento;
import br.ueg.sgo.model.StatusPedido;
import br.ueg.sgo.service.PedidoService;
import br.ueg.sgo.exception.RegraNegocioException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CompraTest extends TesteBase {

    private List<PedidoService.ItemPedido> itens() {
        return List.of(
                new PedidoService.ItemPedido("Cimento CP II", new BigDecimal("20"), "SC", "obra"),
                new PedidoService.ItemPedido("Areia média", new BigDecimal("3"), "M3", null));
    }

    private PedidoOrcamento novoPedido(Sessao sessao, Obra obra, Fornecedor fornecedor) {
        return pedidoService.criarPedido(sessao, obra.getId(), DestinatarioTipo.FORNECEDOR,
                fornecedor.getId(), null, null, itens());
    }

    @Test
    @DisplayName("CT-IMP-90 - pedido guarda e atualiza os dados do solicitante")
    void dadosDoSolicitante() {
        Obra obra = obra("Obra A");
        Sessao almox = almoxarifado(obra);
        Fornecedor fornecedor = fornecedor("Depósito Central", "11222333000181");

        PedidoOrcamento pedido = pedidoService.criarPedido(almox, obra.getId(),
                DestinatarioTipo.FORNECEDOR, fornecedor.getId(), null, null,
                "Fulano de Tal", "62999990000", itens());

        assertThat(pedido.getSolicitanteNome()).isEqualTo("Fulano de Tal");
        assertThat(pedido.getSolicitanteTelefone()).isEqualTo("62999990000");

        PedidoOrcamento atualizado = pedidoService.atualizarPedido(almox, pedido.getId(),
                DestinatarioTipo.FORNECEDOR, fornecedor.getId(), null, null,
                "Ciclano", "62988887777", itens());

        assertThat(atualizado.getSolicitanteNome()).isEqualTo("Ciclano");
        assertThat(atualizado.getSolicitanteTelefone()).isEqualTo("62988887777");
    }

    @Test
    @DisplayName("CT-IMP-36 - pedido sem itens é recusado")
    void pedidoSemItens() {
        Obra obra = obra("Obra A");
        Sessao almox = almoxarifado(obra);
        Fornecedor fornecedor = fornecedor("Depósito Central", "11222333000181");

        assertThatThrownBy(() -> pedidoService.criarPedido(almox, obra.getId(),
                DestinatarioTipo.FORNECEDOR, fornecedor.getId(), null, null, List.of()))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("ao menos um item");
    }

    @Test
    @DisplayName("CT-IMP-37 - fornecedor sem contato não entra em novo pedido")
    void fornecedorSemContato() {
        Obra obra = obra("Obra A");
        Sessao almox = almoxarifado(obra);
        Fornecedor fornecedor = fornecedor("Sem Contato", "11222333000181");
        fornecedor.setTelefone(null);
        fornecedor.setEmail(null);
        fornecedores.save(fornecedor);

        assertThatThrownBy(() -> novoPedido(almox, obra, fornecedor))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("sem contato");
    }

    @Test
    @DisplayName("CT-IMP-38 - pedidos recebem PO sequencial")
    void numeracaoDePedidos() {
        Obra obra = obra("Obra A");
        Sessao almox = almoxarifado(obra);
        Fornecedor fornecedor = fornecedor("Depósito Central", "11222333000181");

        PedidoOrcamento primeiro = novoPedido(almox, obra, fornecedor);
        PedidoOrcamento segundo = novoPedido(almox, obra, fornecedor);

        assertThat(primeiro.getNumero()).isEqualTo("PO-0001");
        assertThat(segundo.getNumero()).isEqualTo("PO-0002");
    }

    @Test
    @DisplayName("CT-IMP-39 - pedido ENVIADO pode ser cancelado")
    void cancelarPedidoEnviado() {
        Obra obra = obra("Obra A");
        Sessao almox = almoxarifado(obra);
        Fornecedor fornecedor = fornecedor("Depósito Central", "11222333000181");
        PedidoOrcamento pedido = novoPedido(almox, obra, fornecedor);

        pedidoService.cancelarPedido(almox, pedido.getId());

        assertThat(jdbc.queryForObject("select status from pedido_orcamento where id = ?",
                String.class, pedido.getId())).isEqualTo("CANCELADO");
    }

    @Test
    @DisplayName("CT-IMP-40 - pedido que virou ordem não pode ser cancelado (D03)")
    void cancelarPedidoQueVirouOrdem() {
        Obra obra = obra("Obra A");
        Sessao almox = almoxarifado(obra);
        Fornecedor fornecedor = fornecedor("Depósito Central", "11222333000181");
        PedidoOrcamento pedido = novoPedido(almox, obra, fornecedor);

        ordemService.criarOrdem(almox, obra.getId(), pedido.getId(), null,
                new BigDecimal("1200.00"), null, null);

        assertThatThrownBy(() -> pedidoService.cancelarPedido(almox, pedido.getId()))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("somente pedido ENVIADO");
    }

    @Test
    @DisplayName("CT-IMP-41 - pedido vira ordem copiando fornecedor e mantendo número único")
    void pedidoViraOrdem() {
        Obra obra = obra("Obra A");
        Sessao almox = almoxarifado(obra);
        Fornecedor fornecedor = fornecedor("Depósito Central", "11222333000181");
        PedidoOrcamento pedido = novoPedido(almox, obra, fornecedor);

        OrdemCompra ordem = ordemService.criarOrdem(almox, obra.getId(), pedido.getId(), null,
                new BigDecimal("1200.00"), null, null);

        assertThat(ordem.getNumero()).isEqualTo("N.001");
        assertThat(ordem.getFornecedor().getId()).isEqualTo(fornecedor.getId());
        assertThat(jdbc.queryForObject("select status from pedido_orcamento where id = ?",
                String.class, pedido.getId())).isEqualTo("VIROU_ORDEM");
    }

    @Test
    @DisplayName("CT-IMP-42 - ordem direta, sem pedido, também é numerada")
    void ordemDireta() {
        Obra obra = obra("Obra A");
        Sessao almox = almoxarifado(obra);
        Fornecedor fornecedor = fornecedor("Depósito Central", "11222333000181");

        OrdemCompra ordem = ordemService.criarOrdem(almox, obra.getId(), null, fornecedor.getId(),
                new BigDecimal("450.00"), "/anexos/orcamento.pdf", "application/pdf");

        assertThat(ordem.getNumero()).isEqualTo("N.001");
        assertThat(ordem.getStatus()).isEqualTo(StatusOrdem.CRIADA);
        assertThat(ordem.getAnexoTipo()).isEqualTo("application/pdf");
    }

    @Test
    @DisplayName("CT-IMP-43 - aprovar ordem cria pagamento pendente")
    void aprovarCriaPagamento() {
        Obra obra = obra("Obra A");
        Sessao almox = almoxarifado(obra);
        Sessao gestor = gestor(obra);
        Fornecedor fornecedor = fornecedor("Depósito Central", "11222333000181");
        OrdemCompra ordem = ordemService.criarOrdem(almox, obra.getId(), null, fornecedor.getId(),
                new BigDecimal("450.00"), null, null);

        Pagamento pagamento = ordemService.aprovar(gestor, ordem.getId());

        assertThat(pagamento.getStatus()).isEqualTo(StatusPagamento.PENDENTE);
        assertThat(pagamento.getValor()).isEqualByComparingTo("450.00");
        assertThat(pagamento.getOrigemId()).isEqualTo(ordem.getId());
        assertThat(ordemService.buscarOrdem(gestor, ordem.getId()).getStatus())
                .isEqualTo(StatusOrdem.APROVADA);
    }

    @Test
    @DisplayName("CT-IMP-44 - cancelar ordem aprovada remove o pagamento pendente (D04)")
    void cancelarAprovadaRemovePagamento() {
        Obra obra = obra("Obra A");
        Sessao almox = almoxarifado(obra);
        Sessao gestor = gestor(obra);
        Sessao financeiro = financeiro(obra);
        Fornecedor fornecedor = fornecedor("Depósito Central", "11222333000181");
        OrdemCompra ordem = ordemService.criarOrdem(almox, obra.getId(), null, fornecedor.getId(),
                new BigDecimal("450.00"), null, null);
        ordemService.aprovar(gestor, ordem.getId());

        ordemService.cancelar(gestor, ordem.getId());

        assertThat(ordemService.buscarOrdem(gestor, ordem.getId()).getStatus())
                .isEqualTo(StatusOrdem.CANCELADA);
        assertThat(pagamentoService.listar(financeiro, null, null, obra.getId(), null, null)).isEmpty();
    }

    @Test
    @DisplayName("CT-IMP-45 - ordem paga não pode ser cancelada")
    void cancelarOrdemPaga() {
        Obra obra = obra("Obra A");
        Sessao almox = almoxarifado(obra);
        Sessao gestor = gestor(obra);
        Sessao financeiro = financeiro(obra);
        Fornecedor fornecedor = fornecedor("Depósito Central", "11222333000181");
        OrdemCompra ordem = ordemService.criarOrdem(almox, obra.getId(), null, fornecedor.getId(),
                new BigDecimal("450.00"), null, null);
        Pagamento pagamento = ordemService.aprovar(gestor, ordem.getId());
        pagamentoService.pagar(financeiro, pagamento.getId());

        assertThatThrownBy(() -> ordemService.cancelar(gestor, ordem.getId()))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("já paga");
    }

    @Test
    @DisplayName("CT-IMP-46 - anexo pode ser trocado e removido enquanto a ordem não foi paga")
    void trocaERemocaoDeAnexo() {
        Obra obra = obra("Obra A");
        Sessao almox = almoxarifado(obra);
        Fornecedor fornecedor = fornecedor("Depósito Central", "11222333000181");
        OrdemCompra ordem = ordemService.criarOrdem(almox, obra.getId(), null, fornecedor.getId(),
                new BigDecimal("450.00"), null, null);

        OrdemCompra comAnexo = ordemService.trocarAnexo(almox, ordem.getId(),
                "/anexos/novo.pdf", "application/pdf");
        OrdemCompra semAnexo = ordemService.removerAnexo(almox, ordem.getId());

        assertThat(comAnexo.getAnexoCaminho()).isEqualTo("/anexos/novo.pdf");
        assertThat(semAnexo.getAnexoCaminho()).isNull();
    }

    @Test
    @DisplayName("CT-IMP-47 - ordem paga não permite troca de anexo")
    void anexoDeOrdemPaga() {
        Obra obra = obra("Obra A");
        Sessao almox = almoxarifado(obra);
        Sessao gestor = gestor(obra);
        Sessao financeiro = financeiro(obra);
        Fornecedor fornecedor = fornecedor("Depósito Central", "11222333000181");
        OrdemCompra ordem = ordemService.criarOrdem(almox, obra.getId(), null, fornecedor.getId(),
                new BigDecimal("450.00"), null, null);
        Pagamento pagamento = ordemService.aprovar(gestor, ordem.getId());
        pagamentoService.pagar(financeiro, pagamento.getId());

        assertThatThrownBy(() -> ordemService.trocarAnexo(almox, ordem.getId(), "/x.pdf", "application/pdf"))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("paga");
    }

    @Test
    @DisplayName("CT-IMP-49 - pedido ENVIADO pode ser editado e tem os itens substituídos")
    void editarPedidoEnviado() {
        Obra obra = obra("Obra A");
        Sessao almox = almoxarifado(obra);
        Fornecedor fornecedor = fornecedor("Depósito Central", "11222333000181");
        PedidoOrcamento pedido = novoPedido(almox, obra, fornecedor);

        PedidoOrcamento atualizado = pedidoService.atualizarPedido(almox, pedido.getId(),
                DestinatarioTipo.AVULSO, null, "Destino novo", "62999990000",
                List.of(new PedidoService.ItemPedido("Areia", new BigDecimal("5"), "M3", "Lavada")));

        assertThat(atualizado.getDestinatarioTipo()).isEqualTo(DestinatarioTipo.AVULSO);
        assertThat(atualizado.getDestinatarioNome()).isEqualTo("Destino novo");
        assertThat(atualizado.getFornecedor()).isNull();
        assertThat(atualizado.getItens()).extracting("descricao").containsExactly("Areia");
        assertThat(jdbc.queryForObject("select count(*) from pedido_item where pedido_id = ?",
                Integer.class, pedido.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("CT-IMP-50 - pedido ENVIADO pode ser excluído com seus itens")
    void excluirPedidoEnviado() {
        Obra obra = obra("Obra A");
        Sessao almox = almoxarifado(obra);
        Fornecedor fornecedor = fornecedor("Depósito Central", "11222333000181");
        PedidoOrcamento pedido = novoPedido(almox, obra, fornecedor);

        pedidoService.excluirPedido(almox, pedido.getId());

        assertThat(jdbc.queryForObject("select count(*) from pedido_orcamento where id = ?",
                Integer.class, pedido.getId())).isZero();
        assertThat(jdbc.queryForObject("select count(*) from pedido_item where pedido_id = ?",
                Integer.class, pedido.getId())).isZero();
    }

    @Test
    @DisplayName("CT-IMP-51 - pedido que virou ordem não pode ser excluído")
    void excluirPedidoQueVirouOrdem() {
        Obra obra = obra("Obra A");
        Sessao almox = almoxarifado(obra);
        Fornecedor fornecedor = fornecedor("Depósito Central", "11222333000181");
        PedidoOrcamento pedido = novoPedido(almox, obra, fornecedor);
        ordemService.criarOrdem(almox, obra.getId(), pedido.getId(), null,
                new BigDecimal("1200.00"), null, null);

        assertThatThrownBy(() -> pedidoService.excluirPedido(almox, pedido.getId()))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("gerou ordem");
    }

    @Test
    @DisplayName("CT-IMP-93 - solicitação pode ser excluída e libera o pedido de origem")
    void excluirOrdem() {
        Obra obra = obra("Obra A");
        Sessao almox = almoxarifado(obra);
        Sessao gestor = gestor(obra);
        Fornecedor fornecedor = fornecedor("Depósito Central", "11222333000181");
        PedidoOrcamento pedido = novoPedido(almox, obra, fornecedor);
        OrdemCompra ordem = ordemService.criarOrdem(almox, obra.getId(), pedido.getId(), null,
                new BigDecimal("1200.00"), null, null);

        ordemService.excluir(gestor, ordem.getId());

        assertThat(ordemService.listarOrdens(gestor, obra.getId())).isEmpty();
        assertThat(pedidoService.buscarPedido(almox, pedido.getId()).getStatus())
                .isEqualTo(StatusPedido.ENVIADO);
    }

    @Test
    @DisplayName("CT-IMP-94 - solicitação CRIADA pode ter fornecedor e valor editados")
    void editarOrdem() {
        Obra obra = obra("Obra A");
        Sessao almox = almoxarifado(obra);
        Fornecedor fornecedor = fornecedor("Depósito Central", "11222333000181");
        OrdemCompra ordem = ordemService.criarOrdem(almox, obra.getId(), null, fornecedor.getId(),
                new BigDecimal("100.00"), null, null);

        OrdemCompra atualizada = ordemService.atualizar(almox, ordem.getId(),
                fornecedor.getId(), new BigDecimal("250.00"));

        assertThat(atualizada.getValorTotal()).isEqualByComparingTo("250.00");
        assertThat(atualizada.getFornecedor().getId()).isEqualTo(fornecedor.getId());
    }

    @Test
    @DisplayName("CT-IMP-52 - pedido que virou ordem não pode ser editado")
    void editarPedidoQueVirouOrdem() {
        Obra obra = obra("Obra A");
        Sessao almox = almoxarifado(obra);
        Fornecedor fornecedor = fornecedor("Depósito Central", "11222333000181");
        PedidoOrcamento pedido = novoPedido(almox, obra, fornecedor);
        ordemService.criarOrdem(almox, obra.getId(), pedido.getId(), null,
                new BigDecimal("1200.00"), null, null);

        assertThatThrownBy(() -> pedidoService.atualizarPedido(almox, pedido.getId(),
                DestinatarioTipo.AVULSO, null, "Novo", "62999990000", itens()))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("somente pedido ENVIADO");
    }

    @Test
    @DisplayName("CT-IMP-48 - numeração N.001 é única mesmo com criação concorrente (RN05)")
    void numeracaoUnicaSobConcorrencia() throws Exception {
        Obra obra = obra("Obra A");
        Sessao almox = almoxarifado(obra);
        Fornecedor fornecedor = fornecedor("Depósito Central", "11222333000181");

        int total = 8;
        Set<String> numeros = ConcurrentHashMap.newKeySet();
        CountDownLatch inicio = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(total);

        for (int i = 0; i < total; i++) {
            pool.submit(() -> {
                try {
                    inicio.await();
                    OrdemCompra ordem = ordemService.criarOrdem(almox, obra.getId(), null,
                            fornecedor.getId(), new BigDecimal("100.00"), null, null);
                    numeros.add(ordem.getNumero());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        }
        inicio.countDown();
        pool.shutdown();
        assertThat(pool.awaitTermination(60, TimeUnit.SECONDS)).isTrue();

        assertThat(numeros).hasSize(total);
        assertThat(jdbc.queryForObject("select count(*) from ordem_compra", Integer.class)).isEqualTo(total);
    }
}
