/* AutoVibe | Detalhes do veículo do catálogo
   O veículo vem do parâmetro ?id= da URL (ex.: ../publico/detalhe.html?id=2).
   Os dados abaixo são de exemplo; quando houver back-end, trocar por uma chamada à API. */

const SITUACAO = {
  DISPONIVEL: { texto: "Disponível", classe: "disponivel" },
  RESERVADO:  { texto: "Reservado",  classe: "reservado" }
};


function buscarVeiculo() {
  const id = Number(new URLSearchParams(window.location.search).get("id"));
  return CATALOGO.find((v) => v.id === id && v.status !== "VENDIDO") || null;
}

function preencher(v) {
  const sit = SITUACAO[v.status];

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
  if (v.status === "RESERVADO") {
    botao.textContent = "Veículo reservado";
    botao.removeAttribute("href");
    botao.setAttribute("aria-disabled", "true");
    el("r-nota").textContent = "Este veículo está reservado no momento. Volte ao catálogo para ver outras opções.";
  } else {
    botao.href = `../publico/login.html?destino=avaliacao&veiculo=${v.id}`;
  }
}

function iniciar() {
  const veiculo = buscarVeiculo();
  if (!veiculo) {
    el("detalhe").hidden = true;
    el("nao-encontrado").hidden = false;
    document.querySelector(".migalhas").hidden = true;
    document.title = "AutoVibe | Veículo não encontrado";
  } else {
    preencher(veiculo);
  }
  el("ano").textContent = new Date().getFullYear();
}

document.addEventListener("DOMContentLoaded", iniciar);
