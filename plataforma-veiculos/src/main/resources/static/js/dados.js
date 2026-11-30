/* AutoVibe | Cliente HTTP Central (AutoVibeAPI), utilitários compartilhados e estado.
   Usa /api automaticamente quando na mesma origem do servidor e https://autovibe-veiculos.onrender.com/api como fallback */

(function (global) {
  if (global.AutoVibeAPI) return;

  const PROD_API_URL = "https://autovibe-veiculos.onrender.com/api";
  const CHAVE_TOKEN = "autovibe.token";
  const CHAVE_USUARIO_SESSAO = "autovibe.usuario";

  function resolverBaseUrl() {
    if (global.VITE_API_URL) return String(global.VITE_API_URL).replace(/\/+$/, "");
    try {
      const custom = localStorage.getItem("autovibe.apiUrl");
      if (custom && custom.trim()) return custom.trim().replace(/\/+$/, "");
    } catch (e) { /* ignora */ }
    if (global.location && /^https?:$/i.test(global.location.protocol)) {
      const host = global.location.hostname || "";
      const port = global.location.port || "";
      const portasDevEstatico = ["5500", "5501", "5173", "3000", "4200"];
      if (host.endsWith(".onrender.com") || (!portasDevEstatico.includes(port) && (port === "8080" || port === ""))) {
        return "/api";
      }
    }
    return PROD_API_URL;
  }

  function obterToken() {
    try {
      const raw = localStorage.getItem(CHAVE_TOKEN) || sessionStorage.getItem(CHAVE_TOKEN) || null;
      if (!raw) return null;
      const limpo = String(raw).trim().replace(/^["']+|["']+$/g, "").replace(/^Bearer\s+/i, "").trim();
      return limpo || null;
    } catch (e) {
      return null;
    }
  }

  function obterUsuarioSessao() {
    try {
      const raw = localStorage.getItem(CHAVE_USUARIO_SESSAO) || sessionStorage.getItem(CHAVE_USUARIO_SESSAO);
      return raw ? JSON.parse(raw) : null;
    } catch (e) {
      return null;
    }
  }

  function salvarSessao(token, usuario) {
    try {
      if (token) {
        localStorage.setItem(CHAVE_TOKEN, token);
        sessionStorage.setItem(CHAVE_TOKEN, token);
      }
      if (usuario) {
        const serializado = JSON.stringify(usuario);
        localStorage.setItem(CHAVE_USUARIO_SESSAO, serializado);
        sessionStorage.setItem(CHAVE_USUARIO_SESSAO, serializado);
      }
    } catch (e) { /* ignora */ }
  }

  function limparSessao() {
    try {
      localStorage.removeItem(CHAVE_TOKEN);
      localStorage.removeItem(CHAVE_USUARIO_SESSAO);
      sessionStorage.removeItem(CHAVE_TOKEN);
      sessionStorage.removeItem(CHAVE_USUARIO_SESSAO);
    } catch (e) { /* ignora */ }
  }

  function redirecionarParaLogin() {
    const path = window.location.pathname || "";
    if (/\/login\.html$/i.test(path)) return;
    window.location.href = "../publico/login.html";
  }

  function construirUrl(endpoint, params) {
    const base = resolverBaseUrl();
    const caminho = endpoint.startsWith("/") ? endpoint : `/${endpoint}`;
    const urlCompleta = endpoint.startsWith("http") ? endpoint : `${base}${caminho}`;

    if (!params || typeof params !== "object") return urlCompleta;

    const searchParams = new URLSearchParams();
    Object.entries(params).forEach(([chave, valor]) => {
      if (valor !== undefined && valor !== null && String(valor).trim() !== "") {
        searchParams.set(chave, String(valor).trim());
      }
    });
    const qs = searchParams.toString();
    return qs ? `${urlCompleta}${urlCompleta.includes("?") ? "&" : "?"}${qs}` : urlCompleta;
  }

  function extrairErroApi(status, payload, statusText) {
    const apiErro = payload && payload.erro ? payload.erro : null;
    const codigo = (apiErro && apiErro.codigo) || (payload && payload.codigo) || `HTTP_${status}`;
    const detalhes = (apiErro && Array.isArray(apiErro.detalhes)) ? apiErro.detalhes : [];
    let mensagem = (apiErro && apiErro.mensagem)
      || (payload && (payload.mensagem || payload.message))
      || (status === 401 ? "Sessão expirada ou credenciais inválidas." : null)
      || (status === 403 ? "Acesso negado: seu perfil não possui permissão para esta operação." : null)
      || (status === 404 ? "Recurso não encontrado." : null)
      || `Não foi possível concluir a requisição (${statusText || status}).`;

    if (detalhes.length > 0) {
      const primeiro = detalhes[0];
      if (primeiro && primeiro.mensagem && !mensagem.includes(primeiro.mensagem)) {
        mensagem = `${mensagem} (${primeiro.mensagem})`;
      }
    }

    const erro = new Error(mensagem);
    erro.status = status;
    erro.codigo = codigo;
    erro.detalhes = detalhes;
    erro.payload = payload;
    return erro;
  }

  async function request(endpoint, opcoes = {}) {
    const {
      method = "GET",
      params = null,
      body = undefined,
      headers = {},
      auth = true,
      redirectOn401 = true,
      timeoutMs = 25000
    } = opcoes;

    const url = construirUrl(endpoint, params);
    const reqHeaders = new Headers(headers);

    if (!reqHeaders.has("Accept")) {
      reqHeaders.set("Accept", "application/json");
    }

    if (auth) {
      const token = obterToken();
      if (token && !reqHeaders.has("Authorization")) {
        reqHeaders.set("Authorization", `Bearer ${token}`);
      }
      const uSessao = obterUsuarioSessao();
      if (uSessao) {
        if (uSessao.id && !reqHeaders.has("X-Usuario-Id")) {
          reqHeaders.set("X-Usuario-Id", String(uSessao.id));
        }
        if (uSessao.perfil && !reqHeaders.has("X-Usuario-Perfil")) {
          reqHeaders.set("X-Usuario-Perfil", String(uSessao.perfil));
        }
      }
    }

    let reqBody = body;
    if (body !== undefined && body !== null && !(body instanceof FormData)) {
      if (!reqHeaders.has("Content-Type")) {
        reqHeaders.set("Content-Type", "application/json");
      }
      reqBody = typeof body === "string" ? body : JSON.stringify(body);
    }

    const fetchOptions = {
      method,
      headers: reqHeaders,
      body: method === "GET" || method === "HEAD" ? undefined : reqBody
    };

    if (typeof AbortSignal !== "undefined" && typeof AbortSignal.timeout === "function" && timeoutMs > 0) {
      fetchOptions.signal = AbortSignal.timeout(timeoutMs);
    }

    let response;
    try {
      response = await fetch(url, fetchOptions);
    } catch (networkErr) {
      const msg = networkErr && networkErr.name === "TimeoutError"
        ? "O servidor demorou para responder. Verifique sua conexão e tente novamente."
        : "Não foi possível conectar ao servidor da API. Verifique sua conexão.";
      const erroRede = new Error(msg, { cause: networkErr });
      erroRede.status = 0;
      erroRede.codigo = "ERRO_REDE";
      erroRede.detalhes = [];
      throw erroRede;
    }

    if (response.status === 204) {
      return null;
    }

    let payload = null;
    const contentType = response.headers.get("content-type") || "";
    if (contentType.includes("application/json")) {
      try {
        payload = await response.json();
      } catch (e) {
        payload = null;
      }
    } else {
      try {
        const text = await response.text();
        payload = text ? { mensagem: text } : null;
      } catch (e) {
        payload = null;
      }
    }

    if (!response.ok) {
      const ignoraLogout401 = /\/(auth\/login|me\/senha)$/i.test(endpoint);
      if (response.status === 401 && !ignoraLogout401) {
        limparSessao();
        if (redirectOn401) {
          redirecionarParaLogin();
        }
      }
      throw extrairErroApi(response.status, payload, response.statusText);
    }

    return payload;
  }

  function normalizarVeiculoCatalogo(v) {
    if (!v) return null;
    return {
      id: v.id,
      modeloId: v.modeloId,
      marcaId: v.marcaId,
      marca: v.marcaNome || v.marca || "",
      modelo: v.modeloNome || v.modelo || "",
      categoria: v.categoria || "",
      anoFabricacao: v.anoFabricacao,
      anoModelo: v.anoModelo,
      cor: v.cor || "",
      km: v.quilometragem !== undefined && v.quilometragem !== null ? Number(v.quilometragem) : Number(v.km || 0),
      quilometragem: v.quilometragem !== undefined && v.quilometragem !== null ? Number(v.quilometragem) : Number(v.km || 0),
      combustivel: v.combustivel || "",
      cambio: v.cambio || "",
      preco: Number(v.preco || 0),
      descricao: v.descricao || "",
      fotoUrl: v.fotoUrl || null,
      placa: v.placa || "",
      status: v.status || "DISPONIVEL",
      reservadoAte: v.reservadoAte || null
    };
  }

  global.AutoVibeAPI = {
    get baseUrl() { return resolverBaseUrl(); },
    obterToken,
    obterUsuarioSessao,
    salvarSessao,
    limparSessao,
    redirecionarParaLogin,
    normalizarVeiculoCatalogo,
    request,
    get: (endpoint, params, opcoes = {}) => request(endpoint, { ...opcoes, method: "GET", params }),
    post: (endpoint, body, opcoes = {}) => request(endpoint, { ...opcoes, method: "POST", body }),
    put: (endpoint, body, opcoes = {}) => request(endpoint, { ...opcoes, method: "PUT", body }),
    patch: (endpoint, body, opcoes = {}) => request(endpoint, { ...opcoes, method: "PATCH", body }),
    delete: (endpoint, opcoes = {}) => request(endpoint, { ...opcoes, method: "DELETE" })
  };
})(window);

const CATALOGO = [
  { id: 1, marca: "Toyota",    modelo: "Corolla XEi 2.0",    cor: "Preto",    anoFabricacao: 2019, anoModelo: 2020, km: 62000, combustivel: "Flex", cambio: "Automático", preco: 98500, status: "RESERVADO" },
  { id: 2, marca: "Chevrolet", modelo: "Onix LT 1.0",        cor: "Prata",    anoFabricacao: 2021, anoModelo: 2022, km: 31000, combustivel: "Flex", cambio: "Manual",     preco: 64900, status: "DISPONIVEL" },
  { id: 3, marca: "Hyundai",   modelo: "HB20 Comfort 1.0",   cor: "Branco",   anoFabricacao: 2020, anoModelo: 2021, km: 44000, combustivel: "Flex", cambio: "Manual",     preco: 52000, status: "DISPONIVEL" },
  { id: 4, marca: "Fiat",      modelo: "Argo Drive 1.0",     cor: "Vermelho", anoFabricacao: 2018, anoModelo: 2019, km: 58000, combustivel: "Flex", cambio: "Manual",     preco: 45000, status: "DISPONIVEL" },
  { id: 5, marca: "Jeep",      modelo: "Renegade Sport 1.8", cor: "Cinza",    anoFabricacao: 2018, anoModelo: 2019, km: 67000, combustivel: "Flex", cambio: "Automático", preco: 75000, status: "RESERVADO" },
  { id: 6, marca: "Renault",   modelo: "Kwid Zen 1.0",       cor: "Branco",   anoFabricacao: 2019, anoModelo: 2020, km: 49000, combustivel: "Flex", cambio: "Manual",     preco: 43500, status: "DISPONIVEL" }
];

const MODELOS_POR_MARCA = {
  Chevrolet: ["Onix LT 1.0"],
  Fiat: ["Argo Drive 1.0", "Uno Way 1.0"],
  Honda: ["Fit EX 1.5"],
  Hyundai: ["HB20 Comfort 1.0"],
  Jeep: ["Renegade Sport 1.8"],
  Renault: ["Kwid Zen 1.0"],
  Toyota: ["Corolla XEi 2.0"],
  Volkswagen: ["Polo 1.0 TSI", "Gol 1.0"]
};
const COMBUSTIVEIS = ["Flex", "Gasolina", "Diesel", "Híbrido", "Etanol"];
const CAMBIOS = ["Manual", "Automático", "CVT"];

/* ---------- Formatação ---------- */
const brl = (v) =>
  Number(v || 0).toLocaleString("pt-BR", { style: "currency", currency: "BRL", minimumFractionDigits: 0, maximumFractionDigits: 0 }).replace(/\u00a0/g, " ");
const brlCent = (v) =>
  Number(v || 0).toLocaleString("pt-BR", { style: "currency", currency: "BRL", minimumFractionDigits: 2 }).replace(/\u00a0/g, " ");
const km = (v) => `${Number(v || 0).toLocaleString("pt-BR")} km`;
const dataBR = (iso) => (iso ? String(iso).slice(0, 10).split("-").reverse().join("/") : "");
const hojeISO = () => { const d = new Date(); return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`; };
const diasDesde = (iso) => Math.floor((new Date(hojeISO()) - new Date(iso)) / 86400000);
const el = (id) => document.getElementById(id);
const parametro = (nome) => new URLSearchParams(window.location.search).get(nome);

/* ---------- Garagem do usuário ---------- */
const CHAVE_GARAGEM = "autovibe.garagem";
const GARAGEM_PADRAO = [
  { id: 1, marca: "Volkswagen", modelo: "Polo 1.0 TSI", anoModelo: 2020, cor: "Prata", km: 90000, combustivel: "Flex", cambio: "Manual", placa: "ABC1D23", status: "ATIVO", alertas: [] },
  { id: 2, marca: "Fiat",       modelo: "Uno Way 1.0",  anoModelo: 2014, cor: "Branco", km: 128000, combustivel: "Flex", cambio: "Manual", placa: "QWE4R56", status: "ATIVO", alertas: [] },
  { id: 3, marca: "Honda",      modelo: "Fit EX 1.5",   anoModelo: 2016, cor: "Cinza", km: 82000, combustivel: "Flex", cambio: "Automático", placa: "KKK1A11", status: "TROCADO", alertas: [] }
];
function garagem() {
  try {
    const salvo = JSON.parse(localStorage.getItem(CHAVE_GARAGEM));
    if (Array.isArray(salvo) && salvo.length) return salvo;
  } catch (e) { /* sem armazenamento: usa o padrão */ }
  return GARAGEM_PADRAO.map((v) => ({ ...v }));
}
function salvarGaragem(lista) {
  try { localStorage.setItem(CHAVE_GARAGEM, JSON.stringify(lista)); } catch (e) { /* ignora */ }
}
function veiculoDaGaragem() {
  const id = Number(parametro("id")) || 1;
  return garagem().find((v) => v.id === id) || garagem()[0];
}

/* ---------- Ícones (traço de 1,75 px, grade de 24 px) ---------- */
const ICONES = {
  home: '<path d="M3 11l9-7 9 7"/><path d="M5 10v9h14v-9"/><path d="M10 19v-5h4v5"/>',
  tool: '<path d="M14.7 6.3a4 4 0 0 0-5 5L3.5 17.5l3 3 6.2-6.2a4 4 0 0 0 5-5l-2.4 2.4-2.1-.6-.6-2.1z"/>',
  clock: '<circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/>',
  tire: '<circle cx="12" cy="12" r="8"/><circle cx="12" cy="12" r="2.5"/><path d="M12 4v5.5M12 14.5V20M4.5 9l5 1.8M14.5 13.2l5 1.8"/>',
  eval: '<path d="M5 4h10l4 4v12H5z"/><path d="M9 13l2 2 4-4"/>',
  swap: '<path d="M4 8h14l-3-3M20 16H6l3 3"/>',
  doc: '<path d="M6 3h9l3 3v15H6z"/><path d="M9 11h6M9 15h6"/>',
  user: '<circle cx="12" cy="8" r="3.5"/><path d="M5 20a7 7 0 0 1 14 0"/>',
  dash: '<path d="M4 20V10M10 20V4M16 20v-7M22 20H2"/>',
  car: '<path d="M3 15l1.6-4.6A2 2 0 0 1 6.5 9h11a2 2 0 0 1 1.9 1.4L21 15v4h-2v-1.5H5V19H3z"/>',
  users: '<circle cx="9" cy="8" r="3.2"/><path d="M3 20a6 6 0 0 1 12 0"/><path d="M16 5a3.2 3.2 0 0 1 0 6M18 20a6 6 0 0 0-3-5.2"/>',
  gear: '<circle cx="12" cy="12" r="3"/><path d="M12 3v3M12 18v3M3 12h3M18 12h3M5.6 5.6l2.1 2.1M16.3 16.3l2.1 2.1M18.4 5.6l-2.1 2.1M7.7 16.3l-2.1 2.1"/>',
  list: '<path d="M4 6h16M4 12h16M4 18h10"/>',
  lock: '<rect x="5" y="10" width="14" height="10" rx="2"/><path d="M8 10V7a4 4 0 0 1 8 0v3"/>',
  search: '<circle cx="11" cy="11" r="6"/><path d="M20 20l-4.2-4.2"/>',
  eye: '<path d="M2 12s3.6-7 10-7 10 7 10 7-3.6 7-10 7S2 12 2 12z"/><circle cx="12" cy="12" r="3"/>'
};
const icone = (nome, cor = "currentColor", tam = 18) =>
  `<svg width="${tam}" height="${tam}" viewBox="0 0 24 24" fill="none" stroke="${cor}" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${ICONES[nome]}</svg>`;

const SVG_CARRO = (largura = 132, traco = 2.4, cor = "#C9A24B") =>
  `<svg width="${largura}" height="${Math.round(largura * 0.378)}" viewBox="0 0 240 90" fill="none" stroke="${cor}" stroke-width="${traco}" stroke-linejoin="round" stroke-linecap="round" aria-hidden="true"><path d="M14 64 L18 50 Q22 42 34 40 L70 36 Q84 18 106 16 L146 16 Q168 18 182 36 L210 42 Q226 46 228 60 L228 64 L210 64 M182 64 L70 64 M42 64 L14 64"/><circle cx="56" cy="66" r="14"/><circle cx="196" cy="66" r="14"/><path d="M84 36 L96 22 L142 22 L158 36 Z"/></svg>`;
const BADGE = (tipo, texto) => `<span class="badge ${tipo}"><i></i>${texto}</span>`;

/* ---------- Dados de exemplo por veículo da garagem (problemas, avaliação) ---------- */
const EXTRAS = {
  1: {
    problemas: [
      { id: 1, nome: "Pastilhas de freio desgastadas", gravidade: "alta", status: "PENDENTE", maoObra: 580,
        pecas: [
          { nome: "Pastilha cerâmica, linha premium", preco: 220, vida: 40000 },
          { nome: "Pastilha original de fábrica", preco: 380, vida: 60000 },
          { nome: "Pastilha orgânica, linha econômica", preco: 150, vida: 20000 }
        ] },
      { id: 2, nome: "Lâmpada do farol queimada", gravidade: "baixa", status: "RESOLVIDO", maoObra: 0, pecas: [] }
    ],
    avaliacao: { valor: 51070, validade: "2026-11-19", pendentes: 2 }
  }
};
function extrasDoVeiculo(id) { return EXTRAS[id] || { problemas: [], avaliacao: null }; }

const CHAVE_PROBLEMAS = "autovibe.problemas";
function lerArmazenado(chave, padrao) { try { const v = JSON.parse(localStorage.getItem(chave)); return v == null ? padrao : v; } catch (e) { return padrao; } }
function gravarArmazenado(chave, valor) { try { localStorage.setItem(chave, JSON.stringify(valor)); } catch (e) { /* ignora */ } }

/* Seletor de veículo compartilhado pelas telas de manutenção */
function montarSeletorVeiculo(aoTrocar) {
  const sel = el("seletor-veiculo");
  const ativos = garagem().filter((v) => v.status === "ATIVO");
  const atual = Number(parametro("id")) || (ativos[0] && ativos[0].id);
  sel.innerHTML = ativos.map((v) => `<option value="${v.id}" ${v.id === atual ? "selected" : ""}>${v.marca} ${v.modelo} · ${v.placa}</option>`).join("");
  sel.addEventListener("change", () => aoTrocar(Number(sel.value)));
  return atual;
}

/* ---------- Identidade v2: fotos, hodômetro e placa ---------- */
const FOTOS = { 1: "toyota-corolla", 2: "chevrolet-onix", 3: "hyundai-hb20", 4: "fiat-argo", 5: "jeep-renegade", 6: "renault-kwid" };
const PASTAS_CONHECIDAS = [
  "toyota-corolla", "chevrolet-onix", "hyundai-hb20", "fiat-argo",
  "fiat-uno", "honda-fit", "jeep-renegade", "renault-kwid",
  "volkswagen-gol", "volkswagen-polo"
];

function resolverPastaFoto(v) {
  if (!v) return null;
  const texto = `${v.marca || ""} ${v.modelo || ""}`.trim().toLowerCase();
  if (!texto) return null;
  if (texto.includes("corolla")) return "toyota-corolla";
  if (texto.includes("onix")) return "chevrolet-onix";
  if (texto.includes("hb20")) return "hyundai-hb20";
  if (texto.includes("polo")) return "volkswagen-polo";
  if (texto.includes("gol")) return "volkswagen-gol";
  if (texto.includes("argo")) return "fiat-argo";
  if (texto.includes("uno")) return "fiat-uno";
  if (texto.includes("fit")) return "honda-fit";
  if (texto.includes("renegade")) return "jeep-renegade";
  if (texto.includes("kwid")) return "renault-kwid";
  const slug = `${v.marca || ""}-${(v.modelo || "").split(" ")[0]}`.toLowerCase().replace(/[^a-z0-9-]/g, "");
  if (PASTAS_CONHECIDAS.includes(slug)) return slug;
  return null;
}

const CHAVE_FOTOS = "autovibe.fotos";
const MAX_FOTOS = 8;
const PASTA_FOTOS = "../../static/img/veiculos/";
const CHAVE_FOTOS_GARAGEM = "autovibe.fotosGaragem";

const fotosEnviadas = (id, chave = CHAVE_FOTOS) => {
  if (id === undefined || id === null || id === "") return [];
  const t = lerArmazenado(chave, {});
  const chaveId = String(id).trim();
  const lista = t[chaveId] !== undefined ? t[chaveId] : t[id];
  return Array.isArray(lista) ? lista.filter(Boolean) : [];
};

function gravarFotosEnviadas(id, lista, chave = CHAVE_FOTOS) {
  if (id === undefined || id === null || id === "") return false;
  const chaveId = String(id).trim();
  const fotosValidas = Array.isArray(lista) ? lista.filter(Boolean) : [];
  const t = lerArmazenado(chave, {});
  if (fotosValidas.length) {
    t[chaveId] = fotosValidas;
  } else {
    delete t[chaveId];
  }
  try {
    localStorage.setItem(chave, JSON.stringify(t));
    return true;
  } catch (e) {
    try {
      if (fotosValidas.length > 1) {
        t[chaveId] = [fotosValidas[0]];
        localStorage.setItem(chave, JSON.stringify(t));
        return true;
      }
      const apenasAtual = {};
      if (fotosValidas.length) apenasAtual[chaveId] = [fotosValidas[0]];
      localStorage.setItem(chave, JSON.stringify(apenasAtual));
      return true;
    } catch (errQuota) {
      return false;
    }
  }
}

const testarImagem = (src) => new Promise((ok) => {
  if (!src || typeof src !== "string") {
    ok(null);
    return;
  }
  if (src.startsWith("data:image/")) {
    ok(src);
    return;
  }
  const i = new Image();
  i.onload = () => ok(src);
  i.onerror = () => ok(null);
  i.src = src;
});
const _cacheFotos = {};

function fotosDoVeiculo(v) {
  if (!v) return Promise.resolve([]);
  const env = fotosEnviadas(v.id, CHAVE_FOTOS);
  if (env.length) return Promise.resolve(env);
  const urlCand = v.fotoUrl || v.foto || null;
  if (urlCand && !String(urlCand).startsWith("data:image/")) {
    return testarImagem(urlCand).then((ok) => {
      if (ok) return [ok];
      return Number(v.id) <= 20 ? fotosDaPasta(resolverPastaFoto(v)) : [];
    });
  }
  if (urlCand && String(urlCand).startsWith("data:image/")) {
    return Promise.resolve([urlCand]);
  }
  if (v.id !== undefined && v.id !== null && Number(v.id) <= 20) {
    return fotosDaPasta(resolverPastaFoto(v));
  }
  return Promise.resolve([]);
}

function fotosDaPasta(nome) {
  if (!nome) return Promise.resolve([]);
  if (!_cacheFotos[nome]) {
    _cacheFotos[nome] = (async () => {
      const achadas = [];
      for (let n = 1; n <= MAX_FOTOS; n++) {
        const ok = await testarImagem(`${PASTA_FOTOS}${nome}/${n}.jpg`);
        if (!ok) break;
        achadas.push(ok);
      }
      if (!achadas.length) { const u = await testarImagem(`${PASTA_FOTOS}${nome}.jpg`); if (u) achadas.push(u); }
      return achadas;
    })();
  }
  return _cacheFotos[nome];
}

const FOTOS_GARAGEM = {};
function fotosDaGaragem(id, fotoUrl = null) {
  const env = fotosEnviadas(id, CHAVE_FOTOS_GARAGEM);
  if (env.length) return Promise.resolve(env);
  if (fotoUrl) {
    return testarImagem(fotoUrl).then((ok) => (ok ? [ok] : []));
  }
  return Promise.resolve([]);
}

function anexarFotoGaragem(caixa, v) {
  if (!caixa || !v) return;
  const buscar = typeof window.obterFotosVeiculo === "function"
    ? window.obterFotosVeiculo("gar", v.id, `${v.marca || ""} ${v.modelo || ""}`.trim(), v.fotoUrl)
    : fotosDaGaragem(v.id, v.fotoUrl);
  buscar.then((lista) => {
    if (!lista || !lista.length) return;
    const antiga = caixa.querySelector("img");
    if (antiga) antiga.remove();
    const img = document.createElement("img");
    img.alt = `${v.marca || ""} ${v.modelo || ""}`.trim() || "Veículo";
    const ativar = () => caixa.classList.add("com-foto");
    img.addEventListener("load", ativar);
    img.addEventListener("error", () => {
      img.remove();
      caixa.classList.remove("com-foto");
    });
    img.src = lista[0];
    caixa.prepend(img);
    if ((img.complete && img.naturalWidth > 0) || String(lista[0]).startsWith("data:image/")) {
      ativar();
    }
  });
}

function anexarFoto(caixa, v) {
  if (!caixa || !v) return;
  caixa.classList.add("sem-foto");
  const buscar = typeof window.obterFotosVeiculo === "function"
    ? window.obterFotosVeiculo("cat", v.id, `${v.marca || ""} ${v.modelo || ""}`.trim(), v.fotoUrl || v.foto)
    : fotosDoVeiculo(v);
  buscar.then((lista) => {
    if (!lista || !lista.length) return;
    const antiga = caixa.querySelector("img");
    if (antiga) antiga.remove();
    const qtdAntiga = caixa.querySelector(".foto-qtd");
    if (qtdAntiga) qtdAntiga.remove();
    const img = document.createElement("img");
    img.alt = `${v.marca || ""} ${v.modelo || ""}`.trim() || "Veículo";
    const ativar = () => {
      caixa.classList.remove("sem-foto");
      const aviso = caixa.querySelector(".foto-aviso");
      if (aviso && String(lista[0]).startsWith("data:image/")) {
        aviso.textContent = "Foto do veículo";
      }
    };
    img.addEventListener("load", ativar);
    img.addEventListener("error", () => {
      img.remove();
      caixa.classList.add("sem-foto");
    });
    img.src = lista[0];
    caixa.prepend(img);
    if ((img.complete && img.naturalWidth > 0) || String(lista[0]).startsWith("data:image/")) {
      ativar();
    }
    if (lista.length > 1) {
      const n = document.createElement("span");
      n.className = "foto-qtd";
      n.textContent = `${lista.length} fotos`;
      caixa.appendChild(n);
    }
  });
}
const odometro = (n, tamanho = "") =>
  `<span class="odo ${tamanho}" role="text" aria-label="${brl(n)}"><small aria-hidden="true">R$</small>${Math.round(Number(n || 0)).toLocaleString("pt-BR").split("").map((c) => (c === "." ? '<b aria-hidden="true">.</b>' : `<i aria-hidden="true">${c}</i>`)).join("")}</span>`;
const PLACA_HTML = (p) => `<span class="placa" aria-label="Placa ${p}"><small aria-hidden="true">BRASIL</small><b>${p}</b></span>`;

/* ---------- Parâmetros, persistência de demonstração e reservas ---------- */
const CHAVE_PARAMETROS = "autovibe.parametros", CHAVE_CATALOGO = "autovibe.catalogo", CHAVE_MARCAS = "autovibe.marcas", CHAVE_RESERVAS = "autovibe.reservas";
const PARAMETROS_PADRAO = {
  fatores: { EXCELENTE: 1, BOM: 0.95, REGULAR: 0.88, RUIM: 0.78 },
  limites: { EXCELENTE: 14, BOM: 10, REGULAR: 6 },
  kmAno: 12000, perdaPorMilKm: 0.5, validadeDias: 7, reservaHoras: 72, maxPropostas: 3,
  faixaMin: 60, faixaMax: 150, ajusteMax: 10, maxVeiculos: 10
};
function parametros() {
  const s = lerArmazenado(CHAVE_PARAMETROS, {});
  return { ...PARAMETROS_PADRAO, ...s, fatores: { ...PARAMETROS_PADRAO.fatores, ...(s.fatores || {}) }, limites: { ...PARAMETROS_PADRAO.limites, ...(s.limites || {}) } };
}
function somarDias(iso, n) {
  const [a, m, d] = iso.split("-").map(Number), t = new Date(a, m - 1, d + n);
  return `${t.getFullYear()}-${String(t.getMonth() + 1).padStart(2, "0")}-${String(t.getDate()).padStart(2, "0")}`;
}
const horasAte = (iso) => Math.ceil((new Date(iso).getTime() - Date.now()) / 36e5);
function haTempo(iso) {
  const h = Math.floor((Date.now() - new Date(iso).getTime()) / 36e5);
  return h < 1 ? "agora há pouco" : h < 24 ? `há ${h} h` : h < 48 ? "ontem" : `há ${Math.floor(h / 24)} dias`;
}
function gravarCatalogo() { gravarArmazenado(CHAVE_CATALOGO, CATALOGO); }
(function aplicarEstadoSalvo() {
  const cat = lerArmazenado(CHAVE_CATALOGO, null);
  if (Array.isArray(cat)) CATALOGO.splice(0, CATALOGO.length, ...cat);
  const marcas = lerArmazenado(CHAVE_MARCAS, null);
  if (marcas && typeof marcas === "object") { Object.keys(MODELOS_POR_MARCA).forEach((k) => delete MODELOS_POR_MARCA[k]); Object.assign(MODELOS_POR_MARCA, marcas); }
  let r = lerArmazenado(CHAVE_RESERVAS, null);
  if (r === null) {
    const em = (h) => new Date(Date.now() + h * 36e5).toISOString();
    r = { 5: { ate: em(9), usuario: "Beatriz Moura" }, 1: { ate: em(63), usuario: "Rafael Dias" } };
    gravarArmazenado(CHAVE_RESERVAS, r);
  }
  let mudou = false;
  Object.keys(r).forEach((id) => {
    const v = CATALOGO.find((x) => x.id === Number(id));
    if (new Date(r[id].ate).getTime() > Date.now()) { if (v) v.status = "RESERVADO"; }
    else { if (v && v.status === "RESERVADO") v.status = "DISPONIVEL"; delete r[id]; mudou = true; }
  });
  if (mudou) { gravarArmazenado(CHAVE_RESERVAS, r); gravarCatalogo(); }
})();
