/* AutoVibe | Camada Central de Requisições HTTP (Fetch API + Interceptors JWT e Tratamento de Erros RN)
   Usa /api automaticamente quando na mesma origem do servidor e https://autovibe-veiculos.onrender.com/api como fallback */

(function (global) {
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
    } catch (e) { /* ignora erro de quota */ }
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
      const primeiroDetalhe = detalhes[0];
      if (primeiroDetalhe && primeiroDetalhe.mensagem && !mensagem.includes(primeiroDetalhe.mensagem)) {
        mensagem = `${mensagem} (${primeiroDetalhe.mensagem})`;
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

    // Interceptor de requisição: injeta Authorization: Bearer <token> do localStorage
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

    // Interceptor de resposta: em HTTP 401 limpa a sessão e redireciona para o login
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

  const AutoVibeAPI = {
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

  global.AutoVibeAPI = AutoVibeAPI;
})(window);
