/* AutoVibe | Regras de negócio da demonstração (avaliação, sugestões, propostas e reservas).
   V = min(FIPE, max(0, FIPE x fator do estado x fator de km - reparos pendentes)).
   Quando houver back-end, esta lógica passa para o servidor. */

const CHAVE_AVALIACOES = "autovibe.avaliacoes", CHAVE_PROPOSTAS = "autovibe.propostas";
const FIPE_EXEMPLO = { 1: 60000, 2: 32000, 3: 52000 };   /* valores de exemplo, por veículo da garagem */
const GRUPOS_CHECK = [
  { nome: "Lataria e pintura", dica: "Amassados, riscos, ferrugem e retoques de pintura." },
  { nome: "Pneus e rodas", dica: "Desgaste dos pneus, alinhamento e estado das rodas." },
  { nome: "Motor e câmbio", dica: "Ruídos, vazamentos, fumaça e troca de marchas." },
  { nome: "Interior", dica: "Bancos, painel, acabamentos e funcionamento dos itens." },
  { nome: "Documentação", dica: "Licenciamento em dia, sem multas ou pendências." }
];
const NOTAS_CHECK = ["Ruim", "Regular", "Bom", "Ótimo"];
const NOME_CLASSE = { EXCELENTE: "Excelente", BOM: "Bom", REGULAR: "Regular", RUIM: "Ruim" };
const USUARIO_ATUAL = (() => { try { return JSON.parse(sessionStorage.getItem("autovibe.usuario")) || { nome: "Ana Souza" }; } catch (e) { return { nome: "Ana Souza" }; } })();

function classeDe(pontos) {
  const l = parametros().limites;
  return pontos >= l.EXCELENTE ? "EXCELENTE" : pontos >= l.BOM ? "BOM" : pontos >= l.REGULAR ? "REGULAR" : "RUIM";
}
function reparosPendentes(veiculoId) {
  const lista = lerArmazenado(CHAVE_PROBLEMAS, {})[veiculoId] || extrasDoVeiculo(veiculoId).problemas;
  return lista.filter((p) => p.status === "PENDENTE").reduce((t, p) => {
    const pecas = (p.pecas || []).map((x) => ({ ...x, c: x.preco / x.vida })).sort((a, b) => a.c - b.c);
    return t + (pecas.length ? pecas[0].preco : 0) + (p.maoObra || 0);
  }, 0);
}
function calcularAvaliacao(veiculo, checklist, fipe) {
  const P = parametros();
  const pontos = checklist.reduce((a, b) => a + b, 0), classe = classeDe(pontos), fe = P.fatores[classe];
  const idade = Math.max(0, new Date().getFullYear() - veiculo.anoModelo), esperado = idade * P.kmAno;
  const excesso = Math.max(0, veiculo.km - esperado), fk = Math.max(0, 1 - (excesso / 1000) * (P.perdaPorMilKm / 100));
  const reparos = reparosPendentes(veiculo.id);
  const aposEstado = Math.round(fipe * fe), aposKm = Math.round(aposEstado * fk);
  const valor = Math.min(fipe, Math.max(0, aposKm - reparos));
  return { checklist, pontos, classe, fe, idade, esperado, excesso, fk, reparos, fipe, aposEstado, aposKm, valor, kmInformado: veiculo.km };
}

