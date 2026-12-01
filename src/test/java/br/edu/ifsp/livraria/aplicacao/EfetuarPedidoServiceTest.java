package br.edu.ifsp.livraria.aplicacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import br.edu.ifsp.livraria.dominio.Carrinho;
import br.edu.ifsp.livraria.dominio.Cliente;
import br.edu.ifsp.livraria.dominio.EnderecoEntrega;
import br.edu.ifsp.livraria.dominio.FormaPagamento;
import br.edu.ifsp.livraria.dominio.Livro;
import br.edu.ifsp.livraria.dominio.Pedido;
import br.edu.ifsp.livraria.dominio.PerfilCliente;
import br.edu.ifsp.livraria.dominio.Regiao;
import br.edu.ifsp.livraria.dominio.StatusPedido;
import br.edu.ifsp.livraria.dominio.TransicaoInvalidaException;
import br.edu.ifsp.livraria.persistencia.CarrinhoRepository;
import br.edu.ifsp.livraria.persistencia.ClienteRepository;
import br.edu.ifsp.livraria.persistencia.PedidoRepository;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Testes de unidade da classe de aplicacao EfetuarPedidoService (caixa-branca).
 *
 * Recursos de apoio utilizados:
 *  - MOCKS (Mockito): repositorios (ClienteRepository, CarrinhoRepository, PedidoRepository) e os
 *    sistemas externos (SistemaFrete, SistemaCartao, SistemaBanco). Isolam o servico do banco de
 *    dados e dos atores secundarios e permitem verificar as interacoes (verify).
 *  - STUB: RelogioDeTeste, que fixa a data/hora atual.
 *  - DRIVER: a propria classe de teste, que aciona os metodos do servico com os dados de teste.
 *
 * Os testes C1..C5 de efetuarPedido percorrem os caminhos independentes do GFC gerado para o
 * metodo (complexidade ciclomatica V(G) = 5).
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("EfetuarPedidoService")
class EfetuarPedidoServiceTest {

