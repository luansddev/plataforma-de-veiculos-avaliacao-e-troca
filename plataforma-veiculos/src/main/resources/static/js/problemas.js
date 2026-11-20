/* AutoVibe | Problemas e peças recomendadas (peças ordenadas por custo por 1.000 km) */
let id = montarSeletorVeiculo((n) => { id = n; filtro = "todos"; sel = null; desenhar(); });
let filtro = "todos", sel = null, editando = null;
const GRAV = { alta: ["perigo", "Gravidade alta"], media: ["aviso", "Gravidade média"], baixa: ["neutro", "Gravidade baixa"] };
function problemas() {
  const salvo = lerArmazenado(CHAVE_PROBLEMAS, {});
  return salvo[id] || extrasDoVeiculo(id).problemas;
}
function gravar(lista) { const s = lerArmazenado(CHAVE_PROBLEMAS, {}); s[id] = lista; gravarArmazenado(CHAVE_PROBLEMAS, s); }
function desenhar() {
  const todos = problemas();
  document.querySelectorAll("#abas .aba").forEach((b) => b.setAttribute("aria-selected", String(b.dataset.filtro === filtro)));
  const lista = todos.filter((p) => filtro === "todos" || p.status === filtro);
  if (!lista.some((p) => p.id === sel)) sel = lista.length ? lista[0].id : null;
  const cont = el("lista"); cont.innerHTML = "";
  if (!lista.length) cont.innerHTML = `<p class="nota-pagina">Nenhum problema nesta lista.</p>`;
  lista.forEach((p) => {
    const b = document.createElement("button");
    b.type = "button"; b.className = "problema-item" + (p.status === "RESOLVIDO" ? " resolvido" : ""); b.setAttribute("aria-pressed", String(p.id === sel));
    b.innerHTML = `<span class="nome"></span><span class="selos">${BADGE(...GRAV[p.gravidade])}${BADGE(p.status === "PENDENTE" ? "aviso" : "ok", p.status === "PENDENTE" ? "Pendente" : "Resolvido")}</span>`;
    b.querySelector(".nome").textContent = p.nome;
    b.onclick = () => { sel = p.id; desenhar(); };
    cont.appendChild(b);
  });
  detalhe(todos.find((p) => p.id === sel));
}
function detalhe(p) {
  const d = el("detalhe");
  if (!p) { d.innerHTML = `<p class="nota-pagina">Registre um problema para ver as peças recomendadas.</p>`; return; }
  const pecas = (p.pecas || []).map((x) => ({ ...x, custo: x.preco / x.vida * 1000 })).sort((a, b) => a.custo - b.custo);
  const melhor = pecas[0];
  d.innerHTML = `<div class="cab-int"><div><h2></h2><div class="selos">${BADGE(...GRAV[p.gravidade])}${BADGE(p.status === "PENDENTE" ? "aviso" : "ok", p.status === "PENDENTE" ? "Pendente" : "Resolvido")}</div></div>
    <div style="display:flex;gap:8px"><button class="btn btn-sm btn-contorno" id="alternar">${p.status === "PENDENTE" ? "Marcar como resolvido" : "Reabrir"}</button><button class="btn btn-sm btn-contorno" id="remover">Excluir</button></div></div>
    ${pecas.length ? `<h3 class="card-titulo" style="margin:18px 0 10px">Peças recomendadas, da mais econômica à mais cara por km</h3><div class="pecas">${pecas.map((x, i) => `<div class="peca ${i === 0 ? "melhor" : ""}"><span class="pos">${i + 1}</span><div style="flex:1"><div class="nome"></div>${i === 0 ? '<span class="tag">Melhor custo por km</span>' : ""}</div><div class="metricas"><div><small>Preço</small>${brl(x.preco)}</div><div><small>Duração</small>${km(x.vida)}</div><div><small>Por 1.000 km</small><span class="custo">${brlCent(x.custo)}</span></div></div></div>`).join("")}</div>
    <div class="faixa-custo"><span>Reparo estimado com a melhor peça: peça ${brl(melhor.preco)} + mão de obra ${brl(p.maoObra)}</span><b>${brl(melhor.preco + p.maoObra)}</b></div>` : `<p class="nota-pagina" style="margin-top:16px">Ainda não há peças cadastradas pelo gestor para este problema.</p>`}`;
  d.querySelector("h2").textContent = p.nome;
  d.querySelectorAll(".peca .nome").forEach((n, i) => (n.textContent = pecas[i].nome));
  el("alternar").onclick = () => { const l = problemas().map((q) => (q.id === p.id ? { ...q, status: q.status === "PENDENTE" ? "RESOLVIDO" : "PENDENTE" } : q)); gravar(l); desenhar(); };
  el("remover").onclick = () => { if (confirm("Excluir este problema?")) { gravar(problemas().filter((q) => q.id !== p.id)); desenhar(); } };
}
document.getElementById("abas").addEventListener("click", (e) => { const b = e.target.closest(".aba"); if (b) { filtro = b.dataset.filtro; desenhar(); } });
const dlg = el("dialogo");
el("novo").onclick = () => { el("p-nome").value = ""; document.querySelector('[data-campo="nome"]').classList.remove("erro"); dlg.showModal(); };
el("cancelar").onclick = () => dlg.close();
el("form-problema").addEventListener("submit", (e) => {
  e.preventDefault();
  const nome = el("p-nome").value.trim(), c = document.querySelector('[data-campo="nome"]');
  c.classList.toggle("erro", !nome); c.querySelector(".msg-erro").textContent = nome ? "" : "Descreva o problema.";
  if (!nome) return;
  const l = problemas(), novo = { id: Math.max(0, ...l.map((q) => q.id)) + 1, nome, gravidade: el("p-gravidade").value, status: "PENDENTE", maoObra: 0, pecas: [] };
  gravar([...l, novo]); sel = novo.id; filtro = "todos"; dlg.close(); desenhar();
});
desenhar();
