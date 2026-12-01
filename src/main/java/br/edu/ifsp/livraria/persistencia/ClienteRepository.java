package br.edu.ifsp.livraria.persistencia;

import br.edu.ifsp.livraria.dominio.Cliente;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {
}