    private static final Long ID_CLIENTE = 1L;
    private static final Long ID_PEDIDO = 10L;
    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 11, 20, 10, 0);
    private static final EnderecoEntrega ENDERECO =
            new EnderecoEntrega("12900-000", "Rua das Flores", "100", "Braganca Paulista", "SP");
    private static final DadosPagamento CARTAO = DadosPagamento.cartao("4111111111111111");
    private static final DadosPagamento PIX = DadosPagamento.pix("cliente@email.com");

    // MOCKS dos repositorios (persistencia)
    @Mock
    private ClienteRepository clientes;
    @Mock
    private CarrinhoRepository carrinhos;
    @Mock
    private PedidoRepository pedidos;
    // MOCKS dos atores secundarios (sistemas externos)
    @Mock
    private SistemaFrete sistemaFrete;
    @Mock
    private SistemaCartao sistemaCartao;
    @Mock
    private SistemaBanco sistemaBanco;

    // STUB do relogio
    private RelogioDeTeste relogio;

    private EfetuarPedidoService servico;
    private Cliente cliente;
    private Carrinho carrinho;

    @BeforeEach
    void preparar() {
        relogio = new RelogioDeTeste(AGORA);
        servico = new EfetuarPedidoService(clientes, carrinhos, pedidos, sistemaFrete, sistemaCartao, sistemaBanco,
                relogio);

        cliente = new Cliente("Diego", "diego@email.com", LocalDate.of(2024, 11, 20));
        carrinho = new Carrinho(cliente);
        carrinho.adicionar(new Livro("Engenharia de Software", "Sommerville", new BigDecimal("100.00")), 2);

        // comportamento padrao dos mocks (lenient: nem todo teste usa todas as respostas)
        lenient().when(clientes.findById(ID_CLIENTE)).thenReturn(Optional.of(cliente));
        lenient().when(carrinhos.findByClienteId(any())).thenReturn(Optional.of(carrinho));
        lenient().when(sistemaFrete.consultarRegiao(anyString())).thenReturn(Regiao.SUDESTE);
        lenient().when(pedidos.save(any(Pedido.class))).thenAnswer(chamada -> chamada.getArgument(0));
    }

    private Pedido pedidoEmProcessamento(FormaPagamento forma) {
        Pedido pedido = Pedido.criar(cliente, carrinho, ENDERECO, Regiao.SUDESTE, forma, AGORA);
        pedido.aprovar();
        lenient().when(pedidos.findById(ID_PEDIDO)).thenReturn(Optional.of(pedido));
        return pedido;
    }

    private Pedido pedidoConfirmado(FormaPagamento forma) {
        Pedido pedido = pedidoEmProcessamento(forma);
        pedido.registrarPagamentoAutorizado();
        return pedido;
    }

    @Nested
    @DisplayName("efetuarPedido - caminhos independentes do GFC")
    class EfetuarPedido {

        @Test
        @DisplayName("C1: cliente nao encontrado => excecao e nada e registrado")
        void c1ClienteNaoEncontrado() {
            when(clientes.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> servico.efetuarPedido(99L, ENDERECO, CARTAO))
                    .isInstanceOf(ClienteNaoEncontradoException.class);

            verify(pedidos, never()).save(any());
            verifyNoInteractions(sistemaFrete, sistemaCartao, sistemaBanco);
        }

        @Test
        @DisplayName("C2: carrinho vazio (FE-2) => excecao e nada e registrado")
        void c2CarrinhoVazio() {
            carrinho.esvaziar();

            assertThatThrownBy(() -> servico.efetuarPedido(ID_CLIENTE, ENDERECO, CARTAO))
                    .isInstanceOf(CarrinhoVazioException.class)
                    .hasMessageContaining("carrinho esta vazio");

            verify(pedidos, never()).save(any());
            verifyNoInteractions(sistemaFrete, sistemaCartao, sistemaBanco);
        }

        @Test
        @DisplayName("C3: cartao autorizado (fluxo principal) => pedido CONFIRMADO e carrinho esvaziado")
        void c3CartaoAutorizado() {
            when(sistemaCartao.autorizar("4111111111111111", new BigDecimal("204.00"))).thenReturn(true);

            Pedido pedido = servico.efetuarPedido(ID_CLIENTE, ENDERECO, CARTAO);

            assertThat(pedido.getStatus()).isEqualTo(StatusPedido.CONFIRMADO);
            assertThat(pedido.getFormaPagamento()).isEqualTo(FormaPagamento.CARTAO_CREDITO);
            assertThat(pedido.getPerfilAplicado()).isEqualTo(PerfilCliente.BRONZE);
            assertThat(pedido.getDesconto()).isEqualByComparingTo("6.00");
            assertThat(pedido.getFrete()).isEqualByComparingTo("10.00");
            assertThat(pedido.getTotal()).isEqualByComparingTo("204.00");
            assertThat(pedido.getDataPrimeiraRecusa()).isNull();
            assertThat(carrinho.estaVazio()).isTrue();
            verify(pedidos).save(pedido);
            verify(carrinhos).save(carrinho);
            verifyNoInteractions(sistemaBanco);
        }

        @Test
        @DisplayName("C4: Pix autorizado (FA-8) => pedido CONFIRMADO via Sistema de Banco")
        void c4PixAutorizado() {
            when(sistemaBanco.autorizarPix("cliente@email.com", new BigDecimal("204.00"))).thenReturn(true);

            Pedido pedido = servico.efetuarPedido(ID_CLIENTE, ENDERECO, PIX);

            assertThat(pedido.getStatus()).isEqualTo(StatusPedido.CONFIRMADO);
            assertThat(pedido.getFormaPagamento()).isEqualTo(FormaPagamento.PIX);
            assertThat(carrinho.estaVazio()).isTrue();
            verifyNoInteractions(sistemaCartao);
        }

        @Test
        @DisplayName("C5: pagamento nao autorizado (FE-9) => pedido permanece EM_PROCESSAMENTO")
        void c5PagamentoNaoAutorizado() {
            when(sistemaCartao.autorizar(anyString(), any())).thenReturn(false);

            Pedido pedido = servico.efetuarPedido(ID_CLIENTE, ENDERECO, CARTAO);

            assertThat(pedido.getStatus()).isEqualTo(StatusPedido.EM_PROCESSAMENTO);
            assertThat(pedido.getDataPrimeiraRecusa()).isEqualTo(AGORA);
            assertThat(carrinho.estaVazio()).isTrue();
            verify(pedidos).save(pedido);
        }

        @Test
        @DisplayName("Pix nao autorizado => pedido permanece EM_PROCESSAMENTO")
        void pixNaoAutorizado() {
            when(sistemaBanco.autorizarPix(anyString(), any())).thenReturn(false);

            Pedido pedido = servico.efetuarPedido(ID_CLIENTE, ENDERECO, PIX);

            assertThat(pedido.getStatus()).isEqualTo(StatusPedido.EM_PROCESSAMENTO);
            assertThat(pedido.getDataPrimeiraRecusa()).isEqualTo(AGORA);
        }

        @Test
        @DisplayName("RN02: outras regioes => frete de 10%")
        void freteParaOutrasRegioes() {
            when(sistemaFrete.consultarRegiao("69000-000")).thenReturn(Regiao.OUTRAS);
            when(sistemaCartao.autorizar(anyString(), any())).thenReturn(true);
            EnderecoEntrega manaus = new EnderecoEntrega("69000-000", "Av. Eduardo Ribeiro", "1", "Manaus", "AM");

            Pedido pedido = servico.efetuarPedido(ID_CLIENTE, manaus, CARTAO);

            assertThat(pedido.getRegiao()).isEqualTo(Regiao.OUTRAS);
            assertThat(pedido.getFrete()).isEqualByComparingTo("20.00");
            assertThat(pedido.getTotal()).isEqualByComparingTo("214.00");
            verify(sistemaCartao).autorizar("4111111111111111", new BigDecimal("214.00"));
        }

        @Test
        @DisplayName("RN03: dados de pagamento invalidos => excecao, carrinho preservado")
        void pagamentoInvalido() {
            assertThatThrownBy(() -> servico.efetuarPedido(ID_CLIENTE, ENDERECO, DadosPagamento.cartao("123")))
                    .isInstanceOf(PagamentoInvalidoException.class);

            assertThat(carrinho.estaVazio()).isFalse();
            verify(pedidos, never()).save(any());
            verifyNoInteractions(sistemaCartao, sistemaBanco);
        }

        @Test
        @DisplayName("RN02: CEP recusado pelo Sistema de Frete => excecao, carrinho preservado")
        void cepInvalido() {
            when(sistemaFrete.consultarRegiao("00000-000")).thenThrow(new CepInvalidoException("00000-000"));
            EnderecoEntrega invalido = new EnderecoEntrega("00000-000", "Rua X", "1", "Y", "SP");

            assertThatThrownBy(() -> servico.efetuarPedido(ID_CLIENTE, invalido, CARTAO))
                    .isInstanceOf(CepInvalidoException.class)
                    .hasMessageContaining("00000-000");

            assertThat(carrinho.estaVazio()).isFalse();
            verify(pedidos, never()).save(any());
        }

        @Test
        @DisplayName("cliente sem carrinho cadastrado e tratado como carrinho vazio")
        void clienteSemCarrinho() {
            when(carrinhos.findByClienteId(any())).thenReturn(Optional.empty());

            assertThatThrownBy(() -> servico.efetuarPedido(ID_CLIENTE, ENDERECO, CARTAO))
                    .isInstanceOf(CarrinhoVazioException.class);
        }
    }

    @Nested
    @DisplayName("visualizarCarrinho e calcularResumo")
    class CarrinhoEResumo {

        @Test
        void deveExibirOsItensDoCarrinho() {
            Carrinho exibido = servico.visualizarCarrinho(ID_CLIENTE);

            assertThat(exibido.getItens()).hasSize(1);
            assertThat(exibido.subtotal()).isEqualByComparingTo("200.00");
        }

        @Test
        @DisplayName("FE-2: carrinho vazio")
        void deveInformarCarrinhoVazio() {
            carrinho.esvaziar();

            assertThatThrownBy(() -> servico.visualizarCarrinho(ID_CLIENTE))
                    .isInstanceOf(CarrinhoVazioException.class);
        }

        @Test
        void deveRejeitarClienteInexistente() {
            when(clientes.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> servico.visualizarCarrinho(99L))
                    .isInstanceOf(ClienteNaoEncontradoException.class)
                    .hasMessageContaining("99");
        }

        @Test
        @DisplayName("resumo: perfil (RN01), frete (RN02) e total a pagar")
        void deveCalcularResumo() {
            ResumoPedido resumo = servico.calcularResumo(ID_CLIENTE, "12900-000");

            assertThat(resumo.perfil()).isEqualTo(PerfilCliente.BRONZE);
            assertThat(resumo.regiao()).isEqualTo(Regiao.SUDESTE);
            assertThat(resumo.subtotal()).isEqualByComparingTo("200.00");
            assertThat(resumo.desconto()).isEqualByComparingTo("6.00");
            assertThat(resumo.frete()).isEqualByComparingTo("10.00");
            assertThat(resumo.total()).isEqualByComparingTo("204.00");
            verify(sistemaFrete).consultarRegiao("12900-000");
        }
    }

    @Nested
    @DisplayName("tentarNovoPagamento (FE-9 e RN05)")
    class NovaTentativa {

        @Test
        void novaTentativaComCartaoAutorizadaConfirmaOPedido() {
            Pedido pedido = pedidoEmProcessamento(FormaPagamento.CARTAO_CREDITO);
            pedido.registrarPagamentoNaoAutorizado(AGORA);
            relogio.avancar(Duration.ofHours(47));
            when(sistemaCartao.autorizar(anyString(), any())).thenReturn(true);

            Pedido resultado = servico.tentarNovoPagamento(ID_PEDIDO, CARTAO);

            assertThat(resultado.getStatus()).isEqualTo(StatusPedido.CONFIRMADO);
            verify(pedidos).save(pedido);
        }

        @Test
        void novaTentativaComPixAutorizadaConfirmaOPedido() {
            pedidoEmProcessamento(FormaPagamento.CARTAO_CREDITO).registrarPagamentoNaoAutorizado(AGORA);
            when(sistemaBanco.autorizarPix(anyString(), any())).thenReturn(true);

            Pedido resultado = servico.tentarNovoPagamento(ID_PEDIDO, PIX);

            assertThat(resultado.getStatus()).isEqualTo(StatusPedido.CONFIRMADO);
            verifyNoInteractions(sistemaCartao);
        }

        @Test
        void novaTentativaRecusadaDentroDoPrazoMantemEmProcessamento() {
            Pedido pedido = pedidoEmProcessamento(FormaPagamento.CARTAO_CREDITO);
            pedido.registrarPagamentoNaoAutorizado(AGORA);
            relogio.avancar(Duration.ofDays(1));
            when(sistemaCartao.autorizar(anyString(), any())).thenReturn(false);

            Pedido resultado = servico.tentarNovoPagamento(ID_PEDIDO, CARTAO);

            assertThat(resultado.getStatus()).isEqualTo(StatusPedido.EM_PROCESSAMENTO);
            assertThat(resultado.getDataPrimeiraRecusa()).isEqualTo(AGORA);
        }

        @Test
        @DisplayName("RN05: tentativa apos 2 dias cancela o pedido sem consultar o sistema de pagamento")
        void novaTentativaAposOPrazoCancelaOPedido() {
            pedidoEmProcessamento(FormaPagamento.CARTAO_CREDITO).registrarPagamentoNaoAutorizado(AGORA);
            relogio.avancar(Duration.ofDays(2));

            Pedido resultado = servico.tentarNovoPagamento(ID_PEDIDO, CARTAO);

            assertThat(resultado.getStatus()).isEqualTo(StatusPedido.CANCELADO);
            verifyNoInteractions(sistemaCartao, sistemaBanco);
        }

        @Test
        void naoDeveAceitarNovoPagamentoParaPedidoJaConfirmado() {
            pedidoConfirmado(FormaPagamento.CARTAO_CREDITO);

            assertThatThrownBy(() -> servico.tentarNovoPagamento(ID_PEDIDO, CARTAO))
                    .isInstanceOf(TransicaoInvalidaException.class);
            verifyNoInteractions(sistemaCartao, sistemaBanco);
        }

        @Test
        void naoDeveAceitarDadosDePagamentoInvalidosNaNovaTentativa() {
            pedidoEmProcessamento(FormaPagamento.CARTAO_CREDITO).registrarPagamentoNaoAutorizado(AGORA);

            assertThatThrownBy(() -> servico.tentarNovoPagamento(ID_PEDIDO, DadosPagamento.pix(" ")))
                    .isInstanceOf(PagamentoInvalidoException.class);
        }

        @Test
        void deveRejeitarPedidoInexistente() {
            when(pedidos.findById(77L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> servico.tentarNovoPagamento(77L, CARTAO))
                    .isInstanceOf(PedidoNaoEncontradoException.class)
                    .hasMessageContaining("77");
        }
    }

    @Nested
    @DisplayName("cancelarPedidosComPagamentoExpirado (RN05)")
    class CancelamentoAutomatico {

        @Test
        void deveCancelarSomenteOsPedidosComPrazoExpirado() {
            Pedido expirado = Pedido.criar(cliente, carrinho, ENDERECO, Regiao.SUDESTE, FormaPagamento.PIX, AGORA);
            expirado.aprovar();
            expirado.registrarPagamentoNaoAutorizado(AGORA);
            Pedido dentroDoPrazo = Pedido.criar(cliente, carrinho, ENDERECO, Regiao.SUDESTE, FormaPagamento.PIX, AGORA);
            dentroDoPrazo.aprovar();
            dentroDoPrazo.registrarPagamentoNaoAutorizado(AGORA.plusDays(1));
            when(pedidos.findByStatus(StatusPedido.EM_PROCESSAMENTO)).thenReturn(List.of(expirado, dentroDoPrazo));
            relogio.avancar(Duration.ofDays(2));

            int cancelados = servico.cancelarPedidosComPagamentoExpirado();

            assertThat(cancelados).isEqualTo(1);
            assertThat(expirado.getStatus()).isEqualTo(StatusPedido.CANCELADO);
            assertThat(dentroDoPrazo.getStatus()).isEqualTo(StatusPedido.EM_PROCESSAMENTO);
            verify(pedidos).save(expirado);
            verify(pedidos, never()).save(dentroDoPrazo);
        }

        @Test
        void semPedidosEmProcessamentoNaoCancelaNada() {
            when(pedidos.findByStatus(StatusPedido.EM_PROCESSAMENTO)).thenReturn(List.of());

            assertThat(servico.cancelarPedidosComPagamentoExpirado()).isZero();
        }
    }

    @Nested
    @DisplayName("confirmarEntrega, cancelarPedido, finalizarPedido e listarPedidos (RN04)")
    class CicloDeVida {

        @Test
        void deveConfirmarEntregaDePedidoConfirmado() {
            pedidoConfirmado(FormaPagamento.CARTAO_CREDITO);

            assertThat(servico.confirmarEntrega(ID_PEDIDO).getStatus()).isEqualTo(StatusPedido.ENTREGUE);
        }

        @Test
        void naoDeveConfirmarEntregaDePedidoNaoPago() {
            pedidoEmProcessamento(FormaPagamento.CARTAO_CREDITO);

            assertThatThrownBy(() -> servico.confirmarEntrega(ID_PEDIDO))
                    .isInstanceOf(TransicaoInvalidaException.class);
            verify(pedidos, never()).save(any());
        }

        @Test
        @DisplayName("cancelamento de pedido pago com cartao => estorno no Sistema de Cartao")
        void deveCancelarPedidoEEstornarCartao() {
            Pedido pedido = pedidoConfirmado(FormaPagamento.CARTAO_CREDITO);

            Pedido resultado = servico.cancelarPedido(ID_PEDIDO);

            assertThat(resultado.getStatus()).isEqualTo(StatusPedido.CANCELADO);
            verify(sistemaCartao).estornar(eq(pedido.getId()), eq(new BigDecimal("204.00")));
            verifyNoInteractions(sistemaBanco);
        }

        @Test
        @DisplayName("cancelamento de pedido pago com Pix => devolucao no Sistema de Banco")
        void deveCancelarPedidoEDevolverPix() {
            Pedido pedido = pedidoConfirmado(FormaPagamento.PIX);

            Pedido resultado = servico.cancelarPedido(ID_PEDIDO);

            assertThat(resultado.getStatus()).isEqualTo(StatusPedido.CANCELADO);
            verify(sistemaBanco).devolverPix(eq(pedido.getId()), eq(new BigDecimal("204.00")));
            verifyNoInteractions(sistemaCartao);
        }

        @Test
        void naoDeveCancelarPedidoEntregueNemEstornar() {
            pedidoConfirmado(FormaPagamento.CARTAO_CREDITO).confirmarEntrega();

            assertThatThrownBy(() -> servico.cancelarPedido(ID_PEDIDO))
                    .isInstanceOf(TransicaoInvalidaException.class);
            verifyNoInteractions(sistemaCartao, sistemaBanco);
        }

        @Test
        void deveFinalizarPedidoEntregue() {
            pedidoConfirmado(FormaPagamento.CARTAO_CREDITO).confirmarEntrega();

            assertThat(servico.finalizarPedido(ID_PEDIDO).getStatus()).isEqualTo(StatusPedido.FINALIZADO);
        }

        @Test
        void naoDeveFinalizarPedidoApenasConfirmado() {
            pedidoConfirmado(FormaPagamento.CARTAO_CREDITO);

            assertThatThrownBy(() -> servico.finalizarPedido(ID_PEDIDO))
                    .isInstanceOf(TransicaoInvalidaException.class);
        }

        @Test
        void deveListarOsPedidosDoCliente() {
            Pedido pedido = pedidoConfirmado(FormaPagamento.PIX);
            when(pedidos.findByClienteIdOrderByIdDesc(ID_CLIENTE)).thenReturn(List.of(pedido));

            assertThat(servico.listarPedidos(ID_CLIENTE)).containsExactly(pedido);
        }
    }
}
