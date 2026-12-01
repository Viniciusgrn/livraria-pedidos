# -*- coding: utf-8 -*-
"""Engenharia reversa: le o codigo-fonte Java (producao e teste) e gera um diagrama de classes PlantUML.

Uso: python docs/engenharia_reversa.py teste > docs/diagramas/08b-engenharia-reversa-teste.puml
     python docs/engenharia_reversa.py producao-dominio dominio > docs/diagramas/08a-engenharia-reversa-dominio.puml
     python docs/engenharia_reversa.py producao-aplicacao aplicacao > docs/diagramas/08c-engenharia-reversa-aplicacao.puml
     python docs/engenharia_reversa.py producao-infra persistencia externo > docs/diagramas/08d-engenharia-reversa-infra.puml
Extrai tipos (classe, interface, enum, record), atributos, metodos publicos e relacionamentos
(heranca, realizacao, associacao por atributo e dependencia por uso)."""
import os
import re
import sys

RAIZ = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src")
PACOTES_PRODUCAO = ["dominio", "aplicacao", "persistencia", "externo"]
BASE = "br/edu/ifsp/livraria"

DECL = re.compile(r"^(?:public\s+)?(?:abstract\s+|final\s+)?(class|interface|enum|record)\s+(\w+)"
                  r"(?:\(([^)]*)\))?(?:\s+extends\s+([\w<>, .]+?))?(?:\s+implements\s+([\w<>, .]+?))?\s*\{", re.M)
CAMPO = re.compile(r"^    (?:@\w+(?:\([^)]*\))?\s+)*(private|protected|public)\s+(static\s+)?(final\s+)?"
                   r"([\w<>, .\[\]]+?)\s+(\w+)\s*(?:=[^;]*)?;", re.M)
METODO = re.compile(r"^    (public|protected)\s+(static\s+)?(?:synchronized\s+)?([\w<>, .\[\]]+?)\s+(\w+)\(([^)]*)\)"
                    r"\s*(?:throws [\w, ]+)?\s*\{", re.M)
ABSTRATO = re.compile(r"^    ([\w<>, .\[\]]+?)\s+(\w+)\(([^)]*)\);", re.M)


class Tipo:
    def __init__(self, nome, especie, pacote, teste):
        self.nome, self.especie, self.pacote, self.teste = nome, especie, pacote, teste
        self.campos, self.metodos, self.constantes = [], [], []
        self.pai, self.interfaces, self.fonte, self.testes, self.mocks = None, [], "", 0, []


def simples(tipo):
    return re.sub(r"\s+", " ", tipo.strip())


def parametros(p):
    saida = []
    for parte in re.split(r",(?![^<]*>)", p):
        parte = parte.strip()
        if parte:
            pedacos = parte.split()
            saida.append(f"{pedacos[-1]}: {' '.join(pedacos[:-1])}")
    return ", ".join(saida)


def ler(caminho, pacote, teste):
    fonte = open(caminho, encoding="utf-8").read()
    m = DECL.search(fonte)
    if not m:
        return None
    especie, nome, componentes, pai, interfaces = m.groups()
    t = Tipo(nome, especie, pacote, teste)
    t.fonte = fonte
    t.pai = simples(pai) if pai else None
    t.interfaces = [simples(i) for i in interfaces.split(",")] if interfaces else []
    if especie == "record" and componentes:
        for c in componentes.split(","):
            tipo, campo = c.strip().rsplit(" ", 1)
            t.campos.append(("-", False, simples(tipo), campo))
    if especie == "enum":
        corpo = fonte[m.end():]
        bloco = corpo.split(";")[0] if ";" in corpo else corpo.rsplit("}", 1)[0]
        t.constantes = re.findall(r"^\s*([A-Z_]+)\s*(?:\(|,|$)", bloco, re.M)
    for vis, estatico, final, tipo, campo in CAMPO.findall(fonte):
        if teste and tipo.strip() in ("Long", "LocalDateTime", "LocalDate", "EnderecoEntrega", "DadosPagamento"):
            continue  # constantes de dados de teste nao sao estruturais
        t.campos.append(({"private": "-", "protected": "#", "public": "+"}[vis], bool(estatico), simples(tipo), campo))
    if teste:
        t.testes = len(re.findall(r"@(?:Test|ParameterizedTest)\b", fonte))
        t.mocks = re.findall(r"@Mock\s+private\s+(\w+)", fonte)
    else:
        for vis, estatico, ret, metodo, params in METODO.findall(fonte):
            if metodo.startswith(("get", "set")) and especie != "interface":
                continue  # acessores omitidos para manter o diagrama legivel
            t.metodos.append(("+" if vis == "public" else "#", bool(estatico), metodo, parametros(params), simples(ret)))
        if especie == "interface":
            for ret, metodo, params in ABSTRATO.findall(fonte):
                t.metodos.append(("+", False, metodo, parametros(params), simples(ret)))
    return t


