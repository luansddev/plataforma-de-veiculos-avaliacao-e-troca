/* AutoVibe | Parâmetros globais do sistema integrados com:
   - GET /parametros
   - PUT /parametros (RN20 e RN24) */

const erroEm = (id, msg) => {
  const c = document.querySelector(`[data-campo="${id}"]`);
  if (!c) return;
  c.classList.toggle("erro", !!msg);
  const span = c.querySelector(".msg-erro");
  if (span) span.textContent = msg || "";
};

function mapaPadraoUi() {
  const P = parametros();
  return {
    "f-EXCELENTE": P.fatores.EXCELENTE,
    "f-BOM": P.fatores.BOM,
    "f-REGULAR": P.fatores.REGULAR,
    "f-RUIM": P.fatores.RUIM,
    "l-EXCELENTE": P.limites.EXCELENTE,
    "l-BOM": P.limites.BOM,
    "l-REGULAR": P.limites.REGULAR,
    kmAno: P.kmAno,
    perda: P.perdaPorMilKm,
    ajusteMax: P.ajusteMax,
    validade: P.validadeDias,
    reserva: P.reservaHoras,
    maxProp: P.maxPropostas,
    faixaMin: P.faixaMin,
    faixaMax: P.faixaMax,
    maxVeic: P.maxVeiculos,
    "i-oleo": P.planoIntervalos.oleo,
    "i-ar": P.planoIntervalos.ar,
    "i-correia": P.planoIntervalos.correia
  };
}

function preencher(m) {
  Object.entries(m).forEach(([id, v]) => {
    if (el(id)) el(id).value = v;
  });
}

function aplicarListaDaApi(lista) {
  const dict = {};
  (Array.isArray(lista) ? lista : []).forEach((p) => {
    dict[p.chave] = Number(p.valor);
  });

  const m = mapaPadraoUi();
  if (dict.fator_estado_excelente !== undefined) m["f-EXCELENTE"] = dict.fator_estado_excelente;
  if (dict.fator_estado_bom !== undefined) m["f-BOM"] = dict.fator_estado_bom;
  if (dict.fator_estado_regular !== undefined) m["f-REGULAR"] = dict.fator_estado_regular;
  if (dict.fator_estado_ruim !== undefined) m["f-RUIM"] = dict.fator_estado_ruim;
  if (dict.km_esperado_por_ano !== undefined) m.kmAno = Math.round(dict.km_esperado_por_ano);
  if (dict.perda_por_mil_km_excedente !== undefined) {
    m.perda = dict.perda_por_mil_km_excedente <= 0.1 ? Number((dict.perda_por_mil_km_excedente * 100).toFixed(2)) : dict.perda_por_mil_km_excedente;
  }
  if (dict.ajuste_maximo_gestor_percentual !== undefined) {
    m.ajusteMax = dict.ajuste_maximo_gestor_percentual <= 1 ? Math.round(dict.ajuste_maximo_gestor_percentual * 100) : dict.ajuste_maximo_gestor_percentual;
  }
  if (dict.validade_avaliacao_dias !== undefined) m.validade = Math.round(dict.validade_avaliacao_dias);
  if (dict.reserva_horas !== undefined) m.reserva = Math.round(dict.reserva_horas);
  if (dict.maximo_propostas_pendentes !== undefined) m.maxProp = Math.round(dict.maximo_propostas_pendentes);
  if (dict.faixa_sugestao_minima !== undefined) {
    m.faixaMin = dict.faixa_sugestao_minima <= 2 ? Math.round(dict.faixa_sugestao_minima * 100) : dict.faixa_sugestao_minima;
  }
  if (dict.faixa_sugestao_maxima !== undefined) {
    m.faixaMax = dict.faixa_sugestao_maxima <= 5 ? Math.round(dict.faixa_sugestao_maxima * 100) : dict.faixa_sugestao_maxima;
  }

  preencher(m);
}

async function carregarParametrosDaApi() {
  preencher(mapaPadraoUi());
  try {
    const resp = await AutoVibeAPI.get("/parametros");
    aplicarListaDaApi(resp);
  } catch (e) {
    const a = el("alerta");
    if (a) {
      a.textContent = e.message || "Erro ao consultar parâmetros globais.";
      a.classList.add("visivel");
    }
  }
}

