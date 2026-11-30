/* AutoVibe | Cadastro e edição de veículo da garagem integrado com:
   - GET /marcas e GET /marcas/:id/modelos
   - POST /garagem (tratando RN09 placa duplicada)
   - GET /garagem/:id, PATCH /garagem/:id (tratando RN14 regressão de km)
   - DELETE /garagem/:id (com confirmação antes de excluir) */

const editar = document.body.dataset.modo === "editar";
const f = (id) => el(id);
let veicAtual = null;
let marcasApi = [];
let modelosApi = [];

function opcoesTexto(sel, lista, vazio) {
  sel.innerHTML = (vazio ? `<option value="">${vazio}</option>` : "") +
    lista.map((x) => `<option value="${x}">${x}</option>`).join("");
}

opcoesTexto(f("combustivel"), COMBUSTIVEIS);
opcoesTexto(f("cambio"), CAMBIOS);

const envioFotos = montarEnvioFotos(el("fotos-envio"), []);
const PLACA_REGEX = /^[A-Z]{3}-?\d[A-Z0-9]\d{2}$/;

function erro(id, msg) {
  const c = document.querySelector(`[data-campo="${id}"]`);
  if (!c) return;
  c.classList.toggle("erro", !!msg);
  const ctrl = c.querySelector("input, select");
  if (ctrl) {
    if (msg) ctrl.setAttribute("aria-invalid", "true");
    else ctrl.removeAttribute("aria-invalid");
  }
  const span = c.querySelector(".msg-erro");
  if (span) span.textContent = msg || "";
}

function mostrarAlerta(msg) {
  const alerta = el("alerta");
  if (!alerta) return;
  alerta.textContent = msg || "";
  alerta.classList.toggle("visivel", Boolean(msg));
}

async function carregarMarcasSelect() {
  const selMarca = f("marca");
  try {
    const lista = await AutoVibeAPI.get("/marcas", null, { auth: false });
    marcasApi = (Array.isArray(lista) ? lista : []).filter((m) => m.ativa !== false);
    marcasApi.sort((a, b) => String(a.nome).localeCompare(String(b.nome), "pt-BR"));
    selMarca.innerHTML = `<option value="">Selecione</option>` +
      marcasApi.map((m) => `<option value="${m.id}" data-nome="${m.nome}">${m.nome}</option>`).join("");
  } catch (e) {
    opcoesTexto(selMarca, Object.keys(MODELOS_POR_MARCA), "Selecione");
  }
}

async function carregarModelosSelect(marcaId) {
  const selModelo = f("modelo");
  if (!marcaId) {
    selModelo.innerHTML = `<option value="">Selecione</option>`;
    return;
  }
  try {
    const lista = await AutoVibeAPI.get(`/marcas/${marcaId}/modelos`, null, { auth: false });
    modelosApi = (Array.isArray(lista) ? lista : []).filter((m) => m.ativo !== false);
    modelosApi.sort((a, b) => String(a.nome).localeCompare(String(b.nome), "pt-BR"));
    selModelo.innerHTML = `<option value="">Selecione</option>` +
      modelosApi.map((m) => `<option value="${m.id}" data-nome="${m.nome}">${m.nome}</option>`).join("");
  } catch (e) {
    selModelo.innerHTML = `<option value="">Selecione</option>`;
  }
}

function validar() {
  const e = {};
  const anoMax = new Date().getFullYear() + 1;
  if (!editar) {
    if (!f("marca").value) e.marca = "Selecione a marca.";
    if (!f("modelo").value) e.modelo = "Selecione o modelo.";
    const ano = Number(f("anoModelo").value);
    if (!f("anoModelo").value) e.anoModelo = "Informe o ano do modelo.";
    else if (ano > anoMax) e.anoModelo = `O ano do modelo não pode passar de ${anoMax}.`;
    else if (ano < 1950) e.anoModelo = "Informe um ano a partir de 1950.";
    const placa = f("placa").value.trim().toUpperCase();
    if (!placa) e.placa = "Informe a placa.";
    else if (!PLACA_REGEX.test(placa)) e.placa = "Placa inválida. Use ABC1D23 ou ABC-1234.";
  }
  if (!f("cor").value.trim()) e.cor = "Informe a cor.";
  if (f("km").value === "") e.km = "Informe a quilometragem.";
  else if (Number(f("km").value) < 0) e.km = "A quilometragem não pode ser negativa.";

  ["marca", "modelo", "anoModelo", "placa", "cor", "km"].forEach((id) => erro(id, e[id]));
  return Object.keys(e).length === 0;
}