tipos = []
for pacote in PACOTES_PRODUCAO:
    pasta = os.path.join(RAIZ, "main", "java", BASE, pacote)
    for arq in sorted(os.listdir(pasta)):
        t = ler(os.path.join(pasta, arq), pacote, False)
        if t:
            tipos.append(t)
for pacote in sorted(os.listdir(os.path.join(RAIZ, "test", "java", BASE))):
    pasta = os.path.join(RAIZ, "test", "java", BASE, pacote)
    for arq in sorted(os.listdir(pasta)):
        t = ler(os.path.join(pasta, arq), pacote, True)
        if t:
            tipos.append(t)

nomes = {t.nome for t in tipos}
excecoes = {t.nome for t in tipos if t.nome.endswith("Exception")}
out = ["@startuml 08-classes-engenharia-reversa", "!pragma layout smetana", "skinparam classAttributeIconSize 0",
       "skinparam shadowing false", "skinparam defaultFontName Arial", "skinparam defaultFontSize 13", "hide circle",
       "skinparam class {", "  BackgroundColor #FFFFFF", "  BorderColor #000000", "  ArrowColor #000000",
       "  BackgroundColor<<teste>> #E8F5E9", "  BorderColor<<teste>> #2E7D32", "  BackgroundColor<<stub>> #E8F5E9", "}",
       "skinparam package {", "  BackgroundColor #F7F7F7", "  BorderColor #555555", "}", "hide empty members", ""]


def quebrar(params, limite=34):
    """Quebra listas longas de parametros em varias linhas para o diagrama caber na largura da pagina."""
    if len(params) <= limite:
        return params
    linhas, atual = [], ""
    for p in params.split(", "):
        if atual and len(atual) + len(p) + 2 > limite:
            linhas.append(atual + ",")
            atual = p
        else:
            atual = f"{atual}, {p}" if atual else p
    linhas.append(atual)
    return (chr(92) + "n      ").join(linhas)


def bloco(titulo, selecionados, alias):
    out.append(f'package "{titulo}" as {alias} {{')
    for t in selecionados:
        especie = {"record": "class", "class": "class"}.get(t.especie, t.especie)
        estereotipo = ""
        if t.teste:
            estereotipo = " <<stub>>" if t.testes == 0 else " <<teste>>"
        elif t.especie == "record":
            estereotipo = " <<record>>"
        elif t.nome in excecoes:
            estereotipo = " <<exception>>"
        out.append(f"  {especie} {t.nome}{estereotipo} {{")
        for c in t.constantes:
            out.append(f"    {c}")
        for vis, estatico, tipo, campo in t.campos:
            out.append(f"    {vis} {'{static} ' if estatico else ''}{campo}: {tipo}")
        for vis, estatico, metodo, params, ret in t.metodos:
            out.append(f"    {vis} {'{static} ' if estatico else ''}{metodo}({quebrar(params)}): {ret}")
        if t.teste and t.testes:
            out.append(f"    + {t.testes} metodos de teste (@Test / @ParameterizedTest)")
        out.append("  }")
    out.append("}")
    out.append("")


ALVOS_DE_TESTE = {
    "EfetuarPedidoServiceTest": ["EfetuarPedidoService"],
    "DadosPagamentoTest": ["DadosPagamento"],
    "PedidoTest": ["Pedido", "ItemPedido", "StatusPedido"],
    "PerfilClienteTest": ["PerfilCliente"],
    "EntidadesTest": ["Cliente", "Livro", "Carrinho", "ItemCarrinho", "EnderecoEntrega"],
    "SimuladoresTest": ["SistemaFreteSimulado", "SistemaCartaoSimulado", "SistemaBancoSimulado", "Regiao"],
}
APOIO = {"EfetuarPedidoServiceTest": ["Pedido", "Carrinho", "Cliente", "DadosPagamento"]}


def rotulo_teste(t, alvo):
    """Classifica o relacionamento de uma classe de teste: testa, usa (apoio) ou irrelevante (None)."""
    if alvo in ALVOS_DE_TESTE.get(t.nome, []):
        return "testa"
    if alvo in APOIO.get(t.nome, []):
        return "usa"
    return None


