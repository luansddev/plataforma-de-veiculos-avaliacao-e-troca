/* AutoVibe | Resultado da avaliação (?id= da avaliação; sem id, usa a mais recente do usuário) */
const minhas = avaliacoes().filter((a) => a.dono === "eu");
const idPedido = Number(parametro("id"));
const a = avaliacoes().find((x) => x.id === idPedido) || minhas.slice().sort((x, y) => y.id - x.id)[0];
if (!a || !a.checklist) {
  el("resultado").hidden = true; el("vazio").hidden = false; el("btn-sug").hidden = true;
} else {
  const v = garagem().find((x) => x.id === a.veiculoId), P = parametros(), valida = avaliacaoValida(a), final = valorFinal(a), [fmin, fmax] = faixaDeTroca(a);
  const vir = (n) => String(n).replace(".", ",");
  el("sub").textContent = v ? `${v.marca} ${v.modelo} · ${v.anoModelo} · ${km(v.km)} · ${v.combustivel}` : a.descricao;
  if (v) { el("mig-veiculo").textContent = `${v.marca} ${v.modelo}`; el("mig-veiculo").href = `../usuario/veiculo.html?id=${v.id}`; } else { el("mig-veiculo").textContent = a.descricao; }
  el("btn-sug").href = `../usuario/sugestoes.html?a=${a.id}`;
  if (!valida) { el("btn-sug").setAttribute("aria-disabled", "true"); el("btn-sug").removeAttribute("href"); el("btn-sug").classList.add("desativado"); }
  if (a.veiculoId) { const f = miniFoto("gar", a.veiculoId, a.descricao.split(" · ")[0]); f.classList.add("grande"); const ant = el("valor").parentNode.querySelector(".av-foto"); if (ant) ant.remove(); const w = document.createElement("div"); w.className = "av-foto"; w.appendChild(f); el("valor").before(w); }
  el("valor").innerHTML = `<small>Valor avaliado</small>${odometro(final, "odo-lg odo-claro")}<div class="chips"><span>Estado: ${NOME_CLASSE[a.classe]} · ${a.pontos} de 15 pontos</span><span>${valida ? `Válida até ${dataBR(validadeAvaliacao(a))}` : `Expirou em ${dataBR(validadeAvaliacao(a))}`}</span></div>`;
  const pct = (n) => (n / a.fipe * 100).toFixed(1);
  const passo = (l, val, n, fim) => `<div class="passo-valor${fim ? " final" : ""}"><div class="l"><span>${l}</span><b>${brl(val)}</b></div><div class="trilha"><div class="enche" style="width:${pct(n)}%"></div></div></div>`;
  el("passos").innerHTML = `<h2 class="card-titulo" style="margin-bottom:14px">Como chegamos a esse valor</h2>${passo("Valor FIPE", a.fipe, a.fipe)}${passo(`Depois do estado do carro (× ${vir(a.fe)})`, a.aposEstado, a.aposEstado)}${passo(`Depois da quilometragem (× ${vir(a.fk.toFixed(2))})`, a.aposKm, a.aposKm)}${passo(`Valor avaliado, após reparos (− ${brl(a.reparos)})`, a.valor, a.valor, true)}`;
  el("nota-gestor").innerHTML = a.ajuste ? `<b>Ajuste do gestor: ${a.ajuste.pct > 0 ? "+" : ""}${vir(a.ajuste.pct)}%.</b> ${a.ajuste.justificativa}` : `<b>Ajuste do gestor:</b> nenhum aplicado. O gestor pode ajustar o valor em até ${P.ajusteMax}%, sempre com justificativa registrada.`;
  const pips = (n) => `<span class="p">${[0, 1, 2].map((k) => `<i class="${k < n ? "on" : ""}"></i>`).join("")}</span>`;
  el("checklist").innerHTML = `<h2 class="card-titulo">Checklist de estado</h2><div style="margin-top:4px">${GRUPOS_CHECK.map((g, i) => `<div class="check-linha"><span>${g.nome}</span><span class="pips">${pips(a.checklist[i])}<b>${a.checklist[i]} de 3</b></span></div>`).join("")}</div><div class="total-check"><span>Total ${a.pontos} de 15 · classe ${NOME_CLASSE[a.classe]}</span><b>× ${vir(a.fe)}</b></div>`;
  el("formula").innerHTML = `<h2 class="card-titulo">Fórmula usada</h2><p style="margin-top:8px;font-size:13.5px;line-height:1.55;color:var(--cinza-600)">Valor = FIPE × fator do estado × fator de quilometragem − reparos pendentes, limitado entre R$ 0 e o valor FIPE.</p>`;
  el("km").innerHTML = `<h2 class="card-titulo" style="margin-bottom:6px">Quilometragem</h2>
    <div class="linha"><span>Idade do carro</span><b>${a.idade} anos</b></div><div class="linha"><span>Esperado (${P.kmAno.toLocaleString("pt-BR")} km por ano)</span><b>${km(a.esperado)}</b></div><div class="linha"><span>Informado</span><b>${km(a.kmInformado)}</b></div><div class="linha"><span>Excesso</span><b>${km(a.excesso)}</b></div><div class="linha"><span>Perda de ${vir(P.perdaPorMilKm)}% por mil km</span><b>× ${vir(a.fk.toFixed(2))}</b></div>
    <h2 class="card-titulo" style="margin:20px 0 6px">Reparos pendentes</h2><div class="linha"><span>${a.reparos ? "Soma com a peça de melhor custo por km" : "Nenhum reparo pendente"}</span><b style="color:${a.reparos ? "#8A2F27" : "inherit"}">${a.reparos ? "− " + brl(a.reparos) : brl(0)}</b></div>`;
  el("proximo").innerHTML = valida
    ? `<h2 class="card-titulo">Próximo passo</h2><p>Veja carros do catálogo entre <b>${brl(fmin)}</b> e <b>${brl(fmax)}</b>, de ${P.faixaMin}% a ${P.faixaMax}% do valor avaliado.</p><a class="btn btn-primario" href="../usuario/sugestoes.html?a=${a.id}">Ver sugestões de troca</a>`
    : `<h2 class="card-titulo">Avaliação expirada</h2><p>O valor ficou válido por ${P.validadeDias} dias. Faça uma nova avaliação para voltar a ver sugestões.</p><a class="btn btn-primario" href="../usuario/nova-avaliacao.html${v ? `?id=${v.id}` : ""}">Nova avaliação</a>`;
}