async function iniciarFormularioVeiculo() {
  await carregarMarcasSelect();

  f("marca").addEventListener("change", () => {
    erro("marca", "");
    carregarModelosSelect(f("marca").value);
  });

  ["modelo", "anoModelo", "placa", "cor", "km"].forEach((id) => {
    const campo = f(id);
    if (campo) {
      campo.addEventListener("input", () => {
        erro(id, "");
        mostrarAlerta("");
      });
    }
  });

  if (editar) {
    const idParam = Number(parametro("id"));
    if (!idParam) {
      window.location.href = "../usuario/garagem.html";
      return;
    }
    try {
      const bruto = await AutoVibeAPI.get(`/garagem/${idParam}`);
      veicAtual = {
        id: bruto.id,
        marcaId: bruto.marcaId,
        marca: bruto.marcaNome || "",
        modeloId: bruto.modeloId,
        modelo: bruto.modeloNome || "",
        anoModelo: bruto.anoModelo,
        placa: bruto.placa,
        cor: bruto.cor,
        km: bruto.quilometragem,
        combustivel: bruto.combustivel,
        cambio: bruto.cambio
      };

      f("marca").innerHTML = `<option value="${veicAtual.marcaId}">${veicAtual.marca}</option>`;
      f("modelo").innerHTML = `<option value="${veicAtual.modeloId}">${veicAtual.modelo}</option>`;
      f("anoModelo").value = veicAtual.anoModelo;
      f("placa").value = veicAtual.placa;
      f("cor").value = veicAtual.cor;
      f("km").value = veicAtual.km;
      if (![...f("combustivel").options].some((o) => o.value === veicAtual.combustivel)) {
        f("combustivel").add(new Option(veicAtual.combustivel, veicAtual.combustivel));
      }
      f("combustivel").value = veicAtual.combustivel;
      if (![...f("cambio").options].some((o) => o.value === veicAtual.cambio)) {
        f("cambio").add(new Option(veicAtual.cambio, veicAtual.cambio));
      }
      f("cambio").value = veicAtual.cambio;

      if (el("sub-edicao")) el("sub-edicao").textContent = `${veicAtual.marca} ${veicAtual.modelo} · ${veicAtual.placa}`;
      if (el("mig-veiculo")) {
        el("mig-veiculo").textContent = `${veicAtual.marca} ${veicAtual.modelo}`;
        el("mig-veiculo").href = `../usuario/veiculo.html?id=${veicAtual.id}`;
      }
      const fotosExistentes = await obterFotosVeiculo("gar", String(veicAtual.id), `${veicAtual.marca} ${veicAtual.modelo}`, bruto.fotoUrl);
      if (!envioFotos.foiAlterado()) {
        envioFotos.definir(fotosExistentes, false);
      }
    } catch (e) {
      mostrarAlerta(e.message || "Não foi possível carregar o veículo para edição.");
    }
  }
}

el("form-veiculo").addEventListener("submit", async (ev) => {
  ev.preventDefault();
  mostrarAlerta("");
  if (!validar()) {
    mostrarAlerta("Corrija os campos destacados para continuar.");
    return;
  }

  const btn = el("form-veiculo").querySelector('button[type="submit"]');
  const txtOrig = btn ? btn.textContent : "Salvar";
  if (btn) { btn.disabled = true; btn.textContent = "Salvando..."; }

  try {
    const fotosSelecionadas = typeof envioFotos.obterAsync === "function"
      ? await envioFotos.obterAsync()
      : envioFotos.obter();

    if (editar && veicAtual) {
      const payload = {
        cor: f("cor").value.trim(),
        quilometragem: Number(f("km").value),
        combustivel: f("combustivel").value,
        cambio: f("cambio").value
      };
      await AutoVibeAPI.patch(`/garagem/${veicAtual.id}`, payload);
      const idStr = String(veicAtual.id);
      if (envioFotos.foiAlterado()) {
        const salvouFoto = gravarFotosEnviadas(idStr, fotosSelecionadas, CHAVE_FOTOS_GARAGEM);
        if (fotosSelecionadas.length > 0 && !salvouFoto) {
          const msgQuota = "Limite de armazenamento do navegador atingido (QuotaExceededError). Remova algumas fotos ou limpe dados antigos.";
          envioFotos.erro(msgQuota);
          throw new Error(msgQuota);
        }
      }
      window.location.href = `../usuario/veiculo.html?id=${idStr}`;
    } else {
      const payload = {
        modeloId: Number(f("modelo").value),
        anoModelo: Number(f("anoModelo").value),
        cor: f("cor").value.trim(),
        quilometragem: Number(f("km").value),
        combustivel: f("combustivel").value,
        cambio: f("cambio").value,
        placa: f("placa").value.trim().toUpperCase().replace("-", "")
      };
      const criado = await AutoVibeAPI.post("/garagem", payload);
      if (criado && criado.id !== undefined && criado.id !== null) {
        const idCriado = String(criado.id);
        if (fotosSelecionadas.length > 0) {
          const salvouFoto = gravarFotosEnviadas(idCriado, fotosSelecionadas, CHAVE_FOTOS_GARAGEM);
          if (!salvouFoto) {
            alert("O veículo foi cadastrado, mas o armazenamento do navegador atingiu o limite de espaço para salvar a foto.");
          }
        }
        window.location.href = `../usuario/veiculo.html?id=${idCriado}`;
      } else {
        window.location.href = "../usuario/garagem.html";
      }
    }
  } catch (err) {
    if (err.codigo === "RN09" || /placa/i.test(err.message)) {
      erro("placa", err.message);
    } else if (err.codigo === "RN14" || /quilometragem|odômetro|menor/i.test(err.message)) {
      erro("km", err.message);
    }
    mostrarAlerta(err.message || "Não foi possível salvar o veículo.");
    if (btn) { btn.disabled = false; btn.textContent = txtOrig; }
  }
});

const botaoExcluir = el("excluir");
if (botaoExcluir) {
  botaoExcluir.addEventListener("click", async () => {
    if (!veicAtual) return;
    if (!confirm(`Excluir ${veicAtual.marca} ${veicAtual.modelo} (${veicAtual.placa})? Esta ação não pode ser desfeita.`)) return;
    try {
      await AutoVibeAPI.delete(`/garagem/${veicAtual.id}`);
      gravarFotosEnviadas(veicAtual.id, [], CHAVE_FOTOS_GARAGEM);
      window.location.href = "../usuario/garagem.html";
    } catch (err) {
      mostrarAlerta(err.message || "Não foi possível excluir o veículo.");
    }
  });
}

document.addEventListener("DOMContentLoaded", iniciarFormularioVeiculo);
