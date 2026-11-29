/* AutoVibe | Resultado e histórico de avaliações integrado com:
   - GET /avaliacoes e GET /avaliacoes/:id
   Exibe FIPE, fator estado, fator km, reparos, valor calculado, valor final (com ajuste do gestor se houver)
   e o aviso de que a avaliação é uma estimativa didática. */

let historicoAvaliacoes = [];

function formatarVirgula(n, casas = 2) {
  return Number(n || 0).toFixed(casas).replace(".", ",");
}

function renderizarAvaliacao(a) {
  if (!a) {
    el("resultado").hidden = true;
    el("vazio").hidden = false;
    el("btn-sug").hidden = true;
    return;
  }

  el("resultado").hidden = false;
  el("vazio").hidden = true;
  el("btn-sug").hidden = false;

  const valida = a.status === "VALIDA";
  const fipe = Number(a.valorFipe || 0);
  const fe = Number(a.fatorEstado || 1);
  const fk = Number(a.fatorKm || 1);
  const reparos = Number(a.custoReparos || 0);
  const valorCalculado = Number(a.valorCalculado || 0);
  const final = Number(a.valorFinal || valorCalculado);
  const aposEstado = fipe * fe;
  const aposKm = aposEstado * fk;
  const fmin = Math.round(final * 0.60);
  const fmax = Math.round(final * 1.50);
  const checklist = [
    a.notaLatariaPintura,
    a.notaPneusRodas,
    a.notaMotorCambio,
    a.notaInterior,
    a.notaDocumentacao
  ];

  const nomeVeic = `${a.marcaNome || ""} ${a.modeloNome || ""}`.trim();
  el("sub").textContent = `${nomeVeic} · ${a.anoModelo} · ${km(a.kmAvaliado)} · Placa ${a.placa || ""}`;
  el("mig-veiculo").textContent = nomeVeic || "Veículo";
  if (a.veiculoUsuarioId) {
    el("mig-veiculo").href = `../usuario/veiculo.html?id=${a.veiculoUsuarioId}`;
  }

  const btnSug = el("btn-sug");
  if (valida) {
    btnSug.href = `../usuario/sugestoes.html?a=${a.id}`;
    btnSug.removeAttribute("aria-disabled");
    btnSug.classList.remove("desativado");
  } else {
    btnSug.setAttribute("aria-disabled", "true");
    btnSug.removeAttribute("href");
    btnSug.classList.add("desativado");
  }

  if (a.veiculoUsuarioId) {
    const f = miniFoto("gar", a.veiculoUsuarioId, nomeVeic);
    f.classList.add("grande");
    const ant = el("valor").parentNode.querySelector(".av-foto");
    if (ant) ant.remove();
    const w = document.createElement("div");
    w.className = "av-foto";
    w.appendChild(f);
    el("valor").before(w);
  }

  const classeNome = NOME_CLASSE[a.classeEstado] || a.classeEstado;
  el("valor").innerHTML = `<small>Valor avaliado final</small>${odometro(final, "odo-lg odo-claro")}
    <div class="chips">
      <span>Estado: ${classeNome} · ${a.pontuacaoEstado} de 15 pontos</span>
      <span>${valida ? `Válida até ${dataBR(a.validaAte)}` : `Expirou em ${dataBR(a.validaAte)}`}</span>
    </div>`;

  const pct = (n) => (fipe > 0 ? Math.min(100, Math.max(0, (n / fipe) * 100)).toFixed(1) : "0");
  const passo = (l, val, n, fim) =>
    `<div class="passo-valor${fim ? " final" : ""}"><div class="l"><span>${l}</span><b>${brl(val)}</b></div><div class="trilha"><div class="enche" style="width:${pct(n)}%"></div></div></div>`;

  el("passos").innerHTML = `<h2 class="card-titulo" style="margin-bottom:14px">Como chegamos a esse valor</h2>
    ${passo(`Valor FIPE (${a.mesReferenciaFipe || "referência"})`, fipe, fipe)}
    ${passo(`Depois do estado do carro (× ${formatarVirgula(fe)})`, aposEstado, aposEstado)}
    ${passo(`Depois da quilometragem (× ${formatarVirgula(fk)})`, aposKm, aposKm)}
    ${passo(`Valor calculado, após reparos (− ${brl(reparos)})`, valorCalculado, valorCalculado, !a.ajusteJustificativa)}
    ${a.ajusteJustificativa ? passo(`Valor final ajustado pelo gestor (${a.ajustadoPor || "Gestor"})`, final, final, true) : ""}`;

  if (a.ajusteJustificativa) {
    const pctAjuste = valorCalculado > 0 ? (((final - valorCalculado) / valorCalculado) * 100) : 0;
    el("nota-gestor").innerHTML = `<b>Ajuste do gestor (${pctAjuste >= 0 ? "+" : ""}${formatarVirgula(pctAjuste, 1)}% por ${a.ajustadoPor || "Gestor"}):</b> ${a.ajusteJustificativa}`;
  } else {
    el("nota-gestor").innerHTML = `<b>Ajuste do gestor:</b> nenhum aplicado. O gestor pode ajustar o valor calculado em até 10%, sempre com justificativa obrigatória.`;
  }

  const pips = (n) => `<span class="p">${[0, 1, 2].map((k) => `<i class="${k < n ? "on" : ""}"></i>`).join("")}</span>`;
  el("checklist").innerHTML = `<h2 class="card-titulo">Checklist de estado</h2>
    <div style="margin-top:4px">${GRUPOS_CHECK.map((g, i) => `<div class="check-linha"><span>${g.nome}</span><span class="pips">${pips(checklist[i])}<b>${checklist[i]} de 3</b></span></div>`).join("")}</div>
    <div class="total-check"><span>Total ${a.pontuacaoEstado} de 15 · classe ${classeNome}</span><b>× ${formatarVirgula(fe)}</b></div>`;

  el("formula").innerHTML = `<h2 class="card-titulo">Fórmula usada</h2>
    <p style="margin-top:8px;font-size:13.5px;line-height:1.55;color:var(--cinza-600)">Valor = max(0, (FIPE × F<sub>estado</sub> × F<sub>km</sub>) − C<sub>reparos</sub>). Esta avaliação é uma estimativa didática e não representa uma oferta de compra.</p>`;

  const idade = Math.max(1, new Date().getFullYear() - Number(a.anoModelo || new Date().getFullYear()));
  const esperado = idade * 12000;
  const difKm = Number(a.kmAvaliado || 0) - esperado;

  el("km").innerHTML = `<h2 class="card-titulo" style="margin-bottom:6px">Quilometragem</h2>
    <div class="linha"><span>Idade considerada</span><b>${idade} ${idade === 1 ? "ano" : "anos"}</b></div>
    <div class="linha"><span>Esperado (12.000 km por ano)</span><b>${km(esperado)}</b></div>
    <div class="linha"><span>Quilometragem avaliada</span><b>${km(a.kmAvaliado)}</b></div>
    <div class="linha"><span>${difKm >= 0 ? "Excedente" : "Abaixo do esperado"}</span><b>${km(Math.abs(difKm))}</b></div>
    <div class="linha"><span>Fator de quilometragem (F<sub>km</sub>)</span><b>× ${formatarVirgula(fk)}</b></div>
    <h2 class="card-titulo" style="margin:20px 0 6px">Reparos pendentes</h2>
    <div class="linha"><span>${reparos > 0 ? "Soma com a peça de melhor custo por 1.000 km + mão de obra" : "Nenhum reparo pendente"}</span><b style="color:${reparos > 0 ? "#8A2F27" : "inherit"}">${reparos > 0 ? "− " + brl(reparos) : brl(0)}</b></div>`;

  el("proximo").innerHTML = valida
    ? `<h2 class="card-titulo">Próximo passo</h2><p>Veja carros disponíveis no catálogo entre <b>${brl(fmin)}</b> e <b>${brl(fmax)}</b> (de 60% a 150% do valor avaliado).</p><a class="btn btn-primario" href="../usuario/sugestoes.html?a=${a.id}">Ver sugestões de troca</a>`
    : `<h2 class="card-titulo">Avaliação expirada</h2><p>O prazo de validade desta avaliação encerrou. Solicite uma nova avaliação para voltar a ver sugestões de troca.</p><a class="btn btn-primario" href="../usuario/nova-avaliacao.html${a.veiculoUsuarioId ? `?id=${a.veiculoUsuarioId}` : ""}">Nova avaliação</a>`;
}

