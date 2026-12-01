package br.edu.ifsp.livraria.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("Pedido")
class PedidoTest {

    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 11, 20, 10, 0);
    private static final EnderecoEntrega ENDERECO =
            new EnderecoEntrega("12900-000", "Rua das Flores", "100", "Braganca Paulista", "SP");

    /** Driver: monta um pedido de R$ 200,00 (2 x R$ 100,00) para um cliente com o vinculo informado. */
    private static Pedido novoPedido(LocalDate cadastro, Regiao regiao, FormaPagamento forma) {
        Cliente cliente = new Cliente("Cliente de Teste", "teste@email.com", cadastro);
        Carrinho carrinho = new Carrinho(cliente);
        carrinho.adicionar(new Livro("Engenharia de Software", "Sommerville", new BigDecimal("100.00")), 2);
        return Pedido.criar(cliente, carrinho, ENDERECO, regiao, forma, AGORA);
    }

    private static Pedido pedidoCriado() {
        return novoPedido(LocalDate.of(2026, 5, 20), Regiao.SUDESTE, FormaPagamento.CARTAO_CREDITO);
    }

    private static Pedido pedidoEmProcessamento() {
        Pedido pedido = pedidoCriado();
        pedido.aprovar();
        return pedido;
    }

    private static Pedido pedidoConfirmado() {
        Pedido pedido = pedidoEmProcessamento();
        pedido.registrarPagamentoAutorizado();
        return pedido;
    }

    private static Pedido pedidoEntregue() {
        Pedido pedido = pedidoConfirmado();
        pedido.confirmarEntrega();
        return pedido;
    }

    private static Pedido pedidoCancelado() {
        Pedido pedido = pedidoConfirmado();
        pedido.cancelar();
        return pedido;
    }

    private static Pedido pedidoFinalizado() {
        Pedido pedido = pedidoEntregue();
        pedido.finalizar();
        return pedido;
    }

    @Nested
    @DisplayName("Criacao e calculo dos valores (RN01 e RN02)")
    class Calculo {

        @ParameterizedTest(name = "cadastro {0}, regiao {1} => desconto {3}, frete {4}, total {5}")
        @CsvSource({
                "2026-05-20, SUDESTE, SEM_PERFIL,  0.00, 10.00, 210.00",
                "2024-11-20, SUDESTE, BRONZE,      6.00, 10.00, 204.00",
                "2022-11-20, SUDESTE, PRATA,      10.00, 10.00, 200.00",
                "2018-11-20, SUDESTE, OURO,       20.00, 10.00, 190.00",
                "2026-05-20, OUTRAS,  SEM_PERFIL,  0.00, 20.00, 220.00",
                "2024-11-20, OUTRAS,  BRONZE,      6.00, 20.00, 214.00",
                "2022-11-20, OUTRAS,  PRATA,      10.00, 20.00, 210.00",
                "2018-11-20, OUTRAS,  OURO,       20.00, 20.00, 200.00"
        })
        void deveCalcularDescontoFreteETotal(LocalDate cadastro, Regiao regiao, PerfilCliente perfil,
                                             BigDecimal desconto, BigDecimal frete, BigDecimal total) {
            Pedido pedido = novoPedido(cadastro, regiao, FormaPagamento.PIX);

            assertThat(pedido.getPerfilAplicado()).isEqualTo(perfil);
            assertThat(pedido.getRegiao()).isEqualTo(regiao);
            assertThat(pedido.getSubtotal()).isEqualByComparingTo("200.00");
            assertThat(pedido.getDesconto()).isEqualByComparingTo(desconto);
            assertThat(pedido.getFrete()).isEqualByComparingTo(frete);
            assertThat(pedido.getTotal()).isEqualByComparingTo(total);
        }

        @Test
        void deveNascerNoEstadoCriadoComOsDadosInformados() {
            Pedido pedido = pedidoCriado();

            assertThat(pedido.getStatus()).isEqualTo(StatusPedido.CRIADO);
            assertThat(pedido.getId()).isNull();
            assertThat(pedido.getCliente().getNome()).isEqualTo("Cliente de Teste");
            assertThat(pedido.getEnderecoEntrega()).isSameAs(ENDERECO);
            assertThat(pedido.getFormaPagamento()).isEqualTo(FormaPagamento.CARTAO_CREDITO);
            assertThat(pedido.getDataCriacao()).isEqualTo(AGORA);
            assertThat(pedido.getDataPrimeiraRecusa()).isNull();
        }

        @Test
        void deveCopiarOsItensDoCarrinho() {
            Pedido pedido = pedidoCriado();

            assertThat(pedido.getItens()).hasSize(1);
            ItemPedido item = pedido.getItens().get(0);
            assertThat(item.getTitulo()).isEqualTo("Engenharia de Software");
            assertThat(item.getPrecoUnitario()).isEqualByComparingTo("100.00");
            assertThat(item.getQuantidade()).isEqualTo(2);
            assertThat(item.subtotal()).isEqualByComparingTo("200.00");
        }

        @Test
        void deveArredondarValoresParaDuasCasas() {
            assertThat(Pedido.calcularDesconto(new BigDecimal("59.90"), PerfilCliente.BRONZE))
                    .isEqualByComparingTo("1.80");
            assertThat(Pedido.calcularFrete(new BigDecimal("59.90"), Regiao.SUDESTE))
                    .isEqualByComparingTo("3.00");
        }

        @Test
        void naoDeveCriarPedidoComCarrinhoVazio() {
            Cliente cliente = new Cliente("Ana", "ana@email.com", LocalDate.of(2024, 1, 1));
            Carrinho vazio = new Carrinho(cliente);

            assertThatThrownBy(() -> Pedido.criar(cliente, vazio, ENDERECO, Regiao.SUDESTE, FormaPagamento.PIX, AGORA))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("ao menos um item");
        }

        @Test
        void naoDeveCriarPedidoSemDadosObrigatorios() {
            Cliente cliente = new Cliente("Ana", "ana@email.com", LocalDate.of(2024, 1, 1));
            Carrinho carrinho = new Carrinho(cliente);
            carrinho.adicionar(new Livro("L", "A", BigDecimal.TEN), 1);

            assertThatThrownBy(() -> Pedido.criar(null, carrinho, ENDERECO, Regiao.SUDESTE, FormaPagamento.PIX, AGORA))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> Pedido.criar(cliente, null, ENDERECO, Regiao.SUDESTE, FormaPagamento.PIX, AGORA))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> Pedido.criar(cliente, carrinho, null, Regiao.SUDESTE, FormaPagamento.PIX, AGORA))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> Pedido.criar(cliente, carrinho, ENDERECO, null, FormaPagamento.PIX, AGORA))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> Pedido.criar(cliente, carrinho, ENDERECO, Regiao.SUDESTE, null, AGORA))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> Pedido.criar(cliente, carrinho, ENDERECO, Regiao.SUDESTE, FormaPagamento.PIX, null))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("Maquina de estados - sequencias validas (RN04 e RN05)")
    class SequenciasValidas {

        @Test
        @DisplayName("S1: t1, t3, t5, t7 - Criado > Em processamento > Confirmado > Entregue > Finalizado")
        void s1FluxoPrincipal() {
            Pedido pedido = pedidoCriado();

            pedido.aprovar();
            assertThat(pedido.getStatus()).isEqualTo(StatusPedido.EM_PROCESSAMENTO);
            pedido.registrarPagamentoAutorizado();
            assertThat(pedido.getStatus()).isEqualTo(StatusPedido.CONFIRMADO);
            pedido.confirmarEntrega();
            assertThat(pedido.getStatus()).isEqualTo(StatusPedido.ENTREGUE);
            pedido.finalizar();
            assertThat(pedido.getStatus()).isEqualTo(StatusPedido.FINALIZADO);
        }

        @Test
        @DisplayName("S2: t1, t2, t4, t8 - pagamento recusado e cancelamento apos 2 dias")
        void s2CancelamentoPorFaltaDePagamento() {
            Pedido pedido = pedidoCriado();

            pedido.aprovar();
            pedido.registrarPagamentoNaoAutorizado(AGORA);
            assertThat(pedido.getStatus()).isEqualTo(StatusPedido.EM_PROCESSAMENTO);
            assertThat(pedido.getDataPrimeiraRecusa()).isEqualTo(AGORA);
            pedido.cancelarPorFaltaDePagamento(AGORA.plusDays(2));
            assertThat(pedido.getStatus()).isEqualTo(StatusPedido.CANCELADO);
            pedido.finalizar();
            assertThat(pedido.getStatus()).isEqualTo(StatusPedido.FINALIZADO);
        }

        @Test
        @DisplayName("S3: t1, t2, t3, t6, t8 - nova tentativa autorizada e cancelamento pelo cliente")
        void s3NovaTentativaECancelamentoPeloCliente() {
            Pedido pedido = pedidoCriado();

            pedido.aprovar();
            pedido.registrarPagamentoNaoAutorizado(AGORA);
            pedido.registrarPagamentoAutorizado();
            assertThat(pedido.getStatus()).isEqualTo(StatusPedido.CONFIRMADO);
            pedido.cancelar();
            assertThat(pedido.getStatus()).isEqualTo(StatusPedido.CANCELADO);
            pedido.finalizar();
            assertThat(pedido.getStatus()).isEqualTo(StatusPedido.FINALIZADO);
        }

        @Test
        @DisplayName("S4: t1, t3, t6, t8 - pedido confirmado e cancelado pelo cliente antes da entrega")
        void s4CancelamentoPeloClienteSemRecusa() {
            Pedido pedido = pedidoCriado();

            pedido.aprovar();
            pedido.registrarPagamentoAutorizado();
            pedido.cancelar();
            assertThat(pedido.getStatus()).isEqualTo(StatusPedido.CANCELADO);
            pedido.finalizar();
            assertThat(pedido.getStatus()).isEqualTo(StatusPedido.FINALIZADO);
        }

        @Test
        @DisplayName("t2 repetida: a data da primeira recusa nao e alterada pelas recusas seguintes")
        void deveManterDataDaPrimeiraRecusa() {
            Pedido pedido = pedidoEmProcessamento();

            pedido.registrarPagamentoNaoAutorizado(AGORA);
            pedido.registrarPagamentoNaoAutorizado(AGORA.plusHours(5));

            assertThat(pedido.getDataPrimeiraRecusa()).isEqualTo(AGORA);
            assertThat(pedido.getStatus()).isEqualTo(StatusPedido.EM_PROCESSAMENTO);
        }
    }

    @Nested
    @DisplayName("RN05 - prazo de 2 dias para regularizar o pagamento (valores-limite)")
    class PrazoDePagamento {

        @Test
        void semRecusaNaoHaPrazoExpirado() {
            assertThat(pedidoEmProcessamento().prazoDePagamentoExpirado(AGORA.plusDays(30))).isFalse();
        }

        @Test
        @DisplayName("limite: 47h59min ainda dentro do prazo; exatamente 48h expira")
        void deveExpirarExatamenteEmDoisDias() {
            Pedido pedido = pedidoEmProcessamento();
            pedido.registrarPagamentoNaoAutorizado(AGORA);

            assertThat(pedido.prazoDePagamentoExpirado(AGORA.plusHours(47).plusMinutes(59))).isFalse();
            assertThat(pedido.prazoDePagamentoExpirado(AGORA.plusDays(2))).isTrue();
            assertThat(pedido.prazoDePagamentoExpirado(AGORA.plusDays(2).plusMinutes(1))).isTrue();
        }

        @Test
        void naoDeveCancelarPorFaltaDePagamentoAntesDoPrazo() {
            Pedido pedido = pedidoEmProcessamento();
            pedido.registrarPagamentoNaoAutorizado(AGORA);

            assertThatThrownBy(() -> pedido.cancelarPorFaltaDePagamento(AGORA.plusDays(1)))
                    .isInstanceOf(TransicaoInvalidaException.class)
                    .hasMessageContaining("prazo nao expirado");
            assertThat(pedido.getStatus()).isEqualTo(StatusPedido.EM_PROCESSAMENTO);
        }
    }

    @Nested
    @DisplayName("Maquina de estados - eventos rejeitados (transicoes invalidas)")
    class TransicoesInvalidas {

        @Test
        @DisplayName("pedido Criado rejeita pagamento, entrega, cancelamento e finalizacao")
        void pedidoCriadoRejeitaEventosForaDeOrdem() {
            Pedido pedido = pedidoCriado();

            assertThatThrownBy(pedido::registrarPagamentoAutorizado).isInstanceOf(TransicaoInvalidaException.class);
            assertThatThrownBy(() -> pedido.registrarPagamentoNaoAutorizado(AGORA))
                    .isInstanceOf(TransicaoInvalidaException.class);
            assertThatThrownBy(() -> pedido.cancelarPorFaltaDePagamento(AGORA))
                    .isInstanceOf(TransicaoInvalidaException.class);
            assertThatThrownBy(pedido::confirmarEntrega).isInstanceOf(TransicaoInvalidaException.class);
            assertThatThrownBy(pedido::cancelar).isInstanceOf(TransicaoInvalidaException.class);
            assertThatThrownBy(pedido::finalizar).isInstanceOf(TransicaoInvalidaException.class);
            assertThat(pedido.getStatus()).isEqualTo(StatusPedido.CRIADO);
        }

        @Test
        @DisplayName("S5: pedido Em processamento rejeita entrega, cancelamento pelo cliente e finalizacao")
        void s5PedidoEmProcessamento() {
            Pedido pedido = pedidoEmProcessamento();

            assertThatThrownBy(pedido::aprovar).isInstanceOf(TransicaoInvalidaException.class);
            assertThatThrownBy(pedido::confirmarEntrega).isInstanceOf(TransicaoInvalidaException.class);
            assertThatThrownBy(pedido::cancelar).isInstanceOf(TransicaoInvalidaException.class);
            assertThatThrownBy(pedido::finalizar).isInstanceOf(TransicaoInvalidaException.class);
            assertThat(pedido.getStatus()).isEqualTo(StatusPedido.EM_PROCESSAMENTO);
        }

        @Test
        void pedidoConfirmadoRejeitaNovoPagamentoEFinalizacao() {
            Pedido pedido = pedidoConfirmado();

            assertThatThrownBy(pedido::registrarPagamentoAutorizado).isInstanceOf(TransicaoInvalidaException.class);
            assertThatThrownBy(pedido::finalizar).isInstanceOf(TransicaoInvalidaException.class);
            assertThat(pedido.getStatus()).isEqualTo(StatusPedido.CONFIRMADO);
        }

        @Test
        @DisplayName("S6: pedido Entregue rejeita cancelamento e nova entrega")
        void s6PedidoEntregue() {
            Pedido pedido = pedidoEntregue();

            assertThatThrownBy(pedido::cancelar)
                    .isInstanceOf(TransicaoInvalidaException.class)
                    .hasMessageContaining("ENTREGUE");
            assertThatThrownBy(pedido::confirmarEntrega).isInstanceOf(TransicaoInvalidaException.class);
            assertThat(pedido.getStatus()).isEqualTo(StatusPedido.ENTREGUE);
        }

        @Test
        void pedidoCanceladoRejeitaPagamentoEEntrega() {
            Pedido pedido = pedidoCancelado();

            assertThatThrownBy(pedido::registrarPagamentoAutorizado).isInstanceOf(TransicaoInvalidaException.class);
            assertThatThrownBy(pedido::confirmarEntrega).isInstanceOf(TransicaoInvalidaException.class);
            assertThat(pedido.getStatus()).isEqualTo(StatusPedido.CANCELADO);
        }

        @Test
        void pedidoFinalizadoRejeitaQualquerEvento() {
            Pedido pedido = pedidoFinalizado();

            assertThatThrownBy(pedido::aprovar).isInstanceOf(TransicaoInvalidaException.class);
            assertThatThrownBy(pedido::cancelar).isInstanceOf(TransicaoInvalidaException.class);
            assertThatThrownBy(pedido::finalizar).isInstanceOf(TransicaoInvalidaException.class);
            assertThat(pedido.getStatus()).isEqualTo(StatusPedido.FINALIZADO);
        }
    }
}
