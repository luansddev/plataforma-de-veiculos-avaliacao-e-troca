/* AutoVibe | Minhas propostas */
let filtro = "todas";
function desenhar() {
  const todas = propostas().filter((p) => p.dono === "eu").sort((x, y) => y.id - x.id);
  const lista = todas.filter((p) => { const s = situacaoProposta(p); return filtro === "todas" || (filtro === "OUTRAS" ? ["RECUSADA", "CANCELADA", "EXPIRADA"].includes(s) : s === filtro); });
  document.querySelectorAll("#abas .aba").forEach((b) => b.setAttribute("aria-selected", String(b.dataset.filtro === filtro)));
  const tb = el("tabela"); tb.innerHTML = "";
  el("vazio").hidden = lista.length > 0;
  el("vazio").innerHTML = todas.length ? "Nenhuma proposta nesta lista." : `Você ainda não enviou propostas. <a class="link-acao" href="../usuario/sugestoes.html">Ver sugestões de troca</a>`;
  lista.forEach((p) => {
    const c = CATALOGO.find((x) => x.id === p.carroId), a = avaliacoes().find((x) => x.id === p.avaliacaoId), s = situacaoProposta(p), [tipo, texto] = ROTULO_PROPOSTA[s];
    const extra = s === "ACEITA" ? `<br><span class="sub-linha">Reservado por mais ${Math.max(0, horasAte(p.reservaAte))} h</span>` : s === "RECUSADA" && p.motivo ? `<br><span class="sub-linha">${p.motivo}</span>` : "";
    const tr = document.createElement("tr");
    tr.innerHTML = `<td><b style="font-weight:600"></b><br><span class="sub-linha"></span></td><td></td><td>${dif(diferencaDaProposta(p))}</td><td>${BADGE(tipo, texto)}${extra}</td><td class="sub-linha">${haTempo(p.criada)}</td><td class="acao">${s === "PENDENTE" ? `<button class="link-acao link-perigo" type="button">Cancelar</button>` : ""}</td>`;
    tr.querySelector("b").textContent = c ? `${c.marca} ${c.modelo}` : "Veículo removido";
    tr.querySelector("span").textContent = c ? brl(c.preco) : "";
    tr.children[1].textContent = a ? `${a.descricao} · ${brl(valorFinal(a))}` : "";
    if (a) comMiniFoto(tr.children[1], "gar", a.veiculoId, a.descricao.split(" · ")[0]);
    if (c) comMiniFoto(tr.children[0], "cat", c.id, `${c.marca} ${c.modelo}`);
    const b = tr.querySelector("td.acao button"); if (b) b.onclick = () => { if (confirm("Cancelar esta proposta?")) { cancelarProposta(p.id); desenhar(); } };
    tb.appendChild(tr);
  });
}
el("abas").addEventListener("click", (e) => { const b = e.target.closest(".aba"); if (b) { filtro = b.dataset.filtro; desenhar(); } });
desenhar();
