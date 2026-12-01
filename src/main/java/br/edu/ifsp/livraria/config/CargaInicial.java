package br.edu.ifsp.livraria.config;

import br.edu.ifsp.livraria.dominio.Carrinho;
import br.edu.ifsp.livraria.dominio.Cliente;
import br.edu.ifsp.livraria.dominio.Livro;
import br.edu.ifsp.livraria.persistencia.CarrinhoRepository;
import br.edu.ifsp.livraria.persistencia.ClienteRepository;
import br.edu.ifsp.livraria.persistencia.LivroRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class CargaInicial implements CommandLineRunner {

    private final ClienteRepository clientes;
    private final LivroRepository livros;
    private final CarrinhoRepository carrinhos;

    public CargaInicial(ClienteRepository clientes, LivroRepository livros, CarrinhoRepository carrinhos) {
        this.clientes = clientes;
        this.livros = livros;
        this.carrinhos = carrinhos;
    }

    @Override
    public void run(String... args) {
        LocalDate hoje = LocalDate.now();

        livros.save(new Livro("Engenharia de Software", "Ian Sommerville", new BigDecimal("100.00")));
        livros.save(new Livro("Introducao ao Teste de Software", "Delamaro, Maldonado e Jino", new BigDecimal("80.00")));
        livros.save(new Livro("Principios de Analise e Projeto de Sistemas com UML", "Eduardo Bezerra", new BigDecimal("120.00")));
        livros.save(new Livro("Garantia da Qualidade de Software", "Alexandre Bartie", new BigDecimal("59.90")));

        novoCliente("Ana (6 meses - sem perfil)", hoje.minusMonths(6));
        novoCliente("Bruno (1 ano menos 1 dia - sem perfil)", hoje.minusYears(1).plusDays(1));
        novoCliente("Carla (exatamente 1 ano - bronze)", hoje.minusYears(1));
        novoCliente("Diego (2 anos - bronze)", hoje.minusYears(2));
        novoCliente("Elisa (3 anos menos 1 dia - bronze)", hoje.minusYears(3).plusDays(1));
        novoCliente("Fabio (exatamente 3 anos - prata)", hoje.minusYears(3));
        novoCliente("Gabi (4 anos - prata)", hoje.minusYears(4));
        novoCliente("Hugo (exatamente 5 anos - prata)", hoje.minusYears(5));
        novoCliente("Iris (5 anos e 1 dia - ouro)", hoje.minusYears(5).minusDays(1));
        novoCliente("Joao (8 anos - ouro)", hoje.minusYears(8));
    }

    private void novoCliente(String nome, LocalDate dataCadastro) {
        String email = nome.substring(0, nome.indexOf(' ')).toLowerCase() + "@email.com";
        Cliente cliente = clientes.save(new Cliente(nome, email, dataCadastro));
        carrinhos.save(new Carrinho(cliente));
    }
}
