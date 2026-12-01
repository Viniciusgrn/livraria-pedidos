package br.edu.ifsp.livraria.persistencia;

import br.edu.ifsp.livraria.dominio.Pedido;
import br.edu.ifsp.livraria.dominio.StatusPedido;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {

    List<Pedido> findByStatus(StatusPedido status);

    List<Pedido> findByClienteIdOrderByIdDesc(Long clienteId);
}
