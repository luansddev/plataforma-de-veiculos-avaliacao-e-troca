/* AutoVibe | Gestão de usuários integrada com:
   - GET /gestor/usuarios
   - PATCH /gestor/usuarios/:id (desativar/reativar RN04 e alterar perfil RN02) */

let todosUsuarios = [];

const toast = (m, erro = false) => {
  const t = el("toast");
  if (!t) return;
  t.textContent = m;
  t.className = erro ? "alerta-form visivel toast" : "alerta-sucesso toast";
  t.hidden = false;
  clearTimeout(toast.t);
  toast.t = setTimeout(() => (t.hidden = true), 3500);
};

async function carregarUsuarios() {
  try {
    const resp = await AutoVibeAPI.get("/gestor/usuarios");
    todosUsuarios = Array.isArray(resp) ? resp : [];
    desenhar();
  } catch (e) {
    el("contagem").textContent = e.message || "Erro ao carregar usuários.";
  }
}

function desenhar() {
  const sessao = AutoVibeAPI.obterUsuarioSessao() || {};
  const euEmail = (sessao.email || "").toLowerCase();
  const q = el("busca").value.trim().toLowerCase();
  const pf = el("f-perfil").value;

  const lista = todosUsuarios.filter(
    (u) => (!pf || u.perfil === pf) && `${u.nome} ${u.email}`.toLowerCase().includes(q)
  );
  el("contagem").textContent = `${lista.length} de ${todosUsuarios.length} contas`;
  el("vazio").hidden = lista.length > 0;

  const tb = el("tabela");
  tb.replaceChildren();

  lista.forEach((u) => {
    const proprio = (u.email || "").toLowerCase() === euEmail;
    const tr = document.createElement("tr");
    tr.innerHTML = `
      <td><b style="font-weight:600"></b></td>
      <td class="sub-linha"></td>
      <td>${BADGE(u.perfil === "GESTOR" ? "info" : "neutro", u.perfil === "GESTOR" ? "Gestor" : "Usuário")}</td>
      <td>${BADGE(u.ativo === false ? "perigo" : "ok", u.ativo === false ? "Inativo" : "Ativo")}</td>
      <td class="sub-linha">${u.criadoEm ? dataBR(u.criadoEm) : "—"}</td>
      <td class="acao">${proprio ? '<span class="sub-linha">Sua conta</span>' : `<button class="link-acao" type="button" data-perfil>${u.perfil === "GESTOR" ? "Tornar usuário" : "Tornar gestor"}</button> <button class="link-acao ${u.ativo === false ? "" : "link-perigo"}" type="button" data-ativo>${u.ativo === false ? "Reativar" : "Inativar"}</button>`}</td>`;

    tr.querySelector("b").textContent = u.nome;
    tr.children[1].textContent = u.email;

    const btnPerfil = tr.querySelector("[data-perfil]");
    const btnAtivo = tr.querySelector("[data-ativo]");

    if (btnPerfil) {
      btnPerfil.onclick = async () => {
        const novoPerfil = u.perfil === "GESTOR" ? "USUARIO" : "GESTOR";
        const msgConfirm = u.perfil === "GESTOR"
          ? `Remover o perfil de gestor de ${u.nome}?`
          : `Conceder o perfil de gestor a ${u.nome}?`;
        if (!confirm(msgConfirm)) return;
        try {
          await AutoVibeAPI.patch(`/gestor/usuarios/${u.id}`, { perfil: novoPerfil });
          toast("Perfil atualizado com sucesso.");
          await carregarUsuarios();
        } catch (err) {
          toast(err.message || "Erro ao atualizar perfil.", true);
        }
      };
    }

    if (btnAtivo) {
      btnAtivo.onclick = async () => {
        const novoAtivo = u.ativo === false;
        try {
          await AutoVibeAPI.patch(`/gestor/usuarios/${u.id}`, { ativo: novoAtivo });
          toast(novoAtivo ? "Conta reativada." : "Conta inativada (exclusão lógica RN04).");
          await carregarUsuarios();
        } catch (err) {
          toast(err.message || "Erro ao alterar status da conta.", true);
        }
      };
    }

    tb.appendChild(tr);
  });
}

el("busca").addEventListener("input", desenhar);
el("f-perfil").addEventListener("change", desenhar);

document.addEventListener("DOMContentLoaded", carregarUsuarios);
