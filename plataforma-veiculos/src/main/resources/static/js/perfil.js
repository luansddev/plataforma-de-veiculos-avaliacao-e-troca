/* AutoVibe | Perfil e senha conectados à API REST:
   - GET /auth/me
   - PATCH /me (nome, telefone)
   - PATCH /me/senha (senhaAtual, novaSenha) */

let sessao = (window.AutoVibeAPI && AutoVibeAPI.obterUsuarioSessao())
  || { nome: "Usuário", email: "", telefone: "", perfil: "USUARIO" };

const iniciaisDe = (n) => (n || "US").split(" ").filter(Boolean).slice(0, 2).map((p) => p[0].toUpperCase()).join("") || "US";

function erroEm(id, msg) {
  const c = document.querySelector(`[data-campo="${id}"]`);
  if (!c) return;
  c.classList.toggle("erro", !!msg);
  const input = c.querySelector("input");
  if (input) {
    if (msg) input.setAttribute("aria-invalid", "true");
    else input.removeAttribute("aria-invalid");
  }
  const span = c.querySelector(".msg-erro");
  if (span) span.textContent = msg || "";
}

function mostrarAlertaForm(id, texto) {
  const a = el(id);
  if (!a) return;
  a.textContent = texto || "";
  a.classList.toggle("visivel", Boolean(texto));
}

function atualizarLateralEFormulario(u) {
  if (!u) return;
  sessao = { ...sessao, ...u };
  if (el("avatar")) el("avatar").textContent = iniciaisDe(sessao.nome);
  if (el("p-nome-lat")) el("p-nome-lat").textContent = sessao.nome || "";
  if (el("p-email-lat")) el("p-email-lat").textContent = sessao.email || "";
  if (el("p-perfil")) el("p-perfil").innerHTML = BADGE("neutro", sessao.perfil === "GESTOR" ? "Gestor" : "Usuário");
  if (el("nome")) el("nome").value = sessao.nome || "";
  if (el("email")) el("email").value = sessao.email || "";
  if (el("telefone")) el("telefone").value = sessao.telefone || "";
}

async function carregarPerfilDaApi() {
  atualizarLateralEFormulario(sessao);
  if (!window.AutoVibeAPI || !AutoVibeAPI.obterToken()) return;
  try {
    const me = await AutoVibeAPI.get("/auth/me");
    if (me && me.id) {
      AutoVibeAPI.salvarSessao(AutoVibeAPI.obterToken(), me);
      atualizarLateralEFormulario(me);
    }
  } catch (erro) {
    mostrarAlertaForm("alerta-dados", erro.message);
  }
}

document.addEventListener("DOMContentLoaded", () => {
  carregarPerfilDaApi();

  window.addEventListener("autovibe:sessao", (e) => {
    if (e.detail) atualizarLateralEFormulario(e.detail);
  });

  const formDados = el("form-dados");
  if (formDados) {
    formDados.addEventListener("submit", async (e) => {
      e.preventDefault();
      erroEm("nome", "");
      mostrarAlertaForm("alerta-dados", "");
      if (el("ok-dados")) el("ok-dados").hidden = true;

      const nome = el("nome").value.trim();
      const telefone = el("telefone") ? el("telefone").value.trim() : (sessao.telefone || null);

      if (nome.length < 3) {
        erroEm("nome", "Informe seu nome completo.");
        el("nome").focus();
        return;
      }

      const btn = formDados.querySelector('button[type="submit"]');
      const txtOrig = btn ? btn.textContent : "Salvar dados";
      if (btn) { btn.disabled = true; btn.textContent = "Salvando..."; }

      try {
        const atualizado = await AutoVibeAPI.patch("/me", {
          nome,
          telefone: telefone || null
        });
        AutoVibeAPI.salvarSessao(AutoVibeAPI.obterToken(), atualizado);
        atualizarLateralEFormulario(atualizado);
        document.querySelectorAll("[data-usuario-nome]").forEach((n) => (n.textContent = atualizado.nome));
        document.querySelectorAll("[data-usuario-avatar]").forEach((a) => (a.textContent = iniciaisDe(atualizado.nome)));

        const ok = el("ok-dados");
        if (ok) {
          ok.textContent = "Dados atualizados com sucesso.";
          ok.hidden = false;
        }
      } catch (erro) {
        mostrarAlertaForm("alerta-dados", erro.message || "Não foi possível atualizar os dados.");
      } finally {
        if (btn) { btn.disabled = false; btn.textContent = txtOrig; }
      }
    });
  }

  const formSenha = el("form-senha");
  if (formSenha) {
    formSenha.addEventListener("submit", async (e) => {
      e.preventDefault();
      erroEm("atual", "");
      erroEm("nova", "");
      erroEm("confirmar", "");
      mostrarAlertaForm("alerta-senha", "");
      if (el("ok-senha")) el("ok-senha").hidden = true;

      const at = el("atual").value;
      const nv = el("nova").value;
      const cf = el("confirmar").value;

      let valido = true;
      if (!at) { erroEm("atual", "Informe a senha atual."); valido = false; }
      if (nv.length < 8) { erroEm("nova", "A senha precisa ter ao menos 8 caracteres."); valido = false; }
      else if (nv === at) { erroEm("nova", "A nova senha deve ser diferente da atual."); valido = false; }
      if (cf !== nv) { erroEm("confirmar", "As senhas não coincidem."); valido = false; }
      if (!valido) return;

      const btn = formSenha.querySelector('button[type="submit"]');
      const txtOrig = btn ? btn.textContent : "Alterar senha";
      if (btn) { btn.disabled = true; btn.textContent = "Alterando..."; }

      try {
        await AutoVibeAPI.patch("/me/senha", {
          senhaAtual: at,
          novaSenha: nv
        }, { redirectOn401: false });
        formSenha.reset();
        const ok = el("ok-senha");
        if (ok) {
          ok.textContent = "Senha alterada com sucesso.";
          ok.hidden = false;
        }
      } catch (erro) {
        if (erro.status === 400 || erro.status === 401 || erro.codigo === "RN01") {
          erroEm("atual", erro.message || "A senha atual informada está incorreta.");
        } else {
          mostrarAlertaForm("alerta-senha", erro.message || "Não foi possível alterar a senha.");
        }
      } finally {
        if (btn) { btn.disabled = false; btn.textContent = txtOrig; }
      }
    });
  }
});
