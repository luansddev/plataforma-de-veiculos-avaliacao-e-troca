/* AutoVibe | Cadastros-base: marcas e modelos */
let marcaSel = Object.keys(MODELOS_POR_MARCA).sort()[0] || null;
const erroEm = (id, msg) => { const c = document.querySelector(`[data-campo="${id}"]`); c.classList.toggle("erro", !!msg); c.querySelector(".msg-erro").textContent = msg || ""; };
const toast = (m) => { const t = el("toast"); t.textContent = m; t.hidden = false; clearTimeout(toast.t); toast.t = setTimeout(() => (t.hidden = true), 3500); };
const salvar = () => gravarArmazenado(CHAVE_MARCAS, MODELOS_POR_MARCA);
const emUso = (marca, modelo) => CATALOGO.some((c) => c.marca === marca && (!modelo || c.modelo === modelo)) || garagem().some((v) => v.marca === marca && (!modelo || v.modelo === modelo));
function desenhar() {
  const marcas = Object.keys(MODELOS_POR_MARCA).sort(); if (!marcas.includes(marcaSel)) marcaSel = marcas[0] || null;
  el("marcas").innerHTML = ""; el("modelos").innerHTML = "";
  marcas.forEach((m) => {
    const li = document.createElement("li"); li.className = m === marcaSel ? "ativo" : "";
    li.innerHTML = `<button type="button" class="sel"></button><span class="qtd">${MODELOS_POR_MARCA[m].length}</span><button type="button" class="link-acao link-perigo" aria-label="Excluir marca">Excluir</button>`;
    li.querySelector(".sel").textContent = m; li.querySelector(".sel").onclick = () => { marcaSel = m; desenhar(); };
    li.querySelector(".link-perigo").onclick = () => { if (emUso(m)) return toast("Esta marca tem veículos no catálogo ou em garagens e não pode ser excluída."); if (confirm(`Excluir a marca ${m} e seus modelos?`)) { delete MODELOS_POR_MARCA[m]; salvar(); desenhar(); } };
    el("marcas").appendChild(li);
  });
  el("tit-modelos").textContent = marcaSel ? `Modelos de ${marcaSel}` : "Modelos";
  (MODELOS_POR_MARCA[marcaSel] || []).forEach((mo) => {
    const li = document.createElement("li"); li.innerHTML = `<span class="nome"></span><button type="button" class="link-acao link-perigo">Excluir</button>`;
    li.querySelector(".nome").textContent = mo;
    li.querySelector("button").onclick = () => { if (emUso(marcaSel, mo)) return toast("Este modelo está em uso e não pode ser excluído."); if (confirm(`Excluir o modelo ${mo}?`)) { MODELOS_POR_MARCA[marcaSel] = MODELOS_POR_MARCA[marcaSel].filter((x) => x !== mo); salvar(); desenhar(); } };
    el("modelos").appendChild(li);
  });
  if (!marcas.length) el("modelos").innerHTML = `<li class="vazio-li">Cadastre uma marca para adicionar modelos.</li>`;
}
el("form-marca").addEventListener("submit", (e) => {
  e.preventDefault(); const n = el("nova-marca").value.trim();
  const dup = Object.keys(MODELOS_POR_MARCA).some((m) => m.toLowerCase() === n.toLowerCase());
  erroEm("marca", n.length < 2 ? "Informe o nome da marca." : dup ? "Esta marca já existe." : ""); if (n.length < 2 || dup) return;
  MODELOS_POR_MARCA[n] = []; marcaSel = n; salvar(); el("nova-marca").value = ""; desenhar();
});
el("form-modelo").addEventListener("submit", (e) => {
  e.preventDefault(); const n = el("novo-modelo").value.trim();
  const dup = marcaSel && MODELOS_POR_MARCA[marcaSel].some((m) => m.toLowerCase() === n.toLowerCase());
  erroEm("modelo", !marcaSel ? "Cadastre uma marca primeiro." : n.length < 2 ? "Informe o nome do modelo." : dup ? "Este modelo já existe nesta marca." : ""); if (!marcaSel || n.length < 2 || dup) return;
  MODELOS_POR_MARCA[marcaSel].push(n); MODELOS_POR_MARCA[marcaSel].sort(); salvar(); el("novo-modelo").value = ""; desenhar();
});
desenhar();
