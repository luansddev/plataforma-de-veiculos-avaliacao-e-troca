/* AutoVibe | Catálogo de veículos (CRUD do gestor) */
let editando = null;
const dlg = el("dialogo");
const erroEm = (id, msg) => { const c = document.querySelector(`[data-campo="${id}"]`); c.classList.toggle("erro", !!msg); c.querySelector(".msg-erro").textContent = msg || ""; };
const opc = (s, l, vazio) => { s.innerHTML = (vazio ? `<option value="">${vazio}</option>` : "") + l.map((x) => `<option>${x}</option>`).join(""); };
opc(el("c-marca"), Object.keys(MODELOS_POR_MARCA).sort(), "Selecione"); opc(el("c-comb"), COMBUSTIVEIS); opc(el("c-cambio"), CAMBIOS);
el("c-marca").addEventListener("change", () => opc(el("c-modelo"), MODELOS_POR_MARCA[el("c-marca").value] || [], "Selecione"));
const envioFotos = montarEnvioFotos(el("fotos-envio"), []);
function desenhar() {
  const q = el("busca").value.trim().toLowerCase(), st = el("f-status").value;
  const lista = CATALOGO.filter((c) => (!st || c.status === st) && `${c.marca} ${c.modelo}`.toLowerCase().includes(q));
  el("contagem").textContent = `${lista.length} de ${CATALOGO.length} veículos`;
  el("vazio").hidden = lista.length > 0;
  const tb = el("tabela"); tb.innerHTML = "";
  lista.forEach((c) => {
    const [t, x] = rotuloStatusCat[c.status], tr = document.createElement("tr");
    tr.innerHTML = `<td><b style="font-weight:600"></b><br><span class="sub-linha"></span></td><td>${c.cor}</td><td>${km(c.km)}</td><td><b style="font-weight:600">${brl(c.preco)}</b></td><td>${BADGE(t, x)}</td><td class="acao"><button class="link-acao" type="button" data-ed>Editar</button> <button class="link-acao link-perigo" type="button" data-ex>Excluir</button></td>`;
    tr.querySelector("b").textContent = `${c.marca} ${c.modelo}`; tr.querySelector("span").textContent = `${c.anoFabricacao}/${c.anoModelo} · ${c.combustivel} · ${c.cambio}` + (fotosEnviadas(c.id).length ? ` · ${fotosEnviadas(c.id).length} foto(s)` : "");
    comMiniFoto(tr.children[0], "cat", c.id, `${c.marca} ${c.modelo}`);
    tr.querySelector("[data-ed]").onclick = () => abrir(c); tr.querySelector("[data-ex]").onclick = () => excluir(c);
    tb.appendChild(tr);
  });
}
function abrir(c) {
  editando = c || null; el("form-dialogo").querySelector("h2").textContent = c ? "Editar veículo" : "Cadastrar veículo";
  document.querySelectorAll("#form-dialogo .campo").forEach((x) => x.classList.remove("erro")); el("alerta-dialogo").classList.remove("visivel");
  el("c-marca").value = c ? c.marca : ""; opc(el("c-modelo"), MODELOS_POR_MARCA[el("c-marca").value] || [], "Selecione"); el("c-modelo").value = c ? c.modelo : "";
  el("c-cor").value = c ? c.cor : ""; el("c-fab").value = c ? c.anoFabricacao : ""; el("c-ano").value = c ? c.anoModelo : ""; el("c-km").value = c ? c.km : "";
  el("c-comb").value = c ? c.combustivel : COMBUSTIVEIS[0]; el("c-cambio").value = c ? c.cambio : CAMBIOS[0]; el("c-preco").value = c ? c.preco : ""; el("c-status").value = c ? c.status : "DISPONIVEL";
  envioFotos.definir(c ? fotosEnviadas(c.id) : []);
  dlg.showModal();
}
function excluir(c) {
  if (propostas().some((p) => p.carroId === c.id && p.status === "PENDENTE")) { alert("Este veículo tem propostas pendentes. Recuse ou conclua as propostas antes de excluir."); return; }
  if (!confirm(`Excluir ${c.marca} ${c.modelo} do catálogo?`)) return;
  CATALOGO.splice(CATALOGO.indexOf(c), 1); gravarCatalogo(); gravarFotosEnviadas(c.id, []); desenhar();
}
el("novo").onclick = () => abrir(null); el("cancelar").onclick = () => dlg.close();
el("form-dialogo").addEventListener("submit", (e) => {
  e.preventDefault();
  const v = { marca: el("c-marca").value, modelo: el("c-modelo").value, cor: el("c-cor").value.trim(), anoFabricacao: Number(el("c-fab").value), anoModelo: Number(el("c-ano").value), km: Number(el("c-km").value), combustivel: el("c-comb").value, cambio: el("c-cambio").value, preco: Number(el("c-preco").value), status: el("c-status").value };
  const er = {};
  if (!v.marca) er["c-marca"] = "Selecione a marca."; if (!v.modelo) er["c-modelo"] = "Selecione o modelo."; if (!v.cor) er["c-cor"] = "Informe a cor.";
  if (!v.anoFabricacao || v.anoFabricacao < 1950) er["c-fab"] = "Informe o ano de fabricação.";
  if (!v.anoModelo) er["c-ano"] = "Informe o ano do modelo."; else if (v.anoModelo > 2027) er["c-ano"] = "O ano do modelo não pode passar de 2027."; else if (v.anoModelo < v.anoFabricacao) er["c-ano"] = "Não pode ser anterior à fabricação.";
  if (el("c-km").value === "" || v.km < 0) er["c-km"] = "Informe uma quilometragem válida."; if (!(v.preco > 0)) er["c-preco"] = "Informe o preço.";
  ["c-marca", "c-modelo", "c-cor", "c-fab", "c-ano", "c-km", "c-preco"].forEach((id) => erroEm(id, er[id]));
  const a = el("alerta-dialogo"); a.classList.toggle("visivel", Object.keys(er).length > 0); a.textContent = "Corrija os campos destacados.";
  if (Object.keys(er).length) return;
  if (editando) Object.assign(editando, v); else CATALOGO.push({ id: Math.max(0, ...CATALOGO.map((c) => c.id)) + 1, ...v });
  const alvo = editando || CATALOGO[CATALOGO.length - 1];
  if (v.status !== "RESERVADO") { const r = lerArmazenado(CHAVE_RESERVAS, {}); if (r[alvo.id]) { delete r[alvo.id]; gravarArmazenado(CHAVE_RESERVAS, r); } }
  gravarCatalogo();
  if (!gravarFotosEnviadas(alvo.id, envioFotos.obter())) { envioFotos.erro("O navegador não tem espaço para guardar tantas fotos. Remova algumas e salve de novo."); return; }
  dlg.close(); desenhar();
});
el("busca").addEventListener("input", desenhar); el("f-status").addEventListener("change", desenhar);
desenhar();
