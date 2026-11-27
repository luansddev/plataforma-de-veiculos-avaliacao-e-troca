/* AutoVibe | Nova avaliação: checklist de estado e prévia do valor */
const ativos = garagem().filter((v) => v.status === "ATIVO");
const sel = el("veiculo"), fipeCampo = el("fipe");
function erroEm(id, msg) { const c = document.querySelector(`[data-campo="${id}"]`); c.classList.toggle("erro", !!msg); c.querySelector(".msg-erro").textContent = msg || ""; }

if (!ativos.length) {
  el("form-av").innerHTML = `<p>Você não tem veículos ativos na garagem.</p><a class="btn btn-primario" href="../usuario/cadastro-veiculo.html">Cadastrar veículo</a>`;
} else {
  sel.innerHTML = ativos.map((v) => `<option value="${v.id}">${v.marca} ${v.modelo} · ${v.placa}</option>`).join("");
  const pre = Number(parametro("id")); if (ativos.some((v) => v.id === pre)) sel.value = pre;
  const campoVeic = sel.closest(".campo"), foto = document.createElement("div"); foto.className = "av-foto"; campoVeic.after(foto);
  const mostrarFoto = () => { const v = ativos.find((x) => x.id === Number(sel.value)); foto.innerHTML = ""; if (!v) return; const f = miniFoto("gar", v.id, `${v.marca} ${v.modelo}`); f.classList.add("grande"); foto.appendChild(f); };
  sel.addEventListener("change", mostrarFoto); mostrarFoto();
  el("check").innerHTML = GRUPOS_CHECK.map((g, i) => `
    <fieldset class="check-grupo" data-campo="g${i}"><legend>${g.nome}</legend><span class="dica-grupo">${g.dica}</span>
      <div class="seg" role="radiogroup" aria-label="${g.nome}">${NOTAS_CHECK.map((n, k) => `<label><input type="radio" name="g${i}" value="${k}"><span><b>${k}</b>${n}</span></label>`).join("")}</div>
      <span class="msg-erro"></span></fieldset>`).join("");

  const veiculo = () => ativos.find((v) => v.id === Number(sel.value));
  const respostas = () => GRUPOS_CHECK.map((g, i) => { const r = document.querySelector(`input[name="g${i}"]:checked`); return r ? Number(r.value) : null; });
  function atualizarFipe() {
    const v = veiculo(), conhecido = FIPE_EXEMPLO[v.id];
    fipeCampo.value = conhecido || "";
    el("ajuda-fipe").textContent = conhecido ? "Valor de exemplo para esta demonstração. A consulta real à tabela FIPE será ligada ao back-end." : "Informe o valor FIPE do modelo. A consulta automática será ligada ao back-end.";
    const ja = avaliacoes().find((a) => a.dono === "eu" && a.veiculoId === v.id && avaliacaoValida(a));
    el("aviso-valida").textContent = ja ? "Este veículo já tem uma avaliação válida. Uma nova avaliação passa a valer no lugar dela." : "";
  }
  function previa() {
    const r = respostas(), fipe = Number(fipeCampo.value), p = el("prev");
    if (r.includes(null) || !(fipe > 0)) {
      const feitas = r.filter((x) => x !== null).length;
      p.innerHTML = `<div class="prev-vazio"><span class="rotulo-tec rotulo-claro">Prévia</span><b>Valor estimado</b><p>Responda os 5 itens e informe o valor FIPE para ver a prévia.</p><div class="prev-prog"><i style="width:${feitas / 5 * 100}%"></i></div><small>${feitas} de 5 itens respondidos</small></div>`;
      return null;
    }
    const c = calcularAvaliacao(veiculo(), r, fipe);
    p.innerHTML = `<div class="valor-card"><small>Valor estimado</small>${odometro(c.valor, "odo-md odo-claro")}<div class="chips"><span>Estado: ${NOME_CLASSE[c.classe]} · ${c.pontos} de 15 pontos</span></div></div>
      <div class="card card-pad linhas"><div class="linha"><span>Valor FIPE</span><b>${brl(c.fipe)}</b></div><div class="linha"><span>Estado (× ${String(c.fe).replace(".", ",")})</span><b>${brl(c.aposEstado)}</b></div><div class="linha"><span>Quilometragem (× ${c.fk.toFixed(2).replace(".", ",")})</span><b>${brl(c.aposKm)}</b></div><div class="linha"><span>Reparos pendentes</span><b>− ${brl(c.reparos)}</b></div></div>
      <p class="nota-pagina">A prévia usa os reparos pendentes da tela Problemas e peças.</p>`;
    return c;
  }
  sel.addEventListener("change", () => { atualizarFipe(); previa(); });
  fipeCampo.addEventListener("input", previa);
  el("check").addEventListener("change", previa);
  el("form-av").addEventListener("submit", (e) => {
    e.preventDefault();
    const r = respostas(), fipe = Number(fipeCampo.value); let ok = true;
    GRUPOS_CHECK.forEach((g, i) => { const falta = r[i] === null; document.querySelector(`[data-campo="g${i}"]`).classList.toggle("erro", falta); document.querySelector(`[data-campo="g${i}"] .msg-erro`).textContent = falta ? "Escolha uma nota." : ""; if (falta) ok = false; });
    erroEm("fipe", fipe > 0 ? "" : "Informe o valor FIPE."); if (!(fipe > 0)) ok = false;
    const a = el("alerta"); a.classList.toggle("visivel", !ok); a.textContent = ok ? "" : "Corrija os itens destacados para continuar.";
    if (!ok) return;
    const nova = novaAvaliacao(veiculo(), r, fipe);
    window.location.href = `../usuario/avaliacao.html?id=${nova.id}`;
  });
  atualizarFipe(); previa();
}
