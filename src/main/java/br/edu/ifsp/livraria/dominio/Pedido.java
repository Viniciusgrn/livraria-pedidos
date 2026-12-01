package br.edu.ifsp.livraria.dominio;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
public class Pedido {

    public static final int PRAZO_PAGAMENTO_DIAS = 2;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    private Cliente cliente;
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "pedido_id")
    private List<ItemPedido> itens = new ArrayList<>();
    @Embedded
    private EnderecoEntrega enderecoEntrega;
    @Enumerated(EnumType.STRING)
    private PerfilCliente perfilAplicado;
    @Enumerated(EnumType.STRING)
    private Regiao regiao;
    @Enumerated(EnumType.STRING)
    private FormaPagamento formaPagamento;
    private BigDecimal subtotal;
    private BigDecimal desconto;
    private BigDecimal frete;
    private BigDecimal total;
    @Enumerated(EnumType.STRING)
    private StatusPedido status;
    private LocalDateTime dataCriacao;
    private LocalDateTime dataPrimeiraRecusa;

    protected Pedido() {
    }

    public static Pedido criar(Cliente cliente, Carrinho carrinho, EnderecoEntrega endereco, Regiao regiao,
                               FormaPagamento formaPagamento, LocalDateTime agora) {
        if (cliente == null || carrinho == null || endereco == null || regiao == null
                || formaPagamento == null || agora == null) {
            throw new IllegalArgumentException("Dados obrigatorios do pedido nao informados");
        }
        if (carrinho.estaVazio()) {
            throw new IllegalArgumentException("Pedido deve ter ao menos um item");
        }
        Pedido pedido = new Pedido();
        pedido.cliente = cliente;
        for (ItemCarrinho item : carrinho.getItens()) {
            pedido.itens.add(new ItemPedido(item.getLivro().getTitulo(), item.getLivro().getPreco(),
                    item.getQuantidade()));
        }
        pedido.enderecoEntrega = endereco;
        pedido.perfilAplicado = cliente.perfilEm(agora.toLocalDate());
        pedido.regiao = regiao;
        pedido.formaPagamento = formaPagamento;
        pedido.subtotal = carrinho.subtotal().setScale(2, RoundingMode.HALF_UP);
        pedido.desconto = calcularDesconto(pedido.subtotal, pedido.perfilAplicado);
        pedido.frete = calcularFrete(pedido.subtotal, regiao);
        pedido.total = pedido.subtotal.subtract(pedido.desconto).add(pedido.frete);
        pedido.status = StatusPedido.CRIADO;
        pedido.dataCriacao = agora;
        return pedido;
    }

    public static BigDecimal calcularDesconto(BigDecimal subtotal, PerfilCliente perfil) {
        return subtotal.multiply(perfil.getPercentualDesconto()).setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal calcularFrete(BigDecimal subtotal, Regiao regiao) {
        return subtotal.multiply(regiao.getPercentualFrete()).setScale(2, RoundingMode.HALF_UP);
    }

    public void aprovar() {
        exigirStatus(StatusPedido.CRIADO, "aprovarPedido");
        status = StatusPedido.EM_PROCESSAMENTO;
    }

    public void registrarPagamentoNaoAutorizado(LocalDateTime agora) {
        exigirStatus(StatusPedido.EM_PROCESSAMENTO, "pagamentoNaoAutorizado");
        if (dataPrimeiraRecusa == null) {
            dataPrimeiraRecusa = agora;
        }
    }

    public void registrarPagamentoAutorizado() {
        exigirStatus(StatusPedido.EM_PROCESSAMENTO, "pagamentoAutorizado");
        status = StatusPedido.CONFIRMADO;
    }

    public boolean prazoDePagamentoExpirado(LocalDateTime agora) {
        return dataPrimeiraRecusa != null
                && !agora.isBefore(dataPrimeiraRecusa.plusDays(PRAZO_PAGAMENTO_DIAS));
    }

    public void cancelarPorFaltaDePagamento(LocalDateTime agora) {
        exigirStatus(StatusPedido.EM_PROCESSAMENTO, "cancelarPorFaltaDePagamento");
        if (!prazoDePagamentoExpirado(agora)) {
            throw new TransicaoInvalidaException(status, "cancelarPorFaltaDePagamento (prazo nao expirado)");
        }
        status = StatusPedido.CANCELADO;
    }

    public void confirmarEntrega() {
        exigirStatus(StatusPedido.CONFIRMADO, "confirmarEntrega");
        status = StatusPedido.ENTREGUE;
    }

    public void cancelar() {
        exigirStatus(StatusPedido.CONFIRMADO, "cancelarPedido");
        status = StatusPedido.CANCELADO;
    }

    public void finalizar() {
        if (status != StatusPedido.ENTREGUE && status != StatusPedido.CANCELADO) {
            throw new TransicaoInvalidaException(status, "finalizarPedido");
        }
        status = StatusPedido.FINALIZADO;
    }

    private void exigirStatus(StatusPedido esperado, String evento) {
        if (status != esperado) {
            throw new TransicaoInvalidaException(status, evento);
        }
    }

    public Long getId() {
        return id;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public List<ItemPedido> getItens() {
        return Collections.unmodifiableList(itens);
    }

    public EnderecoEntrega getEnderecoEntrega() {
        return enderecoEntrega;
    }

    public PerfilCliente getPerfilAplicado() {
        return perfilAplicado;
    }

    public Regiao getRegiao() {
        return regiao;
    }

    public FormaPagamento getFormaPagamento() {
        return formaPagamento;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public BigDecimal getDesconto() {
        return desconto;
    }

    public BigDecimal getFrete() {
        return frete;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public StatusPedido getStatus() {
        return status;
    }

    public LocalDateTime getDataCriacao() {
        return dataCriacao;
    }

    public LocalDateTime getDataPrimeiraRecusa() {
        return dataPrimeiraRecusa;
    }
}
