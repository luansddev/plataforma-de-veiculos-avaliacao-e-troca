/* AutoVibe | Sugestões de troca integradas com:
   - GET /avaliacoes
   - GET /avaliacoes/:id/sugestoes (USUARIO_PAGA -> "Você paga R$ X", USUARIO_RECEBE -> "Você recebe R$ X", TROCA_DIRETA -> "Troca direta")
   - GET /propostas
   - POST /avaliacoes/:id/propostas (tratando limite de 3 propostas pendentes RN27) */

const seletor = el("seletor-av");
let minhasAvaliacoes = [];
let propostasUsuario = [];
let sugestoesAtuais = [];
let atual = null;
let alvo = null;

function toast(msg, erro = false) {
  const t = el("toast");
  if (!t) return;
  t.textContent = msg;
  t.className = erro ? "alerta-form visivel toast" : "alerta-sucesso toast";
  t.hidden = false;
  clearTimeout(toast.t);
  toast.t = setTimeout(() => (t.hidden = true), 5000);
}

function formatarBlocoDiferenca(resultadoFinanceiro, diferenca) {
  const valorAbs = Math.abs(Number(diferenca || 0));
  if (resultadoFinanceiro === "TROCA_DIRETA" || valorAbs === 0) {
    return { classe: "recebe", rotulo: "Troca direta", valorTexto: "Troca direta (R$ 0)" };
  }
  if (resultadoFinanceiro === "USUARIO_RECEBE" || Number(diferenca) < 0) {
    return { classe: "recebe", rotulo: "Você recebe", valorTexto: `Você recebe ${brl(valorAbs)}` };
  }
  return { classe: "paga", rotulo: "Você paga", valorTexto: `Você paga ${brl(valorAbs)}` };
}

async function carregarSugestoesDaAvaliacao() {
  atual = minhasAvaliacoes.find((a) => a.id === Number(seletor.value)) || null;
  if (!atual) return;

  const valida = atual.status === "VALIDA";
  const valorAval = Number(atual.valorFinal || 0);
  const min = Math.round(valorAval * 0.60);
  const max = Math.round(valorAval * 1.50);

  try {
    const [sugResp, propResp] = await Promise.all([
      valida ? AutoVibeAPI.get(`/avaliacoes/${atual.id}/sugestoes`) : Promise.resolve([]),
      AutoVibeAPI.get("/propostas").catch(() => [])
    ]);
    sugestoesAtuais = Array.isArray(sugResp) ? sugResp : [];
    propostasUsuario = Array.isArray(propResp) ? propResp : [];
  } catch (e) {
    sugestoesAtuais = [];
  }

  desenharGrade(valida, valorAval, min, max);
}