el("restaurar").onclick = async () => {
  if (!confirm("Restaurar todos os parâmetros globais para os valores padrão?")) return;
  try {
    localStorage.removeItem(CHAVE_PARAMETROS);
  } catch (e) { /* ignora */ }

  const payloadPadrao = {
    fator_estado_excelente: "1.00",
    fator_estado_bom: "0.95",
    fator_estado_regular: "0.88",
    fator_estado_ruim: "0.78",
    km_esperado_por_ano: "12000",
    perda_por_mil_km_excedente: "0.005",
    validade_avaliacao_dias: "7",
    ajuste_maximo_gestor_percentual: "0.10",
    faixa_sugestao_minima: "0.60",
    faixa_sugestao_maxima: "1.50",
    maximo_propostas_pendentes: "3",
    reserva_horas: "72"
  };

  try {
    const resp = await AutoVibeAPI.put("/parametros", { parametros: payloadPadrao });
    aplicarListaDaApi(resp);
    const ok = el("ok");
    ok.textContent = "Parâmetros restaurados para o padrão no banco de dados.";
    ok.hidden = false;
  } catch (err) {
    const a = el("alerta");
    a.textContent = err.message || "Erro ao restaurar parâmetros.";
    a.classList.add("visivel");
  }
};

el("form-par").addEventListener("submit", async (e) => {
  e.preventDefault();
  el("ok").hidden = true;

  const v = {};
  Object.keys(mapaPadraoUi()).forEach((id) => (v[id] = Number(el(id).value)));
  const er = {};
  const pos = (id) => !(v[id] > 0);
  Object.keys(v).forEach((id) => { if (pos(id)) er[id] = "Informe um valor maior que zero."; });
  ["f-EXCELENTE", "f-BOM", "f-REGULAR", "f-RUIM"].forEach((id) => {
    if (!er[id] && v[id] > 1) er[id] = "O fator não pode passar de 1,00.";
  });
  if (!er["f-BOM"] && v["f-BOM"] > v["f-EXCELENTE"]) er["f-BOM"] = "Deve ser menor ou igual ao fator Excelente.";
  if (!er["f-REGULAR"] && v["f-REGULAR"] > v["f-BOM"]) er["f-REGULAR"] = "Deve ser menor ou igual ao fator Bom.";
  if (!er["f-RUIM"] && v["f-RUIM"] > v["f-REGULAR"]) er["f-RUIM"] = "Deve ser menor ou igual ao fator Regular.";
  if (!er.faixaMin && !er.faixaMax && v.faixaMin >= v.faixaMax) er.faixaMax = "Deve ser maior que o início da faixa.";

  Object.keys(v).forEach((id) => erroEm(id, er[id]));
  const a = el("alerta");
  a.classList.toggle("visivel", Object.keys(er).length > 0);
  a.textContent = "Corrija os campos destacados para salvar.";
  if (Object.keys(er).length) return;

  const payload = {
    fator_estado_excelente: v["f-EXCELENTE"].toFixed(2),
    fator_estado_bom: v["f-BOM"].toFixed(2),
    fator_estado_regular: v["f-REGULAR"].toFixed(2),
    fator_estado_ruim: v["f-RUIM"].toFixed(2),
    km_esperado_por_ano: String(Math.round(v.kmAno)),
    perda_por_mil_km_excedente: String(Number((v.perda / 100).toFixed(4))),
    ajuste_maximo_gestor_percentual: (v.ajusteMax / 100).toFixed(2),
    validade_avaliacao_dias: String(Math.round(v.validade)),
    reserva_horas: String(Math.round(v.reserva)),
    maximo_propostas_pendentes: String(Math.round(v.maxProp)),
    faixa_sugestao_minima: (v.faixaMin / 100).toFixed(2),
    faixa_sugestao_maxima: (v.faixaMax / 100).toFixed(2)
  };

  const btn = el("form-par").querySelector('button[type="submit"]');
  if (btn) btn.disabled = true;

  try {
    const resp = await AutoVibeAPI.put("/parametros", { parametros: payload });
    aplicarListaDaApi(resp);
    gravarArmazenado(CHAVE_PARAMETROS, {
      fatores: { EXCELENTE: v["f-EXCELENTE"], BOM: v["f-BOM"], REGULAR: v["f-REGULAR"], RUIM: v["f-RUIM"] },
      limites: { EXCELENTE: v["l-EXCELENTE"], BOM: v["l-BOM"], REGULAR: v["l-REGULAR"] },
      kmAno: v.kmAno,
      perdaPorMilKm: v.perda,
      ajusteMax: v.ajusteMax,
      validadeDias: v.validade,
      reservaHoras: v.reserva,
      maxPropostas: v.maxProp,
      faixaMin: v.faixaMin,
      faixaMax: v.faixaMax,
      maxVeiculos: v.maxVeic,
      planoIntervalos: { oleo: v["i-oleo"], ar: v["i-ar"], correia: v["i-correia"] }
    });
    const ok = el("ok");
    ok.textContent = "Parâmetros globais salvos na API. Valem para as próximas avaliações, propostas e reservas (RN24).";
    ok.hidden = false;
    window.scrollTo({ top: 0, behavior: "smooth" });
  } catch (err) {
    a.textContent = err.message || "Erro ao salvar parâmetros na API.";
    a.classList.add("visivel");
  } finally {
    if (btn) btn.disabled = false;
  }
});

document.addEventListener("DOMContentLoaded", carregarParametrosDaApi);
