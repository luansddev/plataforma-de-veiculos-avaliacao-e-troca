/* AutoVibe | Perfil e senha (demonstração: a senha não é guardada) */
const CHAVE_US = "autovibe.usuarios";
let sessao = (() => { try { return JSON.parse(sessionStorage.getItem("autovibe.usuario")) || { nome: "Ana Souza", email: "ana.souza@exemplo.com", perfil: "USUARIO" }; } catch (e) { return { nome: "Ana Souza", email: "ana.souza@exemplo.com", perfil: "USUARIO" }; } })();
if (!sessao.email) sessao.email = "ana.souza@exemplo.com";
const EMAIL_OK = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const iniciaisDe = (n) => n.split(" ").filter(Boolean).slice(0, 2).map((p) => p[0].toUpperCase()).join("");
function erroEm(id, msg) { const c = document.querySelector(`[data-campo="${id}"]`); c.classList.toggle("erro", !!msg); c.querySelector(".msg-erro").textContent = msg || ""; }
function lateral() { el("avatar").textContent = iniciaisDe(sessao.nome); el("p-nome-lat").textContent = sessao.nome; el("p-email-lat").textContent = sessao.email; el("p-perfil").innerHTML = BADGE("neutro", sessao.perfil === "GESTOR" ? "Gestor" : "Usuário"); }
el("nome").value = sessao.nome; el("email").value = sessao.email; lateral();
el("form-dados").addEventListener("submit", (e) => {
  e.preventDefault();
  const nome = el("nome").value.trim(), email = el("email").value.trim().toLowerCase();
  const lista = lerArmazenado(CHAVE_US, []);
  erroEm("nome", nome.length >= 3 ? "" : "Informe seu nome completo.");
  erroEm("email", !EMAIL_OK.test(email) ? "Informe um e-mail válido." : lista.some((u) => u.email === email && u.email !== sessao.email) ? "Este e-mail já está cadastrado." : "");
  if (nome.length < 3 || !EMAIL_OK.test(email) || lista.some((u) => u.email === email && u.email !== sessao.email)) return;
  const i = lista.findIndex((u) => u.email === sessao.email);
  if (i >= 0) { lista[i].nome = nome; lista[i].email = email; gravarArmazenado(CHAVE_US, lista); }
  sessao = { ...sessao, nome, email };
  try { sessionStorage.setItem("autovibe.usuario", JSON.stringify(sessao)); } catch (err) { /* ignora */ }
  lateral(); const ok = el("ok-dados"); ok.textContent = "Dados atualizados."; ok.hidden = false;
});
el("form-senha").addEventListener("submit", (e) => {
  e.preventDefault();
  const at = el("atual").value, nv = el("nova").value, cf = el("confirmar").value;
  erroEm("atual", at ? "" : "Informe a senha atual.");
  erroEm("nova", nv.length < 8 ? "A senha precisa ter ao menos 8 caracteres." : nv === at ? "A nova senha deve ser diferente da atual." : "");
  erroEm("confirmar", cf === nv ? "" : "As senhas não coincidem.");
  if (!at || nv.length < 8 || nv === at || cf !== nv) return;
  e.target.reset(); const ok = el("ok-senha"); ok.textContent = "Senha alterada (simulação)."; ok.hidden = false;
});
