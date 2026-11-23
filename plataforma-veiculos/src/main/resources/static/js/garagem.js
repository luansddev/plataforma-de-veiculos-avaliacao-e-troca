/* AutoVibe | Minha garagem */
function alertasDoVeiculo(v) {
  if (v.status === "TROCADO") return [];
  const out = [];
  const ex = extrasDoVeiculo(v.id);
  const itens = PLANO_MANUTENCAO.map((i) => statusRevisao(i, ex.revisoes.ultimos[i.id], v.km));
  if (itens.some((s) => s.ordem === "atrasada")) out.push(["perigo", "Revisão atrasada"]);
  else if (itens.some((s) => s.ordem === "proxima")) out.push(["aviso", "Revisão próxima"]);
  if (v.ultimaCalibragem) {
    const d = diasDesde(v.ultimaCalibragem);
    if (d >= parametros().calibragemDias) out.push(["aviso", `Calibrar: ${d} dias`]);
  }
  return out.length ? out : (v.alertas || []);
}
let filtro = "todos";
function desenhar() {
  const todos = garagem();
  const cont = { todos: todos.length, ATIVO: todos.filter((v) => v.status === "ATIVO").length, TROCADO: todos.filter((v) => v.status === "TROCADO").length };
  document.querySelectorAll("#abas .aba").forEach((b) => {
    const f = b.dataset.filtro, nome = { todos: "Todos", ATIVO: "Ativos", TROCADO: "Trocados" }[f];
    b.innerHTML = `${nome} <span class="contagem">${cont[f]}</span>`;
    b.setAttribute("aria-selected", String(f === filtro));
  });
  const lista = todos.filter((v) => filtro === "todos" || v.status === filtro);
  const grade = el("grade");
  grade.innerHTML = "";
  if (!lista.length) { grade.innerHTML = `<p class="nota-pagina">Nenhum veículo nesta lista.</p>`; return; }
  lista.forEach((v) => {
    const trocado = v.status === "TROCADO";
    const c = document.createElement("article");
    c.className = "card g-card" + (trocado ? " trocado" : "");
    c.innerHTML = `<div class="g-foto">${SVG_CARRO(120, 2.2, trocado ? "#A3A9B3" : "#C9A24B")}${BADGE(trocado ? "neutro" : "ok", trocado ? "Trocado" : "Ativo")}</div>
      <div class="g-corpo"><span class="g-nome"></span><span class="g-meta"></span><span class="g-placa"></span>
      <div class="g-alertas">${alertasDoVeiculo(v).map(([t, x]) => BADGE(t, x)).join("")}</div>
      <div class="g-acoes"><a class="btn btn-sm btn-primario" href="../usuario/veiculo.html?id=${v.id}">Ver detalhes</a>${trocado ? "" : `<a class="btn btn-sm btn-contorno" href="../usuario/editar-veiculo.html?id=${v.id}">Editar</a>`}</div></div>`;
    c.querySelector(".g-nome").textContent = `${v.marca} ${v.modelo}`;
    c.querySelector(".g-meta").textContent = `${v.anoModelo} · ${km(v.km)} · ${v.combustivel} · ${v.cambio}`;
    c.querySelector(".g-placa").innerHTML = PLACA_HTML(v.placa);
    grade.appendChild(c);
  });
}
document.getElementById("abas").addEventListener("click", (e) => {
  const b = e.target.closest(".aba"); if (!b) return;
  filtro = b.dataset.filtro; desenhar();
});
desenhar();
