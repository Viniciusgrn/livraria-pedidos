package br.edu.ifsp.livraria.persistencia;

import br.edu.ifsp.livraria.dominio.Carrinho;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CarrinhoRepository extends JpaRepository<Carrinho, Long> {

    Optional<Carrinho> findByClienteId(Long clienteId);
}