MODO = sys.argv[1] if len(sys.argv) > 1 else "producao"   # "producao" ou "teste"
out[0] = f"@startuml 08-classes-engenharia-reversa-{MODO}"
alvos_de_teste = set()
relacoes = []
for t in tipos:
    usados = set()
    if t.pai and t.pai in nomes:
        relacoes.append((t, t.pai, f"{t.pai} <|-- {t.nome}"))
        usados.add(t.pai)
    for i in t.interfaces:
        if i in nomes:
            relacoes.append((t, i, f"{i} <|.. {t.nome}"))
            usados.add(i)
    for vis, estatico, tipo, campo in t.campos:
        for alvo in re.findall(r"\w+", tipo):
            if alvo in nomes and alvo != t.nome and alvo not in usados:
                usados.add(alvo)
                if t.teste and alvo in t.mocks:
                    relacoes.append((t, alvo, f"{t.nome} ..> {alvo} : <<mock>>"))
                elif t.teste:
                    rotulo = rotulo_teste(t, alvo)
                    if rotulo:
                        relacoes.append((t, alvo, f"{t.nome} ..> {alvo} : <<{rotulo}>>"))
                else:
                    seta = "*-->" if "List<" in tipo or alvo == "EnderecoEntrega" else "-->"
                    relacoes.append((t, alvo, f"{t.nome} {seta} {alvo} : {campo}"))
    corpo = re.sub(r"^import .*$", "", t.fonte, flags=re.M)
    corpo = re.sub(r"/\*.*?\*/|//[^\n]*", "", corpo, flags=re.S)
    for alvo in sorted(nomes - usados - {t.nome}):
        if not re.search(rf"\b{alvo}\b", corpo):
            continue
        if t.teste:
            if alvo in excecoes or alvo.endswith("Repository") or alvo in ("RelogioDeTeste",):
                if alvo == "RelogioDeTeste":
                    relacoes.append((t, alvo, f"{t.nome} ..> {alvo} : <<stub>>"))
                continue
            rotulo = rotulo_teste(t, alvo)
            if rotulo:
                relacoes.append((t, alvo, f"{t.nome} ..> {alvo} : <<{rotulo}>>"))
        elif alvo in excecoes:
            relacoes.append((t, alvo, f"{t.nome} ..> {alvo} : <<throws>>"))
        elif t.nome not in excecoes:
            relacoes.append((t, alvo, f"{t.nome} ..> {alvo}"))

if MODO.startswith("producao"):
    pacotes = sys.argv[2:] or PACOTES_PRODUCAO   # ex.: producao-dominio dominio
    out.insert(1, "top to bottom direction" if pacotes == ["dominio"] else "left to right direction")
    nomes_sel = {t.nome for t in tipos if not t.teste and t.pacote in pacotes}
    for pacote in pacotes:
        bloco(f"producao: {pacote}", [t for t in tipos if not t.teste and t.pacote == pacote], f"p_{pacote}")
    externos = sorted({alvo for t, alvo, r in relacoes if t.nome in nomes_sel and alvo not in nomes_sel})
    for nome in externos:   # classes de outros pacotes aparecem apenas pelo nome
        out.append(f"class {nome} <<outro pacote>>")
        out.append(f"hide {nome} members")
    especies = {t.nome: t.especie for t in tipos}
    vertical = pacotes == ["dominio"]
    for t, alvo, r in relacoes:
        if t.nome not in nomes_sel:
            continue
        if vertical and especies.get(alvo) == "enum":      # enumeracoes uma linha abaixo das entidades
            r = r.replace(" --> ", " ---> ").replace(" ..> ", " ...> ")
        elif vertical and alvo in excecoes:                # excecoes na ultima linha
            r = r.replace(" ..> ", " ....> ")
        out.append(r)
else:
    out.insert(1, "left to right direction")
    usados_por_teste = {alvo for t, alvo, r in relacoes if t.teste}
    for pacote in sorted({t.pacote for t in tipos if t.teste}):
        bloco(f"teste: {pacote}", [t for t in tipos if t.teste and t.pacote == pacote], f"t_{pacote}")
    for pacote in PACOTES_PRODUCAO:
        selecionados = [t for t in tipos if not t.teste and t.pacote == pacote and t.nome in usados_por_teste]
        if selecionados:
            out.append(f'package "producao: {pacote}" as p_{pacote} {{')
            for t in selecionados:
                especie = "class" if t.especie == "record" else t.especie
                out.append(f"  {especie} {t.nome}")
            out.append("}")
            for t in selecionados:
                out.append(f"hide {t.nome} members")
    out.extend(r for t, alvo, r in relacoes if t.teste)
out.append("@enduml")
sys.stdout.reconfigure(encoding="utf-8")
print("\n".join(out))
