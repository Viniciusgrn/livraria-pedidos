package br.edu.ifsp.livraria.web;

import br.edu.ifsp.livraria.aplicacao.ClienteNaoEncontradoException;
import br.edu.ifsp.livraria.aplicacao.DadosPagamento;
import br.edu.ifsp.livraria.aplicacao.EfetuarPedidoService;
import br.edu.ifsp.livraria.aplicacao.ResumoPedido;
import br.edu.ifsp.livraria.config.RelogioAjustavel;
import br.edu.ifsp.livraria.dominio.Carrinho;
import br.edu.ifsp.livraria.dominio.Cliente;
import br.edu.ifsp.livraria.dominio.EnderecoEntrega;
import br.edu.ifsp.livraria.dominio.FormaPagamento;
import br.edu.ifsp.livraria.dominio.Livro;
import br.edu.ifsp.livraria.dominio.Pedido;
import br.edu.ifsp.livraria.persistencia.CarrinhoRepository;
import br.edu.ifsp.livraria.persistencia.ClienteRepository;
import br.edu.ifsp.livraria.persistencia.LivroRepository;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class PedidoController {

    private final EfetuarPedidoService servico;
    private final ClienteRepository clientes;
    private final LivroRepository livros;
    private final CarrinhoRepository carrinhos;
    private final RelogioAjustavel relogio;

    public PedidoController(EfetuarPedidoService servico, ClienteRepository clientes, LivroRepository livros,
                            CarrinhoRepository carrinhos, RelogioAjustavel relogio) {
        this.servico = servico;
        this.clientes = clientes;
        this.livros = livros;
        this.carrinhos = carrinhos;
        this.relogio = relogio;
    }

    public record ClienteDTO(Long id, String nome, LocalDate dataCadastro, String perfil) {
    }

    public record LivroDTO(Long id, String titulo, String autor, BigDecimal preco) {
    }

    public record ItemDTO(String titulo, BigDecimal precoUnitario, int quantidade, BigDecimal subtotal) {
    }

    public record CarrinhoDTO(List<ItemDTO> itens, BigDecimal subtotal) {
    }

    public record NovoItemDTO(Long livroId, int quantidade) {
    }

    public record NovoPedidoDTO(String cep, String logradouro, String numero, String cidade, String uf,
                                String forma, String numeroCartao, String chavePix) {
    }

    public record PagamentoDTO(String forma, String numeroCartao, String chavePix) {
    }

    public record PedidoDTO(Long id, String status, String perfil, String regiao, String formaPagamento,
                            BigDecimal subtotal, BigDecimal desconto, BigDecimal frete, BigDecimal total,
                            LocalDateTime dataCriacao, LocalDateTime dataPrimeiraRecusa, String cep,
                            List<ItemDTO> itens) {
    }

    @GetMapping("/clientes")
    public List<ClienteDTO> listarClientes() {
        LocalDate hoje = LocalDate.now(relogio);
        return clientes.findAll().stream()
                .map(c -> new ClienteDTO(c.getId(), c.getNome(), c.getDataCadastro(), c.perfilEm(hoje).name()))
                .toList();
    }

    @GetMapping("/livros")
    public List<LivroDTO> listarLivros() {
        return livros.findAll().stream()
                .map(l -> new LivroDTO(l.getId(), l.getTitulo(), l.getAutor(), l.getPreco()))
                .toList();
    }

    @GetMapping("/clientes/{clienteId}/carrinho")
    public CarrinhoDTO visualizarCarrinho(@PathVariable Long clienteId) {
        return paraDTO(servico.visualizarCarrinho(clienteId));
    }

    @PostMapping("/clientes/{clienteId}/carrinho/itens")
    @Transactional
    public CarrinhoDTO adicionarItem(@PathVariable Long clienteId, @RequestBody NovoItemDTO item) {
        Cliente cliente = clientes.findById(clienteId)
                .orElseThrow(() -> new ClienteNaoEncontradoException(clienteId));
        Livro livro = livros.findById(item.livroId())
                .orElseThrow(() -> new IllegalArgumentException("Livro nao encontrado"));
        Carrinho carrinho = carrinhos.findByClienteId(clienteId).orElseGet(() -> new Carrinho(cliente));
        carrinho.adicionar(livro, item.quantidade());
        return paraDTO(carrinhos.save(carrinho));
    }

    @DeleteMapping("/clientes/{clienteId}/carrinho/itens")
    @Transactional
    public Map<String, String> esvaziarCarrinho(@PathVariable Long clienteId) {
        carrinhos.findByClienteId(clienteId).ifPresent(carrinho -> {
            carrinho.esvaziar();
            carrinhos.save(carrinho);
        });
        return Map.of("mensagem", "Carrinho esvaziado");
    }

    @GetMapping("/clientes/{clienteId}/pedido/resumo")
    public ResumoPedido resumo(@PathVariable Long clienteId, @RequestParam String cep) {
        return servico.calcularResumo(clienteId, cep);
    }

    @PostMapping("/clientes/{clienteId}/pedidos")
    public PedidoDTO efetuarPedido(@PathVariable Long clienteId, @RequestBody NovoPedidoDTO dto) {
        EnderecoEntrega endereco = new EnderecoEntrega(dto.cep(), dto.logradouro(), dto.numero(), dto.cidade(),
                dto.uf());
        DadosPagamento pagamento = new DadosPagamento(paraForma(dto.forma()), dto.numeroCartao(), dto.chavePix());
        return paraDTO(servico.efetuarPedido(clienteId, endereco, pagamento));
    }

    @GetMapping("/clientes/{clienteId}/pedidos")
    public List<PedidoDTO> listarPedidos(@PathVariable Long clienteId) {
        return servico.listarPedidos(clienteId).stream().map(this::paraDTO).toList();
    }

    @PostMapping("/pedidos/{pedidoId}/pagamento")
    public PedidoDTO tentarNovoPagamento(@PathVariable Long pedidoId, @RequestBody PagamentoDTO dto) {
        DadosPagamento pagamento = new DadosPagamento(paraForma(dto.forma()), dto.numeroCartao(), dto.chavePix());
        return paraDTO(servico.tentarNovoPagamento(pedidoId, pagamento));
    }

    @PostMapping("/pedidos/{pedidoId}/entrega")
    public PedidoDTO confirmarEntrega(@PathVariable Long pedidoId) {
        return paraDTO(servico.confirmarEntrega(pedidoId));
    }

    @PostMapping("/pedidos/{pedidoId}/cancelamento")
    public PedidoDTO cancelar(@PathVariable Long pedidoId) {
        return paraDTO(servico.cancelarPedido(pedidoId));
    }

    @PostMapping("/pedidos/{pedidoId}/finalizacao")
    public PedidoDTO finalizar(@PathVariable Long pedidoId) {
        return paraDTO(servico.finalizarPedido(pedidoId));
    }

    @PostMapping("/teste/relogio/avancar")
    public Map<String, Object> avancarRelogio(@RequestParam long horas) {
        relogio.avancar(Duration.ofHours(horas));
        int cancelados = servico.cancelarPedidosComPagamentoExpirado();
        return Map.of("agora", LocalDateTime.now(relogio).toString(), "pedidosCancelados", cancelados);
    }

    @PostMapping("/teste/relogio/reiniciar")
    public Map<String, Object> reiniciarRelogio() {
        relogio.reiniciar();
        return Map.of("agora", LocalDateTime.now(relogio).toString());
    }

    @GetMapping("/teste/relogio")
    public Map<String, Object> consultarRelogio() {
        return Map.of("agora", LocalDateTime.now(relogio).toString());
    }

    private FormaPagamento paraForma(String forma) {
        if (forma == null || forma.isBlank()) {
            return null;
        }
        try {
            return FormaPagamento.valueOf(forma);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private CarrinhoDTO paraDTO(Carrinho carrinho) {
        List<ItemDTO> itens = carrinho.getItens().stream()
                .map(i -> new ItemDTO(i.getLivro().getTitulo(), i.getLivro().getPreco(), i.getQuantidade(),
                        i.subtotal()))
                .toList();
        return new CarrinhoDTO(itens, carrinho.subtotal());
    }

    private PedidoDTO paraDTO(Pedido p) {
        List<ItemDTO> itens = p.getItens().stream()
                .map(i -> new ItemDTO(i.getTitulo(), i.getPrecoUnitario(), i.getQuantidade(), i.subtotal()))
                .toList();
        return new PedidoDTO(p.getId(), p.getStatus().name(), p.getPerfilAplicado().name(), p.getRegiao().name(),
                p.getFormaPagamento().name(), p.getSubtotal(), p.getDesconto(), p.getFrete(), p.getTotal(),
                p.getDataCriacao(), p.getDataPrimeiraRecusa(), p.getEnderecoEntrega().getCep(), itens);
    }
}
