/* AutoVibe | Parâmetros do sistema (valores usados nos cálculos) */
const mapa = () => { const P = parametros(); return {
  "f-EXCELENTE": P.fatores.EXCELENTE, "f-BOM": P.fatores.BOM, "f-REGULAR": P.fatores.REGULAR, "f-RUIM": P.fatores.RUIM,
  "l-EXCELENTE": P.limites.EXCELENTE, "l-BOM": P.limites.BOM, "l-REGULAR": P.limites.REGULAR,
  kmAno: P.kmAno, perda: P.perdaPorMilKm, ajusteMax: P.ajusteMax, validade: P.validadeDias, reserva: P.reservaHoras, maxProp: P.maxPropostas,
  faixaMin: P.faixaMin, faixaMax: P.faixaMax, calib: P.calibragemDias, maxVeic: P.maxVeiculos,
  "i-oleo": P.planoIntervalos.oleo, "i-ar": P.planoIntervalos.ar, "i-correia": P.planoIntervalos.correia }; };
const erroEm = (id, msg) => { const c = document.querySelector(`[data-campo="${id}"]`); c.classList.toggle("erro", !!msg); c.querySelector(".msg-erro").textContent = msg || ""; };
function preencher(m) { Object.entries(m).forEach(([id, v]) => (el(id).value = v)); }
preencher(mapa());
el("restaurar").onclick = () => { if (!confirm("Restaurar todos os parâmetros para o padrão?")) return; try { localStorage.removeItem(CHAVE_PARAMETROS); } catch (e) { /* ignora */ } preencher(mapa()); const ok = el("ok"); ok.textContent = "Parâmetros restaurados para o padrão."; ok.hidden = false; };
el("form-par").addEventListener("submit", (e) => {
  e.preventDefault(); el("ok").hidden = true;
  const v = {}; Object.keys(mapa()).forEach((id) => (v[id] = Number(el(id).value)));
  const er = {}, pos = (id) => !(v[id] > 0);
  Object.keys(v).forEach((id) => { if (pos(id)) er[id] = "Informe um valor maior que zero."; });
  ["f-EXCELENTE", "f-BOM", "f-REGULAR", "f-RUIM"].forEach((id) => { if (!er[id] && v[id] > 1) er[id] = "O fator não pode passar de 1,00."; });
  if (!er["f-BOM"] && v["f-BOM"] > v["f-EXCELENTE"]) er["f-BOM"] = "Deve ser menor ou igual ao fator Excelente.";
  if (!er["f-REGULAR"] && v["f-REGULAR"] > v["f-BOM"]) er["f-REGULAR"] = "Deve ser menor ou igual ao fator Bom.";
  if (!er["f-RUIM"] && v["f-RUIM"] > v["f-REGULAR"]) er["f-RUIM"] = "Deve ser menor ou igual ao fator Regular.";
  ["l-EXCELENTE", "l-BOM", "l-REGULAR"].forEach((id) => { if (!er[id] && (v[id] > 15 || !Number.isInteger(v[id]))) er[id] = "Use um número inteiro de 1 a 15."; });
  if (!er["l-BOM"] && v["l-BOM"] >= v["l-EXCELENTE"]) er["l-BOM"] = "Deve ser menor que o limite de Excelente.";
  if (!er["l-REGULAR"] && v["l-REGULAR"] >= v["l-BOM"]) er["l-REGULAR"] = "Deve ser menor que o limite de Bom.";
  if (!er.perda && v.perda > 100) er.perda = "Use um percentual até 100.";
  if (!er.ajusteMax && v.ajusteMax > 100) er.ajusteMax = "Use um percentual até 100.";
  ["validade", "reserva", "maxProp", "calib", "maxVeic", "kmAno", "i-oleo", "i-ar", "i-correia"].forEach((id) => { if (!er[id] && !Number.isInteger(v[id])) er[id] = "Use um número inteiro."; });
  if (!er.faixaMin && !er.faixaMax && v.faixaMin >= v.faixaMax) er.faixaMax = "Deve ser maior que o início da faixa.";
  Object.keys(v).forEach((id) => erroEm(id, er[id]));
  const a = el("alerta"); a.classList.toggle("visivel", Object.keys(er).length > 0); a.textContent = "Corrija os campos destacados para salvar.";
  if (Object.keys(er).length) { document.querySelector(".campo.erro").scrollIntoView({ block: "center" }); return; }
  gravarArmazenado(CHAVE_PARAMETROS, { fatores: { EXCELENTE: v["f-EXCELENTE"], BOM: v["f-BOM"], REGULAR: v["f-REGULAR"], RUIM: v["f-RUIM"] }, limites: { EXCELENTE: v["l-EXCELENTE"], BOM: v["l-BOM"], REGULAR: v["l-REGULAR"] }, kmAno: v.kmAno, perdaPorMilKm: v.perda, ajusteMax: v.ajusteMax, validadeDias: v.validade, reservaHoras: v.reserva, maxPropostas: v.maxProp, faixaMin: v.faixaMin, faixaMax: v.faixaMax, calibragemDias: v.calib, maxVeiculos: v.maxVeic, planoIntervalos: { oleo: v["i-oleo"], ar: v["i-ar"], correia: v["i-correia"] } });
  const ok = el("ok"); ok.textContent = "Parâmetros salvos. Valem para as próximas avaliações, propostas e lembretes."; ok.hidden = false; window.scrollTo({ top: 0, behavior: "smooth" });
});
