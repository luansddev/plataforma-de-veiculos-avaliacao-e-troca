/* AutoVibe | Nova avaliação integrada com:
   - GET /garagem
   - GET /fipe/consulta?marca=&modelo=&ano=
   - GET /garagem/:id/problemas
   - GET /avaliacoes
   - POST /avaliacoes (checklist de 5 itens de 0 a 3 pontos) */

const sel = el("veiculo");
const fipeCampo = el("fipe");
let ativos = [];
let reparosPorVeiculo = {};
let avaliacoesUsuario = [];

function erroEm(id, msg) {
  const c = document.querySelector(`[data-campo="${id}"]`);
  if (!c) return;
  c.classList.toggle("erro", !!msg);
  const span = c.querySelector(".msg-erro");
  if (span) span.textContent = msg || "";
}

function veiculoSelecionado() {
  return ativos.find((v) => v.id === Number(sel.value)) || null;
}

function respostasChecklist() {
  return GRUPOS_CHECK.map((g, i) => {
    const r = document.querySelector(`input[name="g${i}"]:checked`);
    return r ? Number(r.value) : null;
  });
}

function calcularPreviaLocal(v, respostas, fipe) {
  const P = parametros();
  const pontos = respostas.reduce((a, b) => a + b, 0);
  const classe = pontos >= 13 ? "EXCELENTE" : pontos >= 9 ? "BOM" : pontos >= 5 ? "REGULAR" : "RUIM";
  const fe = { EXCELENTE: 1.0, BOM: 0.95, REGULAR: 0.88, RUIM: 0.78 }[classe];
  const idade = Math.max(1, new Date().getFullYear() - v.anoModelo);
  const esperado = idade * (P.kmAno || 12000);
  const deltaMil = (v.km - esperado) / 1000;
  let fk = 1.0;
  if (deltaMil > 0) {
    fk = 1.0 - Math.min(0.15, deltaMil * 0.005);
  } else if (deltaMil < 0) {
    fk = 1.0 + Math.min(0.05, Math.abs(deltaMil) * 0.003);
  }
  const reparos = Number(reparosPorVeiculo[v.id] || 0);
  const aposEstado = fipe * fe;
  const aposKm = aposEstado * fk;
  const valor = Math.max(0, aposKm - reparos);
  return { pontos, classe, fe, fk, reparos, fipe, aposEstado, aposKm, valor };
}

function previa() {
  const v = veiculoSelecionado();
  const r = respostasChecklist();
  const fipe = Number(fipeCampo.value);
  const p = el("prev");
  if (!p || !v) return null;

  if (r.includes(null) || !(fipe > 0)) {
    const feitas = r.filter((x) => x !== null).length;
    p.innerHTML = `<div class="prev-vazio"><span class="rotulo-tec rotulo-claro">Prévia</span><b>Valor estimado</b><p>Responda os 5 itens e confira o valor FIPE para ver a prévia.</p><div class="prev-prog"><i style="width:${feitas / 5 * 100}%"></i></div><small>${feitas} de 5 itens respondidos</small></div>`;
    return null;
  }

  const c = calcularPreviaLocal(v, r, fipe);
  p.innerHTML = `<div class="valor-card"><small>Valor estimado</small>${odometro(c.valor, "odo-md odo-claro")}<div class="chips"><span>Estado: ${NOME_CLASSE[c.classe]} · ${c.pontos} de 15 pontos</span></div></div>
    <div class="card card-pad linhas"><div class="linha"><span>Valor FIPE</span><b>${brl(c.fipe)}</b></div><div class="linha"><span>Estado (× ${c.fe.toFixed(2).replace(".", ",")})</span><b>${brl(c.aposEstado)}</b></div><div class="linha"><span>Quilometragem (× ${c.fk.toFixed(2).replace(".", ",")})</span><b>${brl(c.aposKm)}</b></div><div class="linha"><span>Reparos pendentes</span><b>− ${brl(c.reparos)}</b></div></div>
    <p class="nota-pagina">Esta prévia é uma estimativa didática e desconta automaticamente os reparos pendentes registrados em Problemas e peças.</p>`;
  return c;
}

async function consultarFipeEReparosDoVeiculo() {
  const v = veiculoSelecionado();
  if (!v) return;

  const ajuda = el("ajuda-fipe");
  if (ajuda) ajuda.textContent = "Consultando tabela FIPE na API...";

  const [fipeResp, problemasResp] = await Promise.all([
    AutoVibeAPI.get("/fipe/consulta", { marca: v.marca, modelo: v.modelo, ano: v.anoModelo }).catch(() => null),
    AutoVibeAPI.get(`/garagem/${v.id}/problemas`).catch(() => [])
  ]);

  const listaProb = Array.isArray(problemasResp) ? problemasResp : [];
  reparosPorVeiculo[v.id] = listaProb
    .filter((p) => p.status === "PENDENTE")
    .reduce((soma, p) => soma + Number(p.custoEstimadoReparo || p.maoDeObraEstimada || 0), 0);

  if (fipeResp && fipeResp.valorFipe) {
    fipeCampo.value = Number(fipeResp.valorFipe);
    if (ajuda) {
      ajuda.textContent = `Valor FIPE oficial (${fipeResp.mesReferencia || "referência atual"}): ${brl(fipeResp.valorFipe)}.`;
    }
  } else {
    fipeCampo.value = 95000;
    if (ajuda) {
      ajuda.textContent = "Modelo/ano ainda sem cotação no cache FIPE. Valor de referência sugerido preenchido (você pode ajustá-lo).";
    }
  }

  const jaValida = avaliacoesUsuario.find((a) => a.veiculoUsuarioId === v.id && a.status === "VALIDA");
  if (el("aviso-valida")) {
    el("aviso-valida").textContent = jaValida
      ? `Este veículo já possui uma avaliação válida (${brl(jaValida.valorFinal)}). Gerar uma nova avaliação adicionará um novo registro ao histórico.`
      : "";
  }

  previa();
}

