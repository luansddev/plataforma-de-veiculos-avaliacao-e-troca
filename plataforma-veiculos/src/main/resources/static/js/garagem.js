/* AutoVibe | Minha garagem integrada com GET /garagem */

let filtro = "todos";
let veiculosGaragem = [];

function normalizarVeiculoUsuario(v) {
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
    quilometragem: v.quilometragem !== undefined && v.quilometragem !== null ? Number(v.quilometragem) : Number(v.km || 0),
    combustivel: v.combustivel || "",
    cambio: v.cambio || "",
    placa: v.placa || "",
    fotoUrl: v.fotoUrl || null,
    status: v.status || "ATIVO"
  };
}

function desenhar() {
  const todos = veiculosGaragem;
  const cont = {
    todos: todos.length,
    ATIVO: todos.filter((v) => v.status === "ATIVO").length,
    TROCADO: todos.filter((v) => v.status === "TROCADO").length
  };
  document.querySelectorAll("#abas .aba").forEach((b) => {
    const f = b.dataset.filtro;
    const nome = { todos: "Todos", ATIVO: "Ativos", TROCADO: "Trocados" }[f];
    b.innerHTML = `${nome} <span class="contagem">${cont[f]}</span>`;
    b.setAttribute("aria-selected", String(f === filtro));
  });

  const lista = todos.filter((v) => filtro === "todos" || v.status === filtro);
  const grade = el("grade");
  grade.replaceChildren();

  if (!lista.length) {
    grade.innerHTML = `<div class="card card-pad" style="grid-column:1/-1"><p class="nota-pagina" style="margin:0">Nenhum veículo nesta lista. Clique em <b>Cadastrar veículo</b> para adicionar seu carro à garagem.</p></div>`;
    return;
  }

  lista.forEach((v) => {
    const trocado = v.status === "TROCADO";
    const c = document.createElement("article");
    c.className = "card g-card" + (trocado ? " trocado" : "");
    c.innerHTML = `<div class="g-foto">${SVG_CARRO(120, 2.2, trocado ? "#A3A9B3" : "#C9A24B")}${BADGE(trocado ? "neutro" : "ok", trocado ? "Trocado" : "Ativo")}</div>
      <div class="g-corpo"><span class="g-nome"></span><span class="g-meta"></span><span class="g-placa"></span>
      <div class="g-acoes"><a class="btn btn-sm btn-primario" href="../usuario/veiculo.html?id=${v.id}">Ver detalhes</a>${trocado ? "" : `<a class="btn btn-sm btn-contorno" href="../usuario/editar-veiculo.html?id=${v.id}">Editar</a>`}</div></div>`;
    anexarFotoGaragem(c.querySelector(".g-foto"), v);
    c.querySelector(".g-nome").textContent = `${v.marca} ${v.modelo}`;
    c.querySelector(".g-meta").textContent = `${v.anoModelo} · ${km(v.km)} · ${v.combustivel} · ${v.cambio}`;
    c.querySelector(".g-placa").innerHTML = PLACA_HTML(v.placa);
    grade.appendChild(c);
  });
}

async function iniciarGaragem() {
  const grade = el("grade");
  if (grade) grade.innerHTML = `<p class="nota-pagina">Carregando veículos da sua garagem...</p>`;

  try {
    const resp = await AutoVibeAPI.get("/garagem");
    veiculosGaragem = (Array.isArray(resp) ? resp : []).map(normalizarVeiculoUsuario).filter(Boolean);
    salvarGaragem(veiculosGaragem);
    desenhar();
  } catch (erro) {
    if (grade) {
      grade.innerHTML = `<div class="card card-pad"><p class="nota-pagina">${erro.message || "Erro ao carregar a garagem."}</p></div>`;
    }
  }
}

document.getElementById("abas").addEventListener("click", (e) => {
  const b = e.target.closest(".aba");
  if (!b) return;
  filtro = b.dataset.filtro;
  desenhar();
});

document.addEventListener("DOMContentLoaded", iniciarGaragem);
