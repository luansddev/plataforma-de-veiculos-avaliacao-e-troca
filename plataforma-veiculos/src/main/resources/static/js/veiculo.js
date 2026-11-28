/* AutoVibe | Detalhes do veículo da garagem integrado com:
   - GET /garagem/:id
   - GET /garagem/:id/problemas
   - GET /garagem/:id/manutencoes
   - GET /avaliacoes */

function normalizarVeiculo(v) {
  if (!v) return null;
  return {
    id: v.id,
    modeloId: v.modeloId,
    marcaId: v.marcaId,
    marca: v.marcaNome || v.marca || "",
    modelo: v.modeloNome || v.modelo || "",
    anoModelo: v.anoModelo,
    cor: v.cor || "",
    km: v.quilometragem !== undefined && v.quilometragem !== null ? Number(v.quilometragem) : Number(v.km || 0),
    combustivel: v.combustivel || "",
    cambio: v.cambio || "",
    placa: v.placa || "",
    dataUltimaCalibragem: v.dataUltimaCalibragem || null,
    pressaoDianteiraRecomendadaPsi: v.pressaoDianteiraRecomendadaPsi || 32,
    pressaoTraseiraRecomendadaPsi: v.pressaoTraseiraRecomendadaPsi || 30,
    status: v.status || "ATIVO"
  };
}

const resumoCard = (titulo, selo, texto, link, href, trocado) =>
  `<section class="card card-pad resumo"><div class="cab-int"><h2 class="card-titulo">${titulo}</h2>${selo}</div><p>${texto}</p>${trocado ? "" : `<a class="link-acao" href="${href}">${link}</a>`}</section>`;

async function iniciarDetalheGaragem() {
  const idParam = Number(parametro("id"));
  if (!idParam) {
    window.location.href = "../usuario/garagem.html";
    return;
  }

  try {
    const bruto = await AutoVibeAPI.get(`/garagem/${idParam}`);
    const v = normalizarVeiculo(bruto);
    const trocado = v.status === "TROCADO";

    document.title = `AutoVibe | ${v.marca} ${v.modelo}`;
    el("mig-nome").textContent = `${v.marca} ${v.modelo}`;
    el("titulo").textContent = `${v.marca} ${v.modelo}`;
    el("selo").innerHTML = BADGE(trocado ? "neutro" : "ok", trocado ? "Trocado" : "Ativo");
    montarCarrossel(el("foto"), el("miniaturas"), v, () => fotosDaGaragem(v.id));

    el("btn-editar").href = `../usuario/editar-veiculo.html?id=${v.id}`;
    el("btn-avaliar").href = `../usuario/nova-avaliacao.html?id=${v.id}`;
    if (trocado) {
      el("btn-editar").hidden = true;
      el("btn-avaliar").hidden = true;
    }

    const ficha = [
      ["Marca", v.marca],
      ["Modelo", v.modelo],
      ["Ano do modelo", v.anoModelo],
      ["Cor", v.cor],
      ["Quilometragem", km(v.km)],
      ["Combustível", v.combustivel],
      ["Câmbio", v.cambio],
      ["Placa", v.placa],
      ["Situação", trocado ? "Trocado" : "Ativo"]
    ];
    el("ficha").innerHTML = `<div class="ficha-grade">${ficha.map(([r]) => `<div class="linha"><span>${r}</span><b></b></div>`).join("")}</div>`;
    el("ficha").querySelectorAll("b").forEach((b, i) => (b.textContent = ficha[i][1]));

    const [problemasResp, manutencoesResp, avaliacoesResp] = await Promise.all([
      AutoVibeAPI.get(`/garagem/${v.id}/problemas`).catch(() => []),
      AutoVibeAPI.get(`/garagem/${v.id}/manutencoes`).catch(() => null),
      AutoVibeAPI.get("/avaliacoes").catch(() => [])
    ]);

    const problemas = Array.isArray(problemasResp) ? problemasResp : [];
    const pend = problemas.filter((p) => p.status === "PENDENTE").length;

    const itensPlano = (manutencoesResp && Array.isArray(manutencoesResp.itensPlano)) ? manutencoesResp.itensPlano : [];
    const atras = itensPlano.filter((s) => s.status === "ATRASADA").length;
    const prox = itensPlano.filter((s) => s.status === "PROXIMA").length;

    const avalsVeiculo = (Array.isArray(avaliacoesResp) ? avaliacoesResp : [])
      .filter((a) => a.veiculoUsuarioId === v.id)
      .sort((a, b) => b.id - a.id);
    const av = avalsVeiculo[0] || null;
    const avValida = av && av.status === "VALIDA";

    const diasCalib = v.dataUltimaCalibragem ? diasDesde(v.dataUltimaCalibragem) : null;
    const lembreteCalib = diasCalib === null || diasCalib > 15;

    el("resumos").innerHTML = [
      resumoCard(
        "Problemas",
        pend ? BADGE("aviso", `${pend} pendente${pend > 1 ? "s" : ""}`) : BADGE("ok", "Nenhum pendente"),
        pend ? "Há reparos pendentes que reduzem o valor da avaliação." : "Nenhum problema pendente registrado.",
        "Ver problemas e peças",
        `../usuario/problemas.html?id=${v.id}`,
        trocado
      ),
      resumoCard(
        "Revisões",
        atras ? BADGE("perigo", `${atras} atrasada${atras > 1 ? "s" : ""}`) : prox ? BADGE("aviso", `${prox} próxima${prox > 1 ? "s" : ""}`) : BADGE("ok", "Em dia"),
        "Plano de manutenção conferido pela quilometragem e data.",
        "Ver revisões",
        `../usuario/revisoes.html?id=${v.id}`,
        trocado
      ),
      resumoCard(
        "Calibragem dos pneus",
        lembreteCalib ? BADGE("aviso", "Calibrar") : BADGE("ok", "Em dia"),
        `Pressão recomendada: ${v.pressaoDianteiraRecomendadaPsi} psi (diant.) / ${v.pressaoTraseiraRecomendadaPsi} psi (tras.).`,
        "Ver calibragem",
        `../usuario/calibragem.html?id=${v.id}`,
        trocado
      ),
      resumoCard(
        "Avaliação",
        avValida ? BADGE("ok", "Válida") : av ? BADGE("neutro", "Expirada") : BADGE("neutro", "Sem avaliação"),
        av ? `Valor avaliado ${brl(av.valorFinal)}, válido até ${dataBR(av.validaAte)}.` : "Solicite uma avaliação para ver o valor e propor trocas.",
        av ? "Ver resultado" : "Solicitar avaliação",
        av ? `../usuario/avaliacao.html?id=${av.id}` : `../usuario/nova-avaliacao.html?id=${v.id}`,
        trocado
      )
    ].join("");
  } catch (erro) {
    el("titulo").textContent = "Veículo não encontrado";
    el("ficha").innerHTML = `<p class="nota-pagina">${erro.message || "Não foi possível carregar os dados do veículo."}</p>`;
  }
}

document.addEventListener("DOMContentLoaded", iniciarDetalheGaragem);
