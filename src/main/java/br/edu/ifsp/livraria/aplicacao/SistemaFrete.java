package br.edu.ifsp.livraria.aplicacao;

import br.edu.ifsp.livraria.dominio.Regiao;

public interface SistemaFrete {

    Regiao consultarRegiao(String cep);
}
