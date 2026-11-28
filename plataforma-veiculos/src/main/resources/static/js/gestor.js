/* AutoVibe | Painel do gestor (dados vindos das mesmas listas das demais telas) */
const props = propostas(), pend = props.filter((p) => p.status === "PENDENTE").sort((x, y) => y.id - x.id);
const kpi = (r, v, h, d) => `<div class="painel-kpi${d ? " destaque" : ""}"><span>${r}</span><strong>${v}</strong><small>${h}</small></div>`;
el("kpis").innerHTML = kpi("Veículos disponíveis", CATALOGO.filter((c) => c.status === "DISPONIVEL").length, "no catálogo") + kpi("Veículos reservados", CATALOGO.filter((c) => c.status === "RESERVADO").length, `reservas de ${parametros().reservaHoras} h`) + kpi("Propostas pendentes", pend.length, "aguardando análise", true) + kpi("Avaliações válidas", avaliacoes().filter(avaliacaoValida).length, `dentro de ${parametros().validadeDias} dias`) + kpi("Usuários", usuariosLista().length, "contas cadastradas");
el("ver-todas").textContent = pend.length ? `Ver as ${pend.length} propostas` : "Ver propostas";
const tb = el("tabela"); el("vazio").hidden = pend.length > 0;
pend.slice(0, 4).forEach((p) => {
  const c = CATALOGO.find((x) => x.id === p.carroId), a = avaliacoes().find((x) => x.id === p.avaliacaoId), tr = document.createElement("tr");
  tr.innerHTML = `<td><b style="font-weight:500"></b></td><td></td><td></td><td>${difGestor(diferencaDaProposta(p))}</td><td class="sub-linha">${haTempo(p.criada)}</td><td class="acao"><a class="link-acao" href="../gestor/propostas.html?p=${p.id}">Analisar</a></td>`;
  tr.children[0].firstChild.textContent = p.usuario;
  tr.children[1].textContent = a ? `${a.descricao.split(" · ")[0]} · ${brl(valorFinal(a))}` : "";
  tr.children[2].textContent = c ? `${c.modelo} · ${brl(c.preco)}` : "";
  if (a) comMiniFoto(tr.children[1], "gar", a.veiculoId, a.descricao.split(" · ")[0]);
  if (c) comMiniFoto(tr.children[2], "cat", c.id, `${c.marca} ${c.modelo}`);
  tb.appendChild(tr);
});
const res = lerArmazenado(CHAVE_RESERVAS, {});
el("reservas").innerHTML = Object.keys(res).map((id) => { const c = CATALOGO.find((x) => x.id === Number(id)), h = Math.max(0, horasAte(res[id].ate)); return `<div class="item"><div><b>${c ? `${c.marca} ${c.modelo}` : "Veículo"}</b><small>${res[id].usuario}</small></div>${BADGE(h <= 12 ? "aviso" : "info", `expira em ${h} h`)}</div>`; }).join("") || `<p class="nota-pagina">Nenhuma reserva vigente.</p>`;
el("recentes").innerHTML = avaliacoes().slice().sort((x, y) => y.id - x.id).slice(0, 3).map((a) => `<div class="item"><div><b>${a.usuario}</b><small>${a.descricao.split(" · ")[0]} · ${brl(valorFinal(a))}</small></div>${avaliacaoValida(a) ? BADGE("ok", "Válida") : BADGE("neutro", "Expirada")}</div>`).join("");