/* ---------- Avaliações ---------- */
function avaliacoes() {
  let l = lerArmazenado(CHAVE_AVALIACOES, null);
  if (l) return l;
  const polo = garagem().find((v) => v.id === 1);
  const base = (id, dono, usuario, desc, dias, valor, extra = {}) => ({ id, dono, usuario, descricao: desc, criada: somarDias(hojeISO(), -dias), valor, ajuste: null, ...extra });
  l = [
    base(1, "eu", "Ana Souza", "Volkswagen Polo 1.0 TSI · 2020", 3, 51070, polo ? { veiculoId: 1, ...calcularAvaliacao(polo, [2, 2, 3, 3, 1], 60000) } : {}),
    base(2, "outro", "Carlos Lima", "Fiat Argo Drive · 2019", 2, 38400, { classe: "BOM" }),
    base(3, "outro", "Marina Reis", "Renault Kwid Zen · 2020", 1, 33000, { classe: "BOM" }),
    base(4, "outro", "Renata Alves", "Chevrolet Onix LT · 2021", 1, 70000, { classe: "EXCELENTE" })
  ];
  l[0].valor = 51070;
  salvarAvaliacoes(l);
  return l;
}
const salvarAvaliacoes = (l) => gravarArmazenado(CHAVE_AVALIACOES, l);
const validadeAvaliacao = (a) => somarDias(a.criada, parametros().validadeDias);
const avaliacaoValida = (a) => hojeISO() <= validadeAvaliacao(a);
const valorFinal = (a) => Math.round(a.valor * (1 + (a.ajuste ? a.ajuste.pct : 0) / 100));
function faixaDeTroca(a) { const P = parametros(), v = valorFinal(a); return [Math.round(v * P.faixaMin / 100), Math.round(v * P.faixaMax / 100)]; }
function novaAvaliacao(veiculo, checklist, fipe) {
  const l = avaliacoes(), calc = calcularAvaliacao(veiculo, checklist, fipe);
  const a = { id: Math.max(0, ...l.map((x) => x.id)) + 1, dono: "eu", usuario: USUARIO_ATUAL.nome, veiculoId: veiculo.id, descricao: `${veiculo.marca} ${veiculo.modelo} · ${veiculo.anoModelo}`, criada: hojeISO(), ajuste: null, ...calc };
  l.push(a); salvarAvaliacoes(l); return a;
}

/* ---------- Propostas e reservas ---------- */
function propostas() {
  let l = lerArmazenado(CHAVE_PROPOSTAS, null);
  if (l) return l;
  const h = (n) => new Date(Date.now() - n * 36e5).toISOString();
  l = [
    { id: 1, avaliacaoId: 1, carroId: 2, usuario: "Ana Souza", dono: "eu", criada: h(2), status: "PENDENTE" },
    { id: 2, avaliacaoId: 2, carroId: 3, usuario: "Carlos Lima", dono: "outro", criada: h(5), status: "PENDENTE" },
    { id: 3, avaliacaoId: 3, carroId: 4, usuario: "Marina Reis", dono: "outro", criada: h(26), status: "PENDENTE" },
    { id: 4, avaliacaoId: 4, carroId: 4, usuario: "Renata Alves", dono: "outro", criada: h(27), status: "PENDENTE" }
  ];
  salvarPropostas(l); return l;
}
const salvarPropostas = (l) => gravarArmazenado(CHAVE_PROPOSTAS, l);
function situacaoProposta(p) { return p.status === "ACEITA" && horasAte(p.reservaAte) <= 0 ? "EXPIRADA" : p.status; }
const pendentesDaAvaliacao = (id) => propostas().filter((p) => p.avaliacaoId === id && p.status === "PENDENTE").length;
const diferencaDaProposta = (p) => { const a = avaliacoes().find((x) => x.id === p.avaliacaoId), c = CATALOGO.find((x) => x.id === p.carroId); return c && a ? c.preco - valorFinal(a) : 0; };

