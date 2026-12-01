package br.edu.ifsp.livraria.aplicacao;

import br.edu.ifsp.livraria.dominio.Carrinho;
import br.edu.ifsp.livraria.dominio.Cliente;
import br.edu.ifsp.livraria.dominio.EnderecoEntrega;
import br.edu.ifsp.livraria.dominio.FormaPagamento;
import br.edu.ifsp.livraria.dominio.Pedido;
import br.edu.ifsp.livraria.dominio.PerfilCliente;
import br.edu.ifsp.livraria.dominio.Regiao;
import br.edu.ifsp.livraria.dominio.StatusPedido;
import br.edu.ifsp.livraria.dominio.TransicaoInvalidaException;
import br.edu.ifsp.livraria.persistencia.CarrinhoRepository;
import br.edu.ifsp.livraria.persistencia.ClienteRepository;
import br.edu.ifsp.livraria.persistencia.PedidoRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class EfetuarPedidoService {

    private final ClienteRepository clientes;
    private final CarrinhoRepository carrinhos;
    private final PedidoRepository pedidos;
    private final SistemaFrete sistemaFrete;
    private final SistemaCartao sistemaCartao;
    private final SistemaBanco sistemaBanco;
    private final Clock relogio;

    public EfetuarPedidoService(ClienteRepository clientes, CarrinhoRepository carrinhos, PedidoRepository pedidos,
                                SistemaFrete sistemaFrete, SistemaCartao sistemaCartao, SistemaBanco sistemaBanco,
                                Clock relogio) {
        this.clientes = clientes;
        this.carrinhos = carrinhos;
        this.pedidos = pedidos;
        this.sistemaFrete = sistemaFrete;
        this.sistemaCartao = sistemaCartao;
        this.sistemaBanco = sistemaBanco;
        this.relogio = relogio;
    }

    public Carrinho visualizarCarrinho(Long clienteId) {
        Cliente cliente = buscarCliente(clienteId);
        Carrinho carrinho = buscarCarrinho(cliente);
        if (carrinho.estaVazio()) {
            throw new CarrinhoVazioException();
        }
        return carrinho;
    }

    public ResumoPedido calcularResumo(Long clienteId, String cep) {
        Carrinho carrinho = visualizarCarrinho(clienteId);
        PerfilCliente perfil = carrinho.getCliente().perfilEm(agora().toLocalDate());
        Regiao regiao = sistemaFrete.consultarRegiao(cep);
        BigDecimal subtotal = carrinho.subtotal().setScale(2, RoundingMode.HALF_UP);
        BigDecimal desconto = Pedido.calcularDesconto(subtotal, perfil);
        BigDecimal frete = Pedido.calcularFrete(subtotal, regiao);
        return new ResumoPedido(perfil, regiao, subtotal, desconto, frete, subtotal.subtract(desconto).add(frete));
    }

    public Pedido efetuarPedido(Long clienteId, EnderecoEntrega endereco, DadosPagamento pagamento) {
        Cliente cliente = clientes.findById(clienteId).orElse(null);
        if (cliente == null) {
            throw new ClienteNaoEncontradoException(clienteId);
        }
        Carrinho carrinho = buscarCarrinho(cliente);
        if (carrinho.estaVazio()) {
            throw new CarrinhoVazioException();
        }
        pagamento.validar();
        Regiao regiao = sistemaFrete.consultarRegiao(endereco.getCep());
        LocalDateTime agora = agora();

        Pedido pedido = Pedido.criar(cliente, carrinho, endereco, regiao, pagamento.forma(), agora);
        pedido.aprovar();

        boolean autorizado;
        if (pagamento.forma() == FormaPagamento.CARTAO_CREDITO) {
            autorizado = sistemaCartao.autorizar(pagamento.numeroCartao(), pedido.getTotal());
        } else {
            autorizado = sistemaBanco.autorizarPix(pagamento.chavePix(), pedido.getTotal());
        }

        if (autorizado) {
            pedido.registrarPagamentoAutorizado();
        } else {
            pedido.registrarPagamentoNaoAutorizado(agora);
        }

        Pedido salvo = pedidos.save(pedido);
        carrinho.esvaziar();
        carrinhos.save(carrinho);
        return salvo;
    }

    public Pedido tentarNovoPagamento(Long pedidoId, DadosPagamento pagamento) {
        Pedido pedido = buscarPedido(pedidoId);
        if (pedido.getStatus() != StatusPedido.EM_PROCESSAMENTO) {
            throw new TransicaoInvalidaException(pedido.getStatus(), "novaTentativaDePagamento");
        }
        LocalDateTime agora = agora();
        if (pedido.prazoDePagamentoExpirado(agora)) {
            pedido.cancelarPorFaltaDePagamento(agora);
            return pedidos.save(pedido);
        }
        pagamento.validar();
        boolean autorizado = pagamento.forma() == FormaPagamento.CARTAO_CREDITO
                ? sistemaCartao.autorizar(pagamento.numeroCartao(), pedido.getTotal())
                : sistemaBanco.autorizarPix(pagamento.chavePix(), pedido.getTotal());
        if (autorizado) {
            pedido.registrarPagamentoAutorizado();
        } else {
            pedido.registrarPagamentoNaoAutorizado(agora);
        }
        return pedidos.save(pedido);
    }

    public int cancelarPedidosComPagamentoExpirado() {
        LocalDateTime agora = agora();
        int cancelados = 0;
        List<Pedido> emProcessamento = pedidos.findByStatus(StatusPedido.EM_PROCESSAMENTO);
        for (Pedido pedido : emProcessamento) {
            if (pedido.prazoDePagamentoExpirado(agora)) {
                pedido.cancelarPorFaltaDePagamento(agora);
                pedidos.save(pedido);
                cancelados++;
            }
        }
        return cancelados;
    }

    public Pedido confirmarEntrega(Long pedidoId) {
        Pedido pedido = buscarPedido(pedidoId);
        pedido.confirmarEntrega();
        return pedidos.save(pedido);
    }

    public Pedido cancelarPedido(Long pedidoId) {
        Pedido pedido = buscarPedido(pedidoId);
        pedido.cancelar();
        if (pedido.getFormaPagamento() == FormaPagamento.CARTAO_CREDITO) {
            sistemaCartao.estornar(pedido.getId(), pedido.getTotal());
        } else {
            sistemaBanco.devolverPix(pedido.getId(), pedido.getTotal());
        }
        return pedidos.save(pedido);
    }

    public Pedido finalizarPedido(Long pedidoId) {
        Pedido pedido = buscarPedido(pedidoId);
        pedido.finalizar();
        return pedidos.save(pedido);
    }

    @Transactional(readOnly = true)
    public List<Pedido> listarPedidos(Long clienteId) {
        return pedidos.findByClienteIdOrderByIdDesc(clienteId);
    }

    private Cliente buscarCliente(Long clienteId) {
        return clientes.findById(clienteId).orElseThrow(() -> new ClienteNaoEncontradoException(clienteId));
    }

    private Carrinho buscarCarrinho(Cliente cliente) {
        return carrinhos.findByClienteId(cliente.getId()).orElseGet(() -> new Carrinho(cliente));
    }

    private Pedido buscarPedido(Long pedidoId) {
        return pedidos.findById(pedidoId).orElseThrow(() -> new PedidoNaoEncontradoException(pedidoId));
    }

    private LocalDateTime agora() {
        return LocalDateTime.now(relogio);
    }
}
