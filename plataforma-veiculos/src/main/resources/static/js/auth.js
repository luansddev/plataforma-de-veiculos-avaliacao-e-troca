/* AutoVibe | Login e cadastro (simulação no navegador, sem back-end).
   Regras de validação seguem as telas; a autenticação real virá com o back-end (JWT). */

const EMAIL_VALIDO = /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/;
const CHAVE_USUARIOS = "autovibe.usuarios";

function marcarErro(nome, mensagem) {
  const campo = document.querySelector(`[data-campo="${nome}"]`);
  if (!campo) return;
  campo.classList.toggle("erro", Boolean(mensagem));
  const msg = campo.querySelector(".msg-erro");
  if (msg) msg.textContent = mensagem || "";
}
function limparErros(form) { form.querySelectorAll(".campo").forEach((c) => c.classList.remove("erro")); mostrarAlerta(""); }
function mostrarAlerta(texto) {
  const a = el("alerta");
  a.textContent = texto;
  a.classList.toggle("visivel", Boolean(texto));
}
const usuarios = () => { try { return JSON.parse(localStorage.getItem(CHAVE_USUARIOS)) || []; } catch (e) { return []; } };

function iniciarLogin() {
  const form = el("form-login");
  document.querySelectorAll(".ver-senha").forEach((b) => {
    b.innerHTML = icone("eye", "currentColor", 20);
    b.addEventListener("click", () => {
      const campo = el(b.dataset.alvo);
      const mostrar = campo.type === "password";
      campo.type = mostrar ? "text" : "password";
      b.setAttribute("aria-label", mostrar ? "Ocultar senha" : "Mostrar senha");
    });
  });
  el("esqueci").addEventListener("click", (e) => {
    e.preventDefault();
    mostrarAlerta("A recuperação de senha será enviada por e-mail quando o back-end estiver ligado.");
  });
  form.addEventListener("submit", (e) => {
    e.preventDefault();
    limparErros(form);
    const email = form.email.value.trim();
    const senha = form.senha.value;
    let ok = true;
    if (!EMAIL_VALIDO.test(email)) { marcarErro("email", "Informe um e-mail válido."); ok = false; }
    if (!senha) { marcarErro("senha", "Informe sua senha."); ok = false; }
    if (!ok) return;

    // Demonstração: e-mails com "gestor" entram como gestor; os demais como usuário.
    const cadastrado = usuarios().find((u) => u.email === email.toLowerCase());
    const gestor = /gestor/i.test(email);
    const nome = gestor ? "Gestor" : cadastrado ? cadastrado.nome : "Ana Souza";
    try { sessionStorage.setItem("autovibe.usuario", JSON.stringify({ nome, email, perfil: gestor ? "GESTOR" : "USUARIO" })); } catch (err) { /* ignora */ }
    const destino = parametro("destino");
    window.location.href = gestor ? "../gestor/painel.html" : destino === "avaliacao" ? "../usuario/avaliacao.html" : "../usuario/garagem.html";
  });
}

function iniciarCadastro() {
  const form = el("form-cadastro");
  form.addEventListener("submit", (e) => {
    e.preventDefault();
    limparErros(form);
    const nome = form.nome.value.trim();
    const email = form.email.value.trim().toLowerCase();
    const { senha, confirmar } = form;
    let ok = true;
    if (nome.length < 3) { marcarErro("nome", "Informe seu nome completo."); ok = false; }
    if (!EMAIL_VALIDO.test(email)) { marcarErro("email", "Informe um e-mail válido."); ok = false; }
    else if (usuarios().some((u) => u.email === email)) { marcarErro("email", "Este e-mail já está cadastrado."); ok = false; }
    if (senha.value.length < 8) { marcarErro("senha", "A senha precisa ter ao menos 8 caracteres."); ok = false; }
    if (confirmar.value !== senha.value) { marcarErro("confirmar", "As senhas não coincidem."); ok = false; }
    if (!ok) return;

    // Demonstração: guarda só nome e e-mail (nunca a senha) para simular o cadastro.
    const lista = usuarios();
    lista.push({ nome, email, perfil: "USUARIO" });
    try { localStorage.setItem(CHAVE_USUARIOS, JSON.stringify(lista)); } catch (err) { /* ignora */ }
    window.location.href = "../publico/login.html";
  });
}

document.addEventListener("DOMContentLoaded", () => {
  document.querySelectorAll(".ano").forEach((a) => (a.textContent = new Date().getFullYear()));
  if (el("form-login")) iniciarLogin();
  if (el("form-cadastro")) iniciarCadastro();
});
