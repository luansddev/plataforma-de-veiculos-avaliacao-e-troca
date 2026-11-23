/* AutoVibe | Usuários (demonstração) */
const eu = (() => { try { return (JSON.parse(sessionStorage.getItem("autovibe.usuario")) || {}).email; } catch (e) { return null; } })();
const toast = (m) => { const t = el("toast"); t.textContent = m; t.hidden = false; clearTimeout(toast.t); toast.t = setTimeout(() => (t.hidden = true), 3500); };
function desenhar() {
  const q = el("busca").value.trim().toLowerCase(), pf = el("f-perfil").value, todos = usuariosLista();
  const lista = todos.filter((u) => (!pf || u.perfil === pf) && `${u.nome} ${u.email}`.toLowerCase().includes(q));
  el("contagem").textContent = `${lista.length} de ${todos.length} contas`; el("vazio").hidden = lista.length > 0;
  const tb = el("tabela"); tb.innerHTML = "";
  lista.forEach((u) => {
    const proprio = u.email === eu, tr = document.createElement("tr");
    tr.innerHTML = `<td><b style="font-weight:600"></b></td><td class="sub-linha"></td><td>${BADGE(u.perfil === "GESTOR" ? "info" : "neutro", u.perfil === "GESTOR" ? "Gestor" : "Usuário")}</td><td>${BADGE(u.ativo === false ? "perigo" : "ok", u.ativo === false ? "Inativo" : "Ativo")}</td><td class="sub-linha">${dataBR(u.cadastro)}</td><td class="acao">${proprio ? '<span class="sub-linha">Sua conta</span>' : `<button class="link-acao" type="button" data-perfil>${u.perfil === "GESTOR" ? "Tornar usuário" : "Tornar gestor"}</button> <button class="link-acao ${u.ativo === false ? "" : "link-perigo"}" type="button" data-ativo>${u.ativo === false ? "Reativar" : "Inativar"}</button>`}</td>`;
    tr.querySelector("b").textContent = u.nome; tr.children[1].textContent = u.email;
    const p = tr.querySelector("[data-perfil]"), a = tr.querySelector("[data-ativo]");
    if (p) p.onclick = () => { if (confirm(u.perfil === "GESTOR" ? `Remover o perfil de gestor de ${u.nome}?` : `Conceder o perfil de gestor a ${u.nome}?`)) { alterarUsuario(u.email, { perfil: u.perfil === "GESTOR" ? "USUARIO" : "GESTOR" }); toast("Perfil atualizado."); desenhar(); } };
    if (a) a.onclick = () => { alterarUsuario(u.email, { ativo: u.ativo === false }); toast(u.ativo === false ? "Conta reativada." : "Conta inativada."); desenhar(); };
    tb.appendChild(tr);
  });
}
el("busca").addEventListener("input", desenhar); el("f-perfil").addEventListener("change", desenhar);
desenhar();
