package br.edu.ifsp.livraria.persistencia;

import br.edu.ifsp.livraria.dominio.Livro;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LivroRepository extends JpaRepository<Livro, Long> {
}
