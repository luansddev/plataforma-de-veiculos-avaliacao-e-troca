/* AutoVibe | Cadastro e edição de veículo */
const editar = document.body.dataset.modo === "editar";
const veic = editar ? veiculoDaGaragem() : null;
const f = (id) => el(id);
function opcoes(sel, lista, vazio) { sel.innerHTML = (vazio ? `<option value="">${vazio}</option>` : "") + lista.map((x) => `<option>${x}</option>`).join(""); }
opcoes(f("marca"), Object.keys(MODELOS_POR_MARCA), "Selecione");
function modelos() { opcoes(f("modelo"), MODELOS_POR_MARCA[f("marca").value] || [], "Selecione"); }
f("marca").addEventListener("change", modelos);
opcoes(f("combustivel"), COMBUSTIVEIS); opcoes(f("cambio"), CAMBIOS);

if (editar) {
  f("marca").value = veic.marca; modelos();
  if (![...f("modelo").options].some((o) => o.value === veic.modelo)) f("modelo").add(new Option(veic.modelo, veic.modelo));
  f("modelo").value = veic.modelo;
  f("anoModelo").value = veic.anoModelo; f("placa").value = veic.placa; f("cor").value = veic.cor;
  f("km").value = veic.km; f("combustivel").value = veic.combustivel; f("cambio").value = veic.cambio;
  el("sub-edicao").textContent = `${veic.marca} ${veic.modelo} · ${veic.placa}`;
  el("mig-veiculo").textContent = `${veic.marca} ${veic.modelo}`; el("mig-veiculo").href = `../usuario/veiculo.html?id=${veic.id}`;
}
const envioFotos = montarEnvioFotos(el("fotos-envio"), []);
if (editar) fotosDaGaragem(veic.id).then((l) => envioFotos.definir(l));
const PLACA = /^[A-Z]{3}-?\d[A-Z0-9]\d{2}$/;
function erro(id, msg) {
  const c = document.querySelector(`[data-campo="${id}"]`);
  c.classList.toggle("erro", !!msg); c.querySelector(".msg-erro").textContent = msg || "";
}
function validar() {
  const e = {}, anoMax = 2027;
  if (!f("marca").value) e.marca = "Selecione a marca.";
  if (!f("modelo").value) e.modelo = "Selecione o modelo.";
  const ano = Number(f("anoModelo").value);
  if (!f("anoModelo").value) e.anoModelo = "Informe o ano do modelo.";
  else if (ano > anoMax) e.anoModelo = `O ano do modelo não pode passar de ${anoMax}.`;
  else if (ano < 1950) e.anoModelo = "Informe um ano a partir de 1950.";
  const placa = f("placa").value.trim().toUpperCase();
  if (!placa) e.placa = "Informe a placa.";
  else if (!PLACA.test(placa)) e.placa = "Placa inválida. Use ABC1D23 ou ABC-1234.";
  else if (!editar && garagem().some((v) => v.placa.replace("-", "") === placa.replace("-", ""))) e.placa = "Já existe um veículo com esta placa.";
  if (!f("cor").value.trim()) e.cor = "Informe a cor.";
  if (f("km").value === "") e.km = "Informe a quilometragem.";
  else if (Number(f("km").value) < 0) e.km = "A quilometragem não pode ser negativa.";
  ["marca", "modelo", "anoModelo", "placa", "cor", "km"].forEach((id) => erro(id, e[id]));
  return Object.keys(e).length === 0;
}
function avisoFotos() {
  const alerta = el("alerta"); alerta.textContent = "O navegador não tem espaço para guardar tantas fotos. Remova algumas e salve de novo."; alerta.classList.add("visivel");
}
el("form-veiculo").addEventListener("submit", (ev) => {
  ev.preventDefault();
  const alerta = el("alerta");
  if (!validar()) { alerta.textContent = "Corrija os campos destacados para continuar."; alerta.classList.add("visivel"); return; }
  alerta.classList.remove("visivel");
  const lista = garagem();
  const dados = { cor: f("cor").value.trim(), km: Number(f("km").value), combustivel: f("combustivel").value, cambio: f("cambio").value };
  if (editar) {
    if (!gravarFotosEnviadas(veic.id, envioFotos.obter(), CHAVE_FOTOS_GARAGEM)) return avisoFotos();
    Object.assign(lista.find((v) => v.id === veic.id), dados);
    salvarGaragem(lista); location.href = `../usuario/veiculo.html?id=${veic.id}`;
  } else {
    if (lista.filter((v) => v.status === "ATIVO").length >= parametros().maxVeiculos) { alerta.textContent = "Você já tem 10 veículos ativos, que é o limite."; alerta.classList.add("visivel"); return; }
    const id = Math.max(0, ...lista.map((v) => v.id)) + 1;
    if (!gravarFotosEnviadas(id, envioFotos.obter(), CHAVE_FOTOS_GARAGEM)) return avisoFotos();
    lista.push({ id, marca: f("marca").value, modelo: f("modelo").value, anoModelo: Number(f("anoModelo").value), placa: f("placa").value.trim().toUpperCase(), status: "ATIVO", alertas: [], ...dados });
    salvarGaragem(lista); location.href = `../usuario/veiculo.html?id=${id}`;
  }
});
const botaoExcluir = el("excluir");
if (botaoExcluir) botaoExcluir.addEventListener("click", () => {
  if (!confirm(`Excluir ${veic.marca} ${veic.modelo} (${veic.placa})? Esta ação não pode ser desfeita.`)) return;
  gravarFotosEnviadas(veic.id, [], CHAVE_FOTOS_GARAGEM);
  const lista = garagem().filter((v) => v.id !== veic.id);
  salvarGaragem(lista.length ? lista : []); location.href = "../usuario/garagem.html";
});
