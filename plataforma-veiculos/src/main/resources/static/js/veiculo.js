/* AutoVibe | Detalhes do veículo da garagem */
const v = veiculoDaGaragem();
const ex = extrasDoVeiculo(v.id);
const trocado = v.status === "TROCADO";
document.title = `AutoVibe | ${v.marca} ${v.modelo}`;
el("mig-nome").textContent = `${v.marca} ${v.modelo}`;
el("titulo").textContent = `${v.marca} ${v.modelo}`;
el("selo").innerHTML = BADGE(trocado ? "neutro" : "ok", trocado ? "Trocado" : "Ativo");
el("foto").innerHTML = SVG_CARRO(260, 1.8, trocado ? "#A3A9B3" : "#C9A24B");
el("btn-editar").href = `../usuario/editar-veiculo.html?id=${v.id}`;
el("btn-avaliar").href = `../usuario/avaliacao.html?id=${v.id}`;
if (trocado) { el("btn-editar").hidden = true; el("btn-avaliar").hidden = true; }
const ficha = [["Marca", v.marca], ["Modelo", v.modelo], ["Ano do modelo", v.anoModelo], ["Cor", v.cor], ["Quilometragem", km(v.km)], ["Combustível", v.combustivel], ["Câmbio", v.cambio], ["Placa", v.placa], ["Situação", trocado ? "Trocado" : "Ativo"]];
el("ficha").innerHTML = `<div class="ficha-grade">${ficha.map(([r, x]) => `<div class="linha"><span>${r}</span><b></b></div>`).join("")}</div>`;
el("ficha").querySelectorAll("b").forEach((b, i) => (b.textContent = ficha[i][1]));

const pend = ex.problemas.filter((p) => p.status === "PENDENTE").length;
const itens = PLANO_MANUTENCAO.map((i) => statusRevisao(i, ex.revisoes.ultimos[i.id], v.km));
const atras = itens.filter((s) => s.ordem === "atrasada").length, prox = itens.filter((s) => s.ordem === "proxima").length;
const dias = v.ultimaCalibragem ? diasDesde(v.ultimaCalibragem) : null;
const resumo = (titulo, selo, texto, link, href) => `<section class="card card-pad resumo"><div class="cab-int"><h2 class="card-titulo">${titulo}</h2>${selo}</div><p>${texto}</p>${trocado ? "" : `<a class="link-acao" href="${href}">${link}</a>`}</section>`;
el("resumos").innerHTML = [
  resumo("Problemas", pend ? BADGE("aviso", `${pend} pendente${pend > 1 ? "s" : ""}`) : BADGE("ok", "Nenhum pendente"), pend ? "Há reparos pendentes que reduzem o valor da avaliação." : "Nenhum problema pendente registrado.", "Ver problemas e peças", `../usuario/problemas.html?id=${v.id}`),
  resumo("Revisões", atras ? BADGE("perigo", `${atras} atrasada${atras > 1 ? "s" : ""}`) : prox ? BADGE("aviso", `${prox} próxima${prox > 1 ? "s" : ""}`) : BADGE("ok", "Em dia"), "Plano de manutenção conferido pela quilometragem atual.", "Ver revisões", `../usuario/revisoes.html?id=${v.id}`),
  resumo("Calibragem", dias === null ? BADGE("neutro", "Sem registro") : dias >= parametros().calibragemDias ? BADGE("aviso", `Calibrar: ${dias} dias`) : BADGE("ok", `Há ${dias} dias`), "Lembrete após 15 dias sem calibrar.", "Ver calibragem", `../usuario/calibragem.html?id=${v.id}`),
  resumo("Avaliação", ex.avaliacao ? BADGE("ok", "Válida") : BADGE("neutro", "Sem avaliação"), ex.avaliacao ? `Valor avaliado ${brl(ex.avaliacao.valor)}, válido até ${dataBR(ex.avaliacao.validade)}.` : "Solicite uma avaliação para ver o valor e propor trocas.", ex.avaliacao ? "Ver resultado" : "Solicitar avaliação", `../usuario/avaliacao.html?id=${v.id}`)
].join("");
