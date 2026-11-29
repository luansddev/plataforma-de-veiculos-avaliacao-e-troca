/* AutoVibe | Detalhes do veículo do catálogo integrado com GET /catalogo/:id */

const SITUACAO = {
  DISPONIVEL: { texto: "Disponível", classe: "disponivel" },
  RESERVADO:  { texto: "Reservado",  classe: "reservado" }
};

function preencher(v) {
  const sit = SITUACAO[v.status] || SITUACAO.DISPONIVEL;

  document.title = `AutoVibe | ${v.marca} ${v.modelo}`;
  el("migalha-marca").textContent = v.marca;
  el("migalha-modelo").textContent = v.modelo;

  el("r-marca").textContent = v.marca;
  el("r-modelo").textContent = v.modelo;
  el("r-meta").textContent = `${v.anoModelo} · ${km(v.km)} · ${v.combustivel} · ${v.cambio}`;
  el("r-preco").innerHTML = odometro(v.preco, "odo-md");
  montarCarrossel(document.getElementById("foto-principal"), document.getElementById("miniaturas"), v);

  el("f-marca").textContent = v.marca;
  el("f-modelo").textContent = v.modelo;
  el("f-cor").textContent = v.cor;
  el("f-fabricacao").textContent = v.anoFabricacao;
  el("f-anomodelo").textContent = v.anoModelo;
  el("f-km").textContent = km(v.km);
  el("f-combustivel").textContent = v.combustivel;
  el("f-cambio").textContent = v.cambio;

  const situacao = el("f-situacao");
  situacao.textContent = sit.texto;
  situacao.className = `situacao-${sit.classe}`;

  el("selo-foto-texto").textContent = sit.texto;
  el("selo-foto").classList.toggle("reservado", v.status === "RESERVADO");

  const botao = el("btn-avaliar");
  const token = window.AutoVibeAPI ? AutoVibeAPI.obterToken() : null;
  if (v.status === "RESERVADO") {
    botao.textContent = "Veículo reservado";
    botao.removeAttribute("href");
    botao.setAttribute("aria-disabled", "true");
    el("r-nota").textContent = "Este veículo está reservado no momento. Volte ao catálogo para ver outras opções.";
  } else if (token) {
    botao.href = `../usuario/nova-avaliacao.html?veiculo=${v.id}`;
    el("r-nota").textContent = v.descricao || "Avalie seu veículo atual na garagem para simular a troca por este carro.";
    AutoVibeAPI.get("/avaliacoes", null, { redirectOn401: false })
      .then((lista) => {
        const validas = (Array.isArray(lista) ? lista : [])
          .filter((a) => a.status === "VALIDA")
          .sort((a, b) => b.id - a.id);
        if (!validas.length) return;
        let idSalvo = 0;
        try { idSalvo = Number(sessionStorage.getItem("autovibe.ultimaAvaliacaoId") || 0); } catch (e) { /* ignora */ }
        const escolhida = validas.find((a) => a.id === idSalvo) || validas[0];
        botao.textContent = "Ver nas sugestões de troca";
        botao.href = `../usuario/sugestoes.html?a=${escolhida.id}&veiculo=${v.id}`;
      })
      .catch(() => { /* mantém link de nova avaliação se falhar */ });
  } else {
    botao.href = `../publico/login.html?destino=avaliacao&veiculo=${v.id}`;
    if (v.descricao) {
      el("r-nota").textContent = `${v.descricao} · Entre na sua conta para avaliar e propor troca.`;
    }
  }
}

function atualizarTopoPublico() {
  if (!window.AutoVibeAPI) return;
  const token = AutoVibeAPI.obterToken();
  const sessao = AutoVibeAPI.obterUsuarioSessao();
  const acoes = document.querySelector("header.topo .acoes");
  if (!acoes || !token || !sessao) return;
  const destino = sessao.perfil === "GESTOR" ? "../gestor/painel.html" : "../usuario/garagem.html";
  const rotulo = sessao.perfil === "GESTOR" ? "Painel do gestor" : "Minha garagem";
  acoes.innerHTML = `<a class="link-entrar" href="${destino}">${rotulo}</a><button type="button" class="btn btn-contorno btn-sm" id="btn-sair-topo">Sair</button>`;
  const btnSair = el("btn-sair-topo");
  if (btnSair) {
    btnSair.addEventListener("click", () => {
      AutoVibeAPI.limparSessao();
      window.location.href = "../publico/login.html";
    });
  }
}

function exibirNaoEncontrado(titulo, mensagem) {
  el("detalhe").hidden = true;
  const box = el("nao-encontrado");
  box.hidden = false;
  if (titulo) box.querySelector("h1").textContent = titulo;
  if (mensagem) box.querySelector("p").textContent = mensagem;
  document.querySelector(".migalhas").hidden = true;
  document.title = `AutoVibe | ${titulo || "Veículo não encontrado"}`;
}

async function iniciar() {
  atualizarTopoPublico();
  if (el("ano")) el("ano").textContent = new Date().getFullYear();

  const id = Number(new URLSearchParams(window.location.search).get("id"));
  if (!id) {
    exibirNaoEncontrado("Veículo não encontrado", "Identificador do veículo não informado.");
    return;
  }

  el("r-modelo").textContent = "Carregando veículo...";

  try {
    const resposta = await AutoVibeAPI.get(`/catalogo/${id}`, null, { auth: false });
    const veiculo = AutoVibeAPI.normalizarVeiculoCatalogo(resposta);
    if (!veiculo || veiculo.status === "VENDIDO") {
      exibirNaoEncontrado("Veículo não encontrado", "Este veículo não existe ou já foi vendido.");
      return;
    }
    preencher(veiculo);
  } catch (erro) {
    if (erro.status === 404) {
      exibirNaoEncontrado("Veículo não encontrado", "Este veículo não existe ou saiu do catálogo.");
    } else {
      exibirNaoEncontrado("Erro ao carregar veículo", erro.message || "Não foi possível consultar os detalhes do veículo no momento.");
    }
  }
}

document.addEventListener("DOMContentLoaded", iniciar);
