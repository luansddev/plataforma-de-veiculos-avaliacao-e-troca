/* AutoVibe | Minhas propostas integradas com:
   - GET /propostas
   - PATCH /propostas/:id/cancelar */

let filtro = "todas";
let todasPropostas = [];

const ROTULO_STATUS_PROPOSTA = {
  PENDENTE: ["aviso", "Pendente"],
  ACEITA: ["ok", "Aceita"],
  CONCLUIDA: ["ok", "Concluída"],
  RECUSADA: ["perigo", "Recusada"],
  CANCELADA: ["neutro", "Cancelada"],
  EXPIRADA: ["neutro", "Reserva expirada"]
};

function formatarDiferencaProposta(p) {
  const d = Number(p.diferenca || 0);
  if (p.resultadoFinanceiro === "TROCA_DIRETA" || d === 0) {
    return `<span class="dif recebe"><b>Troca direta</b></span>`;
  }
  if (p.resultadoFinanceiro === "USUARIO_RECEBE" || d < 0) {
    return `<span class="dif recebe">Você recebe <b>${brl(Math.abs(d))}</b></span>`;
  }
  return `<span class="dif paga">Você paga <b>${brl(Math.abs(d))}</b></span>`;
}

function desenhar() {
  const lista = todasPropostas.filter((p) => {
    const s = p.status;
    return filtro === "todas" || (filtro === "OUTRAS" ? ["RECUSADA", "CANCELADA", "EXPIRADA", "CONCLUIDA"].includes(s) : s === filtro);
  });

  document.querySelectorAll("#abas .aba").forEach((b) =>
    b.setAttribute("aria-selected", String(b.dataset.filtro === filtro))
  );

  const tb = el("tabela");
  tb.replaceChildren();
  el("vazio").hidden = lista.length > 0;
  el("vazio").innerHTML = todasPropostas.length
    ? "Nenhuma proposta nesta lista."
    : `Você ainda não enviou propostas. <a class="link-acao" href="../usuario/sugestoes.html">Ver sugestões de troca</a>`;

  lista.forEach((p) => {
    const s = p.status;
    const [tipo, texto] = ROTULO_STATUS_PROPOSTA[s] || ["neutro", s];
    const horasRest = p.reservadoAte ? Math.max(0, horasAte(p.reservadoAte)) : null;
    const extra = s === "ACEITA" && horasRest !== null
      ? `<br><span class="sub-linha">Reservado por mais ${horasRest} h</span>`
      : "";

    const nomeCat = `${p.marcaVeiculoCatalogo || ""} ${p.modeloVeiculoCatalogo || ""}`.trim() || `Veículo #${p.veiculoCatalogoId}`;
    const modeloUsu = `${p.marcaVeiculoUsuario || ""} ${p.modeloVeiculoUsuario || ""}`.trim();
    const nomeUsu = `${modeloUsu ? `${modeloUsu} · ` : ""}Placa ${p.placaVeiculoUsuario || ""} · ${brl(p.valorAvaliado)}`;

    const tr = document.createElement("tr");
    tr.innerHTML = `
      <td><b style="font-weight:600"></b><br><span class="sub-linha"></span></td>
      <td></td>
      <td>${formatarDiferencaProposta(p)}</td>
      <td>${BADGE(tipo, texto)}${extra}</td>
      <td class="sub-linha">${p.criadoEm ? haTempo(p.criadoEm) : "—"}</td>
      <td class="acao">${s === "PENDENTE" ? `<button class="link-acao link-perigo" type="button">Cancelar</button>` : ""}</td>`;

    tr.querySelector("b").textContent = nomeCat;
    tr.querySelector("span").textContent = brl(p.precoCatalogo);
    tr.children[1].textContent = nomeUsu;

    if (p.veiculoUsuarioId) comMiniFoto(tr.children[1], "gar", p.veiculoUsuarioId, modeloUsu || p.placaVeiculoUsuario);
    if (p.veiculoCatalogoId) comMiniFoto(tr.children[0], "cat", p.veiculoCatalogoId, nomeCat, p.fotoUrlVeiculoCatalogo);

    const btnCancelar = tr.querySelector("td.acao button");
    if (btnCancelar) {
      btnCancelar.onclick = async () => {
        if (!confirm("Cancelar esta proposta de troca?")) return;
        btnCancelar.disabled = true;
        try {
          await AutoVibeAPI.patch(`/propostas/${p.id}/cancelar`);
          await carregarPropostas();
        } catch (err) {
          alert(err.message || "Não foi possível cancelar a proposta.");
          btnCancelar.disabled = false;
        }
      };
    }

    tb.appendChild(tr);
  });
}

async function carregarPropostas() {
  try {
    const resp = await AutoVibeAPI.get("/propostas");
    todasPropostas = (Array.isArray(resp) ? resp : []).sort((a, b) => b.id - a.id);
    desenhar();
  } catch (e) {
    el("vazio").hidden = false;
    el("vazio").textContent = e.message || "Não foi possível carregar suas propostas.";
  }
}

el("abas").addEventListener("click", (e) => {
  const b = e.target.closest(".aba");
  if (b) {
    filtro = b.dataset.filtro;
    desenhar();
  }
});

document.addEventListener("DOMContentLoaded", carregarPropostas);