async function iniciarNovaAvaliacao() {
  try {
    const [garagemResp, avalsResp] = await Promise.all([
      AutoVibeAPI.get("/garagem"),
      AutoVibeAPI.get("/avaliacoes").catch(() => [])
    ]);

    avaliacoesUsuario = Array.isArray(avalsResp) ? avalsResp : [];
    ativos = (Array.isArray(garagemResp) ? garagemResp : [])
      .filter((v) => v.status === "ATIVO")
      .map((v) => ({
        id: v.id,
        marca: v.marcaNome || v.marca || "",
        modelo: v.modeloNome || v.modelo || "",
        anoModelo: v.anoModelo,
        km: Number(v.quilometragem ?? v.km ?? 0),
        placa: v.placa || ""
      }));
  } catch (e) {
    ativos = [];
  }

  if (!ativos.length) {
    el("form-av").innerHTML = `<p>Você não tem veículos ativos na garagem.</p><a class="btn btn-primario" href="../usuario/cadastro-veiculo.html">Cadastrar veículo</a>`;
    return;
  }

  sel.innerHTML = ativos.map((v) => `<option value="${v.id}">${v.marca} ${v.modelo} · ${v.placa}</option>`).join("");
  const pre = Number(parametro("id"));
  if (ativos.some((v) => v.id === pre)) {
    sel.value = pre;
  } else if (ativos.length > 0) {
    sel.value = ativos[ativos.length - 1].id;
  }

  const campoVeic = sel.closest(".campo");
  const foto = document.createElement("div");
  foto.className = "av-foto";
  campoVeic.after(foto);

  const mostrarFoto = () => {
    const v = veiculoSelecionado();
    foto.replaceChildren();
    if (!v) return;
    const f = miniFoto("gar", v.id, `${v.marca} ${v.modelo}`);
    f.classList.add("grande");
    foto.appendChild(f);
  };
  mostrarFoto();

  el("check").innerHTML = GRUPOS_CHECK.map((g, i) => `
    <fieldset class="check-grupo" data-campo="g${i}"><legend>${g.nome}</legend><span class="dica-grupo">${g.dica}</span>
      <div class="seg" role="radiogroup" aria-label="${g.nome}">${NOTAS_CHECK.map((n, k) => `<label><input type="radio" name="g${i}" value="${k}"><span><b>${k}</b>${n}</span></label>`).join("")}</div>
      <span class="msg-erro"></span></fieldset>`).join("");

  sel.addEventListener("change", () => {
    mostrarFoto();
    consultarFipeEReparosDoVeiculo();
  });
  fipeCampo.addEventListener("input", () => {
    erroEm("fipe", "");
    previa();
  });
  el("check").addEventListener("change", (e) => {
    const fs = e.target.closest(".check-grupo");
    if (fs) {
      fs.classList.remove("erro");
      const msg = fs.querySelector(".msg-erro");
      if (msg) msg.textContent = "";
    }
    previa();
  });

  el("form-av").addEventListener("submit", async (e) => {
    e.preventDefault();
    const v = veiculoSelecionado();
    const r = respostasChecklist();
    const fipe = Number(fipeCampo.value);
    let ok = true;

    GRUPOS_CHECK.forEach((g, i) => {
      const falta = r[i] === null;
      const grupo = document.querySelector(`[data-campo="g${i}"]`);
      if (grupo) {
        grupo.classList.toggle("erro", falta);
        const span = grupo.querySelector(".msg-erro");
        if (span) span.textContent = falta ? "Escolha uma nota de 0 a 3." : "";
      }
      if (falta) ok = false;
    });

    erroEm("fipe", fipe > 0 ? "" : "Informe o valor FIPE de referência.");
    if (!(fipe > 0)) ok = false;

    const alerta = el("alerta");
    alerta.classList.toggle("visivel", !ok);
    alerta.textContent = ok ? "" : "Responda os 5 itens do checklist e confira o valor FIPE para continuar.";
    if (!ok || !v) return;

    const btn = el("form-av").querySelector('button[type="submit"]');
    const txtOrig = btn ? btn.textContent : "Gerar avaliação";
    if (btn) { btn.disabled = true; btn.textContent = "Calculando avaliação..."; }

    try {
      const criada = await AutoVibeAPI.post("/avaliacoes", {
        veiculoUsuarioId: v.id,
        quilometragem: v.km,
        latariaPintura: r[0],
        pneusRodas: r[1],
        motorCambio: r[2],
        interior: r[3],
        documentacao: r[4],
        valorFipeManual: fipe
      });
      try {
        sessionStorage.setItem("autovibe.ultimaAvaliacaoId", String(criada.id));
      } catch (errStorage) { /* ignora */ }
      window.location.href = `../usuario/avaliacao.html?id=${criada.id}&av=1`;
    } catch (err) {
      alerta.textContent = err.message || "Não foi possível gerar a avaliação.";
      alerta.classList.add("visivel");
      if (btn) { btn.disabled = false; btn.textContent = txtOrig; }
    }
  });

  await consultarFipeEReparosDoVeiculo();
}

document.addEventListener("DOMContentLoaded", iniciarNovaAvaliacao);
