/* AutoVibe | Login e cadastro integrados com a API REST (JWT).
   POST /auth/login e POST /auth/register em https://autovibe-veiculos.onrender.com/api */

const EMAIL_VALIDO = /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/;

function marcarErro(nome, mensagem) {
  const campo = document.querySelector(`[data-campo="${nome}"]`);
  if (!campo) return;
  campo.classList.toggle("erro", Boolean(mensagem));
  const input = campo.querySelector("input, select, textarea");
  if (input) {
    if (mensagem) input.setAttribute("aria-invalid", "true");
    else input.removeAttribute("aria-invalid");
  }
  const msg = campo.querySelector(".msg-erro");
  if (msg) msg.textContent = mensagem || "";
}

function limparErros(form) {
  form.querySelectorAll(".campo").forEach((c) => {
    c.classList.remove("erro");
    const input = c.querySelector("input, select, textarea");
    if (input) input.removeAttribute("aria-invalid");
    const msg = c.querySelector(".msg-erro");
    if (msg) msg.textContent = "";
  });
  mostrarAlerta("");
}

function mostrarAlerta(texto) {
  const a = el("alerta");
  if (!a) return;
  a.textContent = texto;
  a.classList.toggle("visivel", Boolean(texto));
}

function vincularLimpezaAoDigitar(form) {
  form.querySelectorAll(".campo input").forEach((input) => {
    input.addEventListener("input", () => {
      const campo = input.closest(".campo");
      if (campo && campo.dataset.campo) {
        marcarErro(campo.dataset.campo, "");
      }
      mostrarAlerta("");
    });
  });
}

function iniciarLogin() {
  const form = el("form-login");
  vincularLimpezaAoDigitar(form);

  if (parametro("cadastrado") === "1") {
    const emailPre = parametro("email");
    if (emailPre && form.email) form.email.value = emailPre;
  }

  document.querySelectorAll(".ver-senha").forEach((b) => {
    b.innerHTML = icone("eye", "currentColor", 20);
    b.setAttribute("aria-pressed", "false");
    b.addEventListener("click", () => {
      const campo = el(b.dataset.alvo);
      const mostrar = campo.type === "password";
      campo.type = mostrar ? "text" : "password";
      b.setAttribute("aria-pressed", String(mostrar));
      b.setAttribute("aria-label", mostrar ? "Ocultar senha" : "Mostrar senha");
    });
  });

  if (el("esqueci")) {
    el("esqueci").addEventListener("click", (e) => {
      e.preventDefault();
      mostrarAlerta("Para redefinir sua senha, entre em contato com o gestor da plataforma.");
    });
  }

  form.addEventListener("submit", async (e) => {
    e.preventDefault();
    limparErros(form);

    const email = form.email.value.trim();
    const senha = form.senha.value;
    let ok = true;

    if (!EMAIL_VALIDO.test(email)) {
      marcarErro("email", "Informe um e-mail válido.");
      ok = false;
    }
    if (!senha) {
      marcarErro("senha", "Informe sua senha.");
      ok = false;
    }
    if (!ok) {
      const primeiroInvalido = form.querySelector(".campo.erro input");
      if (primeiroInvalido) primeiroInvalido.focus();
      return;
    }

    const botao = form.querySelector('button[type="submit"]');
    const textoOriginal = botao ? botao.textContent : "Entrar";
    if (botao) {
      botao.disabled = true;
      botao.textContent = "Entrando...";
    }

    try {
      const resposta = await AutoVibeAPI.post("/auth/login", { email, senha }, { auth: false, redirectOn401: false });
      const token = resposta.token;
      const usuario = resposta.usuario || {
        id: resposta.id,
        nome: resposta.nome || email.split("@")[0],
        email: resposta.email || email.toLowerCase(),
        telefone: resposta.telefone || null,
        perfil: resposta.perfil || "USUARIO"
      };

      AutoVibeAPI.salvarSessao(token, usuario);

      const ehGestor = usuario.perfil === "GESTOR";
      const destino = parametro("destino");
      const veiculo = parametro("veiculo");

      if (ehGestor) {
        window.location.href = "../gestor/painel.html";
      } else if (destino === "avaliacao") {
        const qs = veiculo ? `?veiculo=${encodeURIComponent(veiculo)}` : "";
        window.location.href = `../usuario/nova-avaliacao.html${qs}`;
      } else {
        window.location.href = "../usuario/garagem.html";
      }
    } catch (erro) {
      mostrarAlerta(erro.message || "E-mail ou senha inválidos.");
      if (botao) {
        botao.disabled = false;
        botao.textContent = textoOriginal;
      }
    }
  });
}

function iniciarCadastro() {
  const form = el("form-cadastro");
  vincularLimpezaAoDigitar(form);

  form.addEventListener("submit", async (e) => {
    e.preventDefault();
    limparErros(form);

    const nome = form.nome.value.trim();
    const email = form.email.value.trim().toLowerCase();
    const telefone = form.telefone ? form.telefone.value.trim() : null;
    const { senha, confirmar } = form;
    let ok = true;

    if (nome.length < 3) {
      marcarErro("nome", "Informe seu nome completo.");
      ok = false;
    }
    if (!EMAIL_VALIDO.test(email)) {
      marcarErro("email", "Informe um e-mail válido.");
      ok = false;
    }
    if (senha.value.length < 8) {
      marcarErro("senha", "A senha precisa ter ao menos 8 caracteres.");
      ok = false;
    }
    if (confirmar && confirmar.value !== senha.value) {
      marcarErro("confirmar", "As senhas não coincidem.");
      ok = false;
    }
    if (!ok) {
      const primeiroInvalido = form.querySelector(".campo.erro input");
      if (primeiroInvalido) primeiroInvalido.focus();
      return;
    }

    const botao = form.querySelector('button[type="submit"]');
    const textoOriginal = botao ? botao.textContent : "Criar conta";
    if (botao) {
      botao.disabled = true;
      botao.textContent = "Criando conta...";
    }

    try {
      await AutoVibeAPI.post(
        "/auth/register",
        { nome, email, senha: senha.value, telefone: telefone || null },
        { auth: false, redirectOn401: false }
      );
      window.location.href = `../publico/login.html?cadastrado=1&email=${encodeURIComponent(email)}`;
    } catch (erro) {
      if (erro.codigo === "RN01" || erro.status === 409) {
        marcarErro("email", erro.message || "Este e-mail já está cadastrado.");
      } else if (Array.isArray(erro.detalhes) && erro.detalhes.length > 0) {
        erro.detalhes.forEach((d) => {
          if (d.campo) marcarErro(d.campo, d.mensagem);
        });
        mostrarAlerta(erro.message);
      } else {
        mostrarAlerta(erro.message || "Não foi possível concluir o cadastro.");
      }
      if (botao) {
        botao.disabled = false;
        botao.textContent = textoOriginal;
      }
    }
  });
}

document.addEventListener("DOMContentLoaded", () => {
  document.querySelectorAll(".ano").forEach((a) => (a.textContent = new Date().getFullYear()));
  if (el("form-login")) iniciarLogin();
  if (el("form-cadastro")) iniciarCadastro();
});
