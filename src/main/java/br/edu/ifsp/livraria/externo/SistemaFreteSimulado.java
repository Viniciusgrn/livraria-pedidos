package br.edu.ifsp.livraria.externo;

import br.edu.ifsp.livraria.aplicacao.CepInvalidoException;
import br.edu.ifsp.livraria.aplicacao.SistemaFrete;
import br.edu.ifsp.livraria.dominio.Regiao;
import org.springframework.stereotype.Component;

@Component
public class SistemaFreteSimulado implements SistemaFrete {

    static final int PRIMEIRO_CEP_VALIDO = 1_000_000;
    static final int ULTIMO_CEP_SUDESTE = 39_999_999;

    @Override
    public Regiao consultarRegiao(String cep) {
        if (cep == null) {
            throw new CepInvalidoException("(vazio)");
        }
        String digitos = cep.replace("-", "").trim();
        if (!digitos.matches("\\d{8}")) {
            throw new CepInvalidoException(cep);
        }
        int numero = Integer.parseInt(digitos);
        if (numero < PRIMEIRO_CEP_VALIDO) {
            throw new CepInvalidoException(cep);
        }
        if (numero <= ULTIMO_CEP_SUDESTE) {
            return Regiao.SUDESTE;
        }
        return Regiao.OUTRAS;
    }
}
