/* AutoVibe | Painel do gestor integrado com:
   - GET /gestor/dashboard (contadores reais: DISPONIVEL, RESERVADO, VENDIDO, avaliacoesDoMes, propostasPendentes)
   - GET /propostas
   - GET /avaliacoes */

const kpi = (r, v, h, d) =>
  `<div class="painel-kpi${d ? " destaque" : ""}"><span>${r}</span><strong>${v}</strong><small>${h}</small></div>`;

function formatarDiferencaGestor(p) {
  const d = Number(p.diferenca || 0);
  if (p.resultadoFinanceiro === "TROCA_DIRETA" || d === 0) {
    return `<span class="sub-linha">Troca direta</span> <b>R$ 0</b>`;
  }
  if (p.resultadoFinanceiro === "USUARIO_RECEBE" || d < 0) {
    return `<span class="sub-linha">Recebe</span> <b class="recebe">${brl(Math.abs(d))}</b>`;
  }
  return `<span class="sub-linha">Paga</span> <b>${brl(Math.abs(d))}</b>`;
}

async function carregarPainelGestor() {
  try {
    const [dash, propostasResp, avaliacoesResp] = await Promise.all([
      AutoVibeAPI.get("/gestor/dashboard"),
      AutoVibeAPI.get("/propostas").catch(() => []),
      AutoVibeAPI.get("/avaliacoes").catch(() => [])
    ]);

    const todasPropostas = Array.isArray(propostasResp) ? propostasResp : [];
    const todasAvaliacoes = Array.isArray(avaliacoesResp) ? avaliacoesResp : [];
    const pend = todasPropostas.filter((p) => p.status === "PENDENTE").sort((a, b) => b.id - a.id);
    const aceitas = todasPropostas.filter((p) => p.status === "ACEITA").sort((a, b) => b.id - a.id);

    const disp = dash ? dash.veiculosDisponiveis : 0;
    const resv = dash ? dash.veiculosReservados : 0;
    const vend = dash ? dash.veiculosVendidos : 0;
    const propPend = dash ? dash.propostasPendentes : pend.length;
    const avMes = dash ? dash.avaliacoesDoMes : todasAvaliacoes.length;

    el("kpis").innerHTML =
      kpi("Veículos disponíveis", disp, "no catálogo público") +
      kpi("Veículos reservados", resv, "reservas de 72 h") +
      kpi("Veículos vendidos", vend, "trocas concluídas") +
      kpi("Propostas pendentes", propPend, "aguardando análise", true) +
      kpi("Avaliações do mês", avMes, "registradas no mês atual");

    el("ver-todas").textContent = pend.length ? `Ver as ${pend.length} propostas` : "Ver propostas";

    const tb = el("tabela");
    tb.replaceChildren();
    el("vazio").hidden = pend.length > 0;

    pend.slice(0, 5).forEach((p) => {
      const tr = document.createElement("tr");
      const nomeCat = `${p.marcaVeiculoCatalogo || ""} ${p.modeloVeiculoCatalogo || ""}`.trim();
      const modeloUsu = `${p.marcaVeiculoUsuario || ""} ${p.modeloVeiculoUsuario || ""}`.trim();
      const nomeUsuCarro = `${modeloUsu ? `${modeloUsu} · ` : ""}Placa ${p.placaVeiculoUsuario || ""} · ${brl(p.valorAvaliado)}`;
      tr.innerHTML = `
        <td><b style="font-weight:500"></b></td>
        <td></td>
        <td></td>
        <td>${formatarDiferencaGestor(p)}</td>
        <td class="sub-linha">${p.criadoEm ? haTempo(p.criadoEm) : "—"}</td>
        <td class="acao"><a class="link-acao" href="../gestor/propostas.html?p=${p.id}">Analisar</a></td>`;
      tr.children[0].firstChild.textContent = p.proprietarioNome || "Usuário";
      tr.children[1].textContent = nomeUsuCarro;
      tr.children[2].textContent = `${nomeCat} · ${brl(p.precoCatalogo)}`;
      if (p.veiculoUsuarioId) comMiniFoto(tr.children[1], "gar", p.veiculoUsuarioId, modeloUsu || p.placaVeiculoUsuario);
      if (p.veiculoCatalogoId) comMiniFoto(tr.children[2], "cat", p.veiculoCatalogoId, nomeCat, p.fotoUrlVeiculoCatalogo);
      tb.appendChild(tr);
    });

    el("reservas").innerHTML = aceitas.length
      ? aceitas.map((p) => {
          const h = p.reservadoAte ? Math.max(0, horasAte(p.reservadoAte)) : 72;
          const nomeCat = `${p.marcaVeiculoCatalogo || ""} ${p.modeloVeiculoCatalogo || ""}`.trim();
          return `<div class="item"><div><b>${nomeCat}</b><small>${p.proprietarioNome || "Usuário"}</small></div>${BADGE(h <= 12 ? "aviso" : "info", `expira em ${h} h`)}</div>`;
        }).join("")
      : `<p class="nota-pagina">Nenhuma reserva vigente.</p>`;

    const recentes = todasAvaliacoes.slice().sort((a, b) => b.id - a.id).slice(0, 4);
    el("recentes").innerHTML = recentes.length
      ? recentes.map((a) => {
          const valida = a.status === "VALIDA";
          return `<div class="item"><div><b>${a.proprietarioNome || "Usuário"}</b><small>${a.marcaNome} ${a.modeloNome} · ${brl(a.valorFinal)}</small></div>${valida ? BADGE("ok", "Válida") : BADGE("neutro", "Expirada")}</div>`;
        }).join("")
      : `<p class="nota-pagina">Nenhuma avaliação registrada.</p>`;
  } catch (e) {
    el("kpis").innerHTML = `<div class="card card-pad"><p class="nota-pagina">${e.message || "Erro ao carregar o dashboard do gestor."}</p></div>`;
  }
}

document.addEventListener("DOMContentLoaded", carregarPainelGestor);