async function iniciarAvaliacao() {
  const idPedido = Number(parametro("id"));
  const ehAvaliacaoDireta = parametro("av") === "1";

  try {
    const lista = await AutoVibeAPI.get("/avaliacoes");
    const todas = (Array.isArray(lista) ? lista : []).sort((a, b) => b.id - a.id);

    let selecionada = null;
    if (idPedido) {
      if (ehAvaliacaoDireta) {
        try {
          selecionada = await AutoVibeAPI.get(`/avaliacoes/${idPedido}`);
        } catch (e) {
          selecionada = todas.find((a) => a.id === idPedido) || null;
        }
      } else {
        selecionada = todas.find((a) => a.id === idPedido)
          || todas.find((a) => a.veiculoUsuarioId === idPedido)
          || null;
      }
    }
    if (!selecionada && todas.length > 0) {
      selecionada = todas[0];
    }

    // Deduplica por veículo (mantendo a avaliação mais recente de cada veículo)
    const porVeiculo = new Map();
    todas.forEach((av) => {
      const chave = av.veiculoUsuarioId || `av-${av.id}`;
      if (!porVeiculo.has(chave)) {
        porVeiculo.set(chave, av);
      }
    });
    if (selecionada && selecionada.veiculoUsuarioId) {
      porVeiculo.set(selecionada.veiculoUsuarioId, selecionada);
    }
    historicoAvaliacoes = Array.from(porVeiculo.values());

    const boxHist = el("box-historico-av");
    const selHist = el("seletor-historico-av");
    if (boxHist && selHist && historicoAvaliacoes.length > 1) {
      boxHist.hidden = false;
      selHist.innerHTML = historicoAvaliacoes.map((av) =>
        `<option value="${av.id}" ${selecionada && av.id === selecionada.id ? "selected" : ""}>${av.marcaNome} ${av.modeloNome} · ${av.placa || av.anoModelo} (${brl(av.valorFinal)})</option>`
      ).join("");
      selHist.addEventListener("change", async () => {
        const idSel = Number(selHist.value);
        try {
          const det = await AutoVibeAPI.get(`/avaliacoes/${idSel}`);
          try { sessionStorage.setItem("autovibe.ultimaAvaliacaoId", String(det.id)); } catch (e) { /* ignora */ }
          renderizarAvaliacao(det);
        } catch (err) {
          renderizarAvaliacao(historicoAvaliacoes.find((x) => x.id === idSel));
        }
      });
    }

    if (selecionada && selecionada.id) {
      try { sessionStorage.setItem("autovibe.ultimaAvaliacaoId", String(selecionada.id)); } catch (e) { /* ignora */ }
    }
    renderizarAvaliacao(selecionada);
  } catch (e) {
    renderizarAvaliacao(null);
  }
}

document.addEventListener("DOMContentLoaded", iniciarAvaliacao);
