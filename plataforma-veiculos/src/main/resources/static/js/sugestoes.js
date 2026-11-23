/* AutoVibe | Sugestões de troca: carros disponíveis entre 60% e 150% do valor avaliado */
const minhas = avaliacoes().filter((a) => a.dono === "eu" && a.valor).sort((x, y) => y.id - x.id);
const seletor = el("seletor-av");
let atual = null, alvo = null;
function toast(msg) { const t = el("toast"); t.textContent = msg; t.hidden = false; clearTimeout(toast.t); toast.t = setTimeout(() => (t.hidden = true), 4000); }
if (!minhas.length) {
  el("strip").innerHTML = `<div class="card card-pad strip-vazio"><b>Você ainda não tem avaliações.</b><span>Avalie um veículo da sua garagem para ver as sugestões.</span><a class="btn btn-primario" href="../usuario/nova-avaliacao.html">Fazer avaliação</a></div>`;
  document.querySelector(".sug-barra").hidden = true; el("grade").hidden = true;
} else {
  seletor.innerHTML = minhas.map((a) => `<option value="${a.id}">${a.descricao} · ${brl(valorFinal(a))}${avaliacaoValida(a) ? "" : " (expirada)"}</option>`).join("");
  const pedido = Number(parametro("a")); if (minhas.some((a) => a.id === pedido)) seletor.value = pedido;
  const desenhar = () => {
    atual = minhas.find((a) => a.id === Number(seletor.value));
    const P = parametros(), valida = avaliacaoValida(atual), [min, max] = faixaDeTroca(atual), pend = pendentesDaAvaliacao(atual.id), cheio = pend >= P.maxPropostas;
    el("strip").innerHTML = `<div class="strip-item"><small>Valor avaliado</small><b>${brl(valorFinal(atual))}</b></div><div class="strip-item"><small>Faixa de sugestões</small><b>${brl(min)} a ${brl(max)}</b></div><div class="strip-item"><small>Validade</small><b>${valida ? "até " + dataBR(validadeAvaliacao(atual)) : "Expirada"}</b></div><div class="strip-item"><small>Propostas pendentes</small><b>${pend} de ${P.maxPropostas}</b></div>`;
    const ordem = el("ordem").value;
    let lista = valida ? CATALOGO.filter((c) => c.status === "DISPONIVEL" && c.preco >= min && c.preco <= max) : [];
    lista = lista.map((c) => ({ c, d: c.preco - valorFinal(atual) }));
    lista.sort((x, y) => (ordem === "preco" ? x.c.preco - y.c.preco : ordem === "precoDesc" ? y.c.preco - x.c.preco : Math.abs(x.d) - Math.abs(y.d)));
    el("contagem").innerHTML = valida ? `<b>${lista.length}</b> ${lista.length === 1 ? "carro sugerido" : "carros sugeridos"}` : "";
    const grade = el("grade"); grade.innerHTML = "";
    if (!valida) { grade.innerHTML = `<div class="card card-pad vazio-av"><h2 class="card-titulo">Esta avaliação expirou</h2><p>Faça uma nova avaliação para ver sugestões de troca.</p><a class="btn btn-primario" href="../usuario/nova-avaliacao.html">Nova avaliação</a></div>`; return; }
    if (!lista.length) { grade.innerHTML = `<div class="card card-pad vazio-av"><h2 class="card-titulo">Nenhum carro disponível nesta faixa</h2><p>Volte mais tarde ou veja o catálogo completo.</p><a class="btn btn-contorno" href="../publico/catalogo.html">Ver catálogo</a></div>`; return; }
    lista.forEach(({ c, d }) => {
      const ja = propostas().some((p) => p.avaliacaoId === atual.id && p.carroId === c.id && p.status === "PENDENTE");
      const card = document.createElement("article"); card.className = "card carro-card sug-card";
      card.innerHTML = `<a class="carro-foto" href="../publico/detalhe.html?id=${c.id}" aria-label="Ver ${c.marca} ${c.modelo}">${SVG_CARRO(132, 2.4)}<span class="foto-aviso">Foto ilustrativa</span>${BADGE("ok", "Disponível")}</a>
        <div class="carro-corpo"><span class="carro-nome"></span><div class="carro-ficha"></div>
        <div class="sug-valores"><div><small>Preço</small><b>${brl(c.preco)}</b></div><div class="sug-dif ${d >= 0 ? "paga" : "recebe"}"><small>${d >= 0 ? "Você paga" : "Você recebe"}</small><b>${brl(Math.abs(d))}</b></div></div>
        <button class="btn btn-primario btn-bloco" type="button" ${ja || cheio ? "disabled" : ""}>${ja ? "Proposta enviada" : cheio ? "Limite de propostas" : "Propor troca"}</button></div>`;
      card.querySelector(".carro-nome").textContent = `${c.marca} ${c.modelo}`;
      card.querySelector(".carro-ficha").replaceChildren(...[c.anoModelo, km(c.km), c.cambio].map((t) => Object.assign(document.createElement("span"), { textContent: t })));
      anexarFoto(card.querySelector(".carro-foto"), c);
      card.querySelector("button").addEventListener("click", () => abrir(c, d));
      grade.appendChild(card);
    });
  };
  function abrir(c, d) {
    alvo = c;
    el("resumo-prop").innerHTML = `<div class="linha"><span>Seu veículo (avaliado)</span><b>${atual.descricao}</b></div><div class="linha"><span>Valor avaliado</span><b>${brl(valorFinal(atual))}</b></div><div class="linha"><span>Veículo desejado</span><b>${c.marca} ${c.modelo}</b></div><div class="linha"><span>Preço</span><b>${brl(c.preco)}</b></div><div class="linha"><span>${d >= 0 ? "Você paga" : "Você recebe"}</span><b>${brl(Math.abs(d))}</b></div>`;
    el("aviso-prop").textContent = `O gestor analisa a proposta. Se aceitar, o carro fica reservado para você por ${parametros().reservaHoras} horas.`;
    el("dialogo").showModal();
  }
  el("cancelar").onclick = () => el("dialogo").close();
  el("form-confirma").addEventListener("submit", (e) => {
    e.preventDefault();
    const r = enviarProposta(atual.id, alvo.id); el("dialogo").close();
    toast(r.ok ? "Proposta enviada para análise do gestor. Acompanhe em Minhas propostas." : r.erro);
    desenhar();
  });
  seletor.addEventListener("change", desenhar); el("ordem").addEventListener("change", desenhar);
  desenhar();
}