function desenharGrade(valida, valorAval, min, max) {
  const maxPropostas = 3;
  const pendentesDaAv = propostasUsuario.filter(
    (p) => p.avaliacaoId === atual.id && p.status === "PENDENTE"
  );
  const pend = pendentesDaAv.length;
  const cheio = pend >= maxPropostas;

  el("strip").innerHTML = `
    <div class="strip-item"><small>Valor avaliado</small><b>${brl(valorAval)}</b></div>
    <div class="strip-item"><small>Faixa de sugestões (60% a 150%)</small><b>${brl(min)} a ${brl(max)}</b></div>
    <div class="strip-item"><small>Validade</small><b>${valida ? "até " + dataBR(atual.validaAte) : "Expirada"}</b></div>
    <div class="strip-item"><small>Propostas pendentes</small><b>${pend} de ${maxPropostas}</b></div>`;

  const ordem = el("ordem").value;
  const lista = [...sugestoesAtuais];
  lista.sort((x, y) => {
    if (ordem === "preco") return Number(x.precoCatalogo) - Number(y.precoCatalogo);
    if (ordem === "precoDesc") return Number(y.precoCatalogo) - Number(x.precoCatalogo);
    return Math.abs(Number(x.diferenca)) - Math.abs(Number(y.diferenca));
  });

  el("contagem").innerHTML = valida
    ? `<b>${lista.length}</b> ${lista.length === 1 ? "carro sugerido" : "carros sugeridos"}`
    : "";

  const grade = el("grade");
  grade.replaceChildren();

  if (!valida) {
    grade.innerHTML = `<div class="card card-pad vazio-av"><h2 class="card-titulo">Esta avaliação expirou</h2><p>Faça uma nova avaliação para ver sugestões de troca.</p><a class="btn btn-primario" href="../usuario/nova-avaliacao.html">Nova avaliação</a></div>`;
    return;
  }
  if (!lista.length) {
    grade.innerHTML = `<div class="card card-pad vazio-av"><h2 class="card-titulo">Nenhum carro disponível nesta faixa</h2><p>Volte mais tarde ou veja o catálogo completo.</p><a class="btn btn-contorno" href="../publico/catalogo.html">Ver catálogo</a></div>`;
    return;
  }

  lista.forEach((s) => {
    const idCat = s.veiculoCatalogoId;
    const ja = pendentesDaAv.some((p) => p.veiculoCatalogoId === idCat);
    const infoDif = formatarBlocoDiferenca(s.resultadoFinanceiro, s.diferenca);
    const veicCard = {
      id: idCat,
      marca: s.marcaNome,
      modelo: s.modeloNome,
      anoModelo: s.anoModelo,
      km: s.quilometragem,
      cambio: s.cambio,
      preco: Number(s.precoCatalogo),
      fotoUrl: s.fotoUrl || null
    };

    const card = document.createElement("article");
    card.className = "card carro-card sug-card";
    card.innerHTML = `<a class="carro-foto" href="../publico/detalhe.html?id=${idCat}" aria-label="Ver ${veicCard.marca} ${veicCard.modelo}">${SVG_CARRO(132, 2.4)}<span class="foto-aviso">Foto ilustrativa</span>${BADGE("ok", "Disponível")}</a>
      <div class="carro-corpo"><span class="carro-nome"></span><div class="carro-ficha"></div>
      <div class="sug-valores">
        <div><small>Preço</small><b>${brl(veicCard.preco)}</b></div>
        <div class="sug-dif ${infoDif.classe}"><small>${infoDif.rotulo}</small><b>${s.resultadoFinanceiro === "TROCA_DIRETA" ? "Troca direta" : brl(Math.abs(Number(s.diferenca)))}</b></div>
      </div>
      <button class="btn btn-primario btn-bloco" type="button" ${ja || cheio ? "disabled" : ""}>${ja ? "Proposta enviada" : cheio ? "Limite de 3 propostas" : "Propor troca"}</button></div>`;

    card.querySelector(".carro-nome").textContent = `${veicCard.marca} ${veicCard.modelo}`;
    card.querySelector(".carro-ficha").replaceChildren(
      ...[veicCard.anoModelo, km(veicCard.km), veicCard.cambio].map((t) =>
        Object.assign(document.createElement("span"), { textContent: t })
      )
    );
    anexarFoto(card.querySelector(".carro-foto"), veicCard);
    card.querySelector("button").addEventListener("click", () => abrirConfirmacao(s, infoDif));
    grade.appendChild(card);
  });
}

function abrirConfirmacao(s, infoDif) {
  alvo = s;
  const descMeuCarro = `${atual.marcaNome} ${atual.modeloNome} · ${atual.anoModelo}`;
  el("resumo-prop").innerHTML = `
    <div class="linha"><span>Seu veículo (avaliado)</span><b>${descMeuCarro}</b></div>
    <div class="linha"><span>Valor avaliado</span><b>${brl(atual.valorFinal)}</b></div>
    <div class="linha"><span>Veículo desejado</span><b>${s.marcaNome} ${s.modeloNome} · ${s.anoModelo}</b></div>
    <div class="linha"><span>Preço no catálogo</span><b>${brl(s.precoCatalogo)}</b></div>
    <div class="linha"><span>Resultado financeiro</span><b>${infoDif.valorTexto}</b></div>`;
  el("aviso-prop").textContent = "O gestor analisará a proposta. Se aceitar, o veículo ficará reservado para você por 72 horas.";
  el("dialogo").showModal();
}