function enviarProposta(avaliacaoId, carroId) {
  const P = parametros(), a = avaliacoes().find((x) => x.id === avaliacaoId), c = CATALOGO.find((x) => x.id === carroId), l = propostas();
  if (!a || !c) return { ok: false, erro: "Avaliação ou veículo não encontrado." };
  if (!avaliacaoValida(a)) return { ok: false, erro: "Esta avaliação expirou. Faça uma nova avaliação." };
  if (c.status !== "DISPONIVEL") return { ok: false, erro: "Este veículo não está disponível." };
  const [min, max] = faixaDeTroca(a);
  if (c.preco < min || c.preco > max) return { ok: false, erro: "O preço está fora da faixa de sugestões desta avaliação." };
  if (l.some((p) => p.avaliacaoId === a.id && p.carroId === c.id && p.status === "PENDENTE")) return { ok: false, erro: "Você já enviou uma proposta deste veículo." };
  if (pendentesDaAvaliacao(a.id) >= P.maxPropostas) return { ok: false, erro: `Cada avaliação aceita até ${P.maxPropostas} propostas pendentes.` };
  l.push({ id: Math.max(0, ...l.map((x) => x.id)) + 1, avaliacaoId: a.id, carroId: c.id, usuario: a.usuario, dono: a.dono, criada: new Date().toISOString(), status: "PENDENTE" });
  salvarPropostas(l); return { ok: true };
}
function cancelarProposta(id) { const l = propostas(), p = l.find((x) => x.id === id); if (p && p.status === "PENDENTE") { p.status = "CANCELADA"; salvarPropostas(l); } }
function aceitarProposta(id) {
  const P = parametros(), l = propostas(), p = l.find((x) => x.id === id), c = p && CATALOGO.find((x) => x.id === p.carroId);
  if (!p || p.status !== "PENDENTE") return { ok: false, erro: "A proposta não está mais pendente." };
  if (!c || c.status !== "DISPONIVEL") return { ok: false, erro: "O veículo desejado não está disponível." };
  const ate = new Date(Date.now() + P.reservaHoras * 36e5).toISOString();
  p.status = "ACEITA"; p.reservaAte = ate;
  l.forEach((q) => { if (q.id !== p.id && q.carroId === c.id && q.status === "PENDENTE") { q.status = "RECUSADA"; q.motivo = "Veículo reservado para outra proposta."; } });
  c.status = "RESERVADO"; gravarCatalogo();
  const r = lerArmazenado(CHAVE_RESERVAS, {}); r[c.id] = { ate, usuario: p.usuario, propostaId: p.id }; gravarArmazenado(CHAVE_RESERVAS, r);
  salvarPropostas(l); return { ok: true };
}
function recusarProposta(id, motivo) {
  const l = propostas(), p = l.find((x) => x.id === id);
  if (!p || p.status !== "PENDENTE") return { ok: false, erro: "A proposta não está mais pendente." };
  p.status = "RECUSADA"; p.motivo = motivo; salvarPropostas(l); return { ok: true };
}
const ROTULO_PROPOSTA = { PENDENTE: ["aviso", "Pendente"], ACEITA: ["ok", "Aceita"], RECUSADA: ["perigo", "Recusada"], CANCELADA: ["neutro", "Cancelada"], EXPIRADA: ["neutro", "Reserva expirada"] };
const dif = (n) => (n >= 0 ? `<span class="dif paga">Você paga <b>${brl(n)}</b></span>` : `<span class="dif recebe">Você recebe <b>${brl(-n)}</b></span>`);
const difGestor = (n) => (n >= 0 ? `<span class="sub-linha">Paga</span> <b>${brl(n)}</b>` : `<span class="sub-linha">Recebe</span> <b class="recebe">${brl(-n)}</b>`);

/* ---------- Usuários (demonstração) ---------- */
const CHAVE_GESTAO_USUARIOS = "autovibe.usuariosGestao";
const USUARIOS_EXEMPLO = [
  { nome: "Ana Souza", email: "ana.souza@exemplo.com", perfil: "USUARIO", cadastro: "2026-10-02", ativo: true },
  { nome: "Carlos Lima", email: "carlos.lima@exemplo.com", perfil: "USUARIO", cadastro: "2026-10-05", ativo: true },
  { nome: "Marina Reis", email: "marina.reis@exemplo.com", perfil: "USUARIO", cadastro: "2026-10-09", ativo: true },
  { nome: "Renata Alves", email: "renata.alves@exemplo.com", perfil: "USUARIO", cadastro: "2026-10-14", ativo: true },
  { nome: "Beatriz Moura", email: "beatriz.moura@exemplo.com", perfil: "USUARIO", cadastro: "2026-10-20", ativo: true },
  { nome: "Rafael Dias", email: "rafael.dias@exemplo.com", perfil: "USUARIO", cadastro: "2026-10-27", ativo: true },
  { nome: "Gestor AutoVibe", email: "gestor@autovibe.com", perfil: "GESTOR", cadastro: "2026-09-15", ativo: true }
];
function usuariosLista() {
  const extra = lerArmazenado("autovibe.usuarios", []).map((u) => ({ cadastro: hojeISO(), ativo: true, perfil: "USUARIO", ...u }));
  const mods = lerArmazenado(CHAVE_GESTAO_USUARIOS, {});
  return [...USUARIOS_EXEMPLO, ...extra].map((u) => ({ ...u, ...(mods[u.email] || {}) }));
}
function alterarUsuario(email, campos) { const m = lerArmazenado(CHAVE_GESTAO_USUARIOS, {}); m[email] = { ...(m[email] || {}), ...campos }; gravarArmazenado(CHAVE_GESTAO_USUARIOS, m); }
const rotuloStatusCat = { DISPONIVEL: ["ok", "Disponível"], RESERVADO: ["info", "Reservado"], VENDIDO: ["neutro", "Vendido"] };