el("cancelar").onclick = () => el("dialogo").close();

el("form-confirma").addEventListener("submit", async (e) => {
  e.preventDefault();
  if (!atual || !alvo) return;

  const btn = el("form-confirma").querySelector('button[type="submit"]');
  if (btn) btn.disabled = true;

  try {
    await AutoVibeAPI.post(`/avaliacoes/${atual.id}/propostas`, {
      veiculoCatalogoId: alvo.veiculoCatalogoId
    });
    el("dialogo").close();
    toast("Proposta enviada para análise do gestor! Acompanhe em Minhas propostas.");
    await carregarSugestoesDaAvaliacao();
  } catch (err) {
    el("dialogo").close();
    toast(err.message || "Não foi possível enviar a proposta.", true);
  } finally {
    if (btn) btn.disabled = false;
  }
});

async function iniciarSugestoes() {
  let todas = [];
  try {
    const resp = await AutoVibeAPI.get("/avaliacoes");
    todas = (Array.isArray(resp) ? resp : []).sort((a, b) => b.id - a.id);
  } catch (e) {
    todas = [];
  }

  if (!todas.length) {
    el("strip").innerHTML = `<div class="card card-pad strip-vazio"><b>Você ainda não tem avaliações.</b><span>Avalie um veículo da sua garagem para ver as sugestões de troca.</span><a class="btn btn-primario" href="../usuario/nova-avaliacao.html">Fazer avaliação</a></div>`;
    document.querySelector(".sug-barra").hidden = true;
    el("grade").hidden = true;
    return;
  }

  const pedidoUrl = Number(parametro("a"));
  let pedidoSessao = 0;
  try {
    pedidoSessao = Number(sessionStorage.getItem("autovibe.ultimaAvaliacaoId") || 0);
  } catch (e) { /* ignora */ }
  const pedido = pedidoUrl || pedidoSessao;

  // Deduplica por veículo (mantendo apenas a avaliação mais recente de cada veículo)
  const porVeiculo = new Map();
  todas.forEach((a) => {
    const chave = a.veiculoUsuarioId || `av-${a.id}`;
    if (!porVeiculo.has(chave)) {
      porVeiculo.set(chave, a);
    }
  });
  if (pedidoUrl) {
    const esp = todas.find((a) => a.id === pedidoUrl);
    if (esp && esp.veiculoUsuarioId) {
      porVeiculo.set(esp.veiculoUsuarioId, esp);
    }
  }
  minhasAvaliacoes = Array.from(porVeiculo.values());

  seletor.innerHTML = minhasAvaliacoes.map((a) =>
    `<option value="${a.id}">${a.marcaNome} ${a.modeloNome} · ${a.placa || a.anoModelo} · ${brl(a.valorFinal)}${a.status === "VALIDA" ? "" : " (expirada)"}</option>`
  ).join("");

  if (pedido && minhasAvaliacoes.some((a) => a.id === pedido)) {
    seletor.value = pedido;
  }

  seletor.addEventListener("change", () => {
    try { sessionStorage.setItem("autovibe.ultimaAvaliacaoId", String(seletor.value)); } catch (e) { /* ignora */ }
    carregarSugestoesDaAvaliacao();
  });
  el("ordem").addEventListener("change", () => {
    if (!atual) return;
    const valorAval = Number(atual.valorFinal || 0);
    desenharGrade(atual.status === "VALIDA", valorAval, Math.round(valorAval * 0.60), Math.round(valorAval * 1.50));
  });

  await carregarSugestoesDaAvaliacao();
}

document.addEventListener("DOMContentLoaded", iniciarSugestoes);
