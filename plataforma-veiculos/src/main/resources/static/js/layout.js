/* AutoVibe | Estrutura comum das páginas (cabeçalho, menus, proteção de rotas por perfil, validação GET /auth/me e logout).
   Cada página declara no <body>: data-area="publico | usuario | gestor" e data-ativo="..." */

(function () {
  const LOGO = (t) => `<svg width="${t}" height="${t}" viewBox="0 0 30 30" aria-hidden="true"><rect width="30" height="30" rx="8" fill="#C9A24B"/><path d="M7 23 L15 7 L23 23" fill="none" stroke="#14161A" stroke-width="2.8" stroke-linecap="round" stroke-linejoin="round"/><path d="M15 13 V15.5 M15 18.5 V21" fill="none" stroke="#14161A" stroke-width="2.4" stroke-linecap="round"/></svg>`;

  const MENU_USUARIO = [
    ["Garagem", [["garagem", "home", "Minha garagem", "../usuario/garagem.html"], ["problemas", "tool", "Problemas e peças", "../usuario/problemas.html"], ["revisoes", "clock", "Revisões", "../usuario/revisoes.html"], ["calibragem", "tire", "Calibragem", "../usuario/calibragem.html"]]],
    ["Avaliação e troca", [["avaliacao", "eval", "Nova avaliação", "../usuario/nova-avaliacao.html"], ["sugestoes", "swap", "Sugestões de troca", "../usuario/sugestoes.html"], ["propostas", "doc", "Minhas propostas", "../usuario/propostas.html"]]],
    ["Conta", [["perfil", "user", "Perfil e senha", "../usuario/perfil.html"]]]
  ];
  const MENU_GESTOR = [
    ["painel", "dash", "Painel", "../gestor/painel.html"], ["catalogo-gestor", "car", "Catálogo de veículos", "../gestor/catalogo.html"],
    ["cadastros", "list", "Cadastros-base", "../gestor/cadastros.html"], ["usuarios", "users", "Usuários", "../gestor/usuarios.html"],
    ["propostas-gestor", "doc", "Propostas e avaliações", "../gestor/propostas.html"], ["parametros", "gear", "Parâmetros", "../gestor/parametros.html"]
  ];

  function lerUsuarioAtual() {
    if (window.AutoVibeAPI && typeof AutoVibeAPI.obterUsuarioSessao === "function") {
      return AutoVibeAPI.obterUsuarioSessao();
    }
    try {
      return JSON.parse(localStorage.getItem("autovibe.usuario") || sessionStorage.getItem("autovibe.usuario"));
    } catch (e) {
      return null;
    }
  }

  function realizarLogout(e) {
    if (e) e.preventDefault();
    if (window.AutoVibeAPI) AutoVibeAPI.limparSessao();
    window.location.href = "../publico/login.html";
  }

  const iniciais = (n) => (n || "US").split(" ").filter(Boolean).slice(0, 2).map((p) => p[0].toUpperCase()).join("") || "US";

  const rodapePublico = () => `
    <footer class="rodape">
      <div class="rodape-marca">
        <a class="rodape-logo" href="../publico/index.html" aria-label="AutoVibe, página inicial">${LOGO(28)}AutoVibe</a>
        <span class="rodape-divisor" aria-hidden="true"></span>
        <span class="rodape-tagline">Plataforma de veículos com avaliação e troca</span>
      </div>
      <nav class="rodape-menu" aria-label="Rodapé"><a href="../publico/index.html">Início</a><a href="../publico/catalogo.html">Catálogo</a><a href="../publico/login.html">Entrar</a><a href="../publico/cadastro.html">Criar conta</a></nav>
      <small class="rodape-direitos">© ${new Date().getFullYear()} AutoVibe · Projeto acadêmico</small>
    </footer>`;

  const rodapeApp = () => `
    <footer class="rodape-app"><span>© ${new Date().getFullYear()} AutoVibe · Projeto acadêmico</span><span>Plataforma de veículos com avaliação e troca</span></footer>`;

  function atualizarCabecalhoUsuario(u) {
    if (!u || !u.nome) return;
    document.querySelectorAll("[data-usuario-nome]").forEach((elNome) => {
      elNome.textContent = u.nome;
    });
    document.querySelectorAll("[data-usuario-avatar]").forEach((elAv) => {
      elAv.textContent = iniciais(u.nome);
    });
  }

  async function validarSessaoEProtegerRota(area) {
    if (!window.AutoVibeAPI) return;
    const token = AutoVibeAPI.obterToken();
    const sessaoLocal = lerUsuarioAtual();

    if (area === "usuario" || area === "gestor") {
      if (!token) {
        window.location.href = "../publico/login.html";
        return;
      }
      if (area === "gestor" && sessaoLocal && sessaoLocal.perfil && sessaoLocal.perfil !== "GESTOR") {
        window.location.href = "../usuario/garagem.html";
        return;
      }
    }

    if (!token) return;

    try {
      const me = await AutoVibeAPI.get("/auth/me", null, { redirectOn401: area === "usuario" || area === "gestor" });
      if (me && me.id) {
        AutoVibeAPI.salvarSessao(token, me);
        atualizarCabecalhoUsuario(me);
        if (area === "gestor" && me.perfil !== "GESTOR") {
          window.location.href = "../usuario/garagem.html";
        }
        window.dispatchEvent(new CustomEvent("autovibe:sessao", { detail: me }));
      }
    } catch (erro) {
      if ((area === "usuario" || area === "gestor") && erro.status === 401) {
        AutoVibeAPI.limparSessao();
        window.location.href = "../publico/login.html";
      }
    }
  }

  function montar() {
    const body = document.body;
    const area = body.dataset.area;
    const ativo = body.dataset.ativo;
    const main = document.querySelector("main");
    if (!main || !area) return;

    const sessao = lerUsuarioAtual();
    const token = window.AutoVibeAPI ? AutoVibeAPI.obterToken() : null;

    // Proteção imediata de rota antes de exibir área restrita
    if ((area === "usuario" || area === "gestor") && !token) {
      window.location.href = "../publico/login.html";
      return;
    }
    if (area === "gestor" && sessao && sessao.perfil && sessao.perfil !== "GESTOR") {
      window.location.href = "../usuario/garagem.html";
      return;
    }

    const usuario = sessao || { nome: area === "gestor" ? "Gestor" : "Usuário", perfil: area === "gestor" ? "GESTOR" : "USUARIO" };

    main.classList.add("conteudo");
    const frag = document.createDocumentFragment();
    const novo = (html) => { const t = document.createElement("template"); t.innerHTML = html.trim(); return t.content.firstElementChild; };

    if (area === "publico") {
      const linkArea = sessao && token
        ? `<a class="link-entrar" href="${sessao.perfil === "GESTOR" ? "../gestor/painel.html" : "../usuario/garagem.html"}">${sessao.perfil === "GESTOR" ? "Painel do gestor" : "Minha garagem"}</a><button type="button" class="btn btn-contorno btn-sm" data-acao="logout">Sair</button>`
        : `<a class="link-entrar" href="../publico/login.html">Entrar</a><a class="btn btn-primario btn-sm" href="../publico/cadastro.html">Criar conta</a>`;
      frag.append(novo(`
        <header class="topo">
          <a class="marca" href="../publico/index.html" aria-label="AutoVibe, página inicial">${LOGO(32)}AutoVibe</a>
          <nav class="menu" aria-label="Principal"><a href="../publico/index.html">Início</a><a href="../publico/catalogo.html" ${ativo === "catalogo" ? 'aria-current="page"' : ""}>Catálogo</a></nav>
          <div class="acoes">${linkArea}</div>
        </header>`), main, novo(rodapePublico()));
    }

    if (area === "usuario") {
      const grupos = MENU_USUARIO.map(([titulo, itens]) =>
        `<div class="grupo-menu">${titulo}</div>` +
        itens.map(([id, ic, rot, href]) => `<a class="item-menu ${id === ativo ? "ativo" : ""}" href="${href}">${icone(ic, "currentColor", 18)}${rot}</a>`).join("")
      ).join("");
      const app = novo(`<div class="app"><aside class="lateral" aria-label="Menu do usuário">${grupos}</aside></div>`);
      app.append(main);
      frag.append(novo(`
        <header class="topo topo-app">
          <a class="marca" href="../publico/index.html" aria-label="AutoVibe, página inicial">${LOGO(32)}AutoVibe</a>
          <div class="acoes"><a class="link-topo" href="../publico/catalogo.html">Catálogo</a>
            <span class="usuario"><span class="avatar" data-usuario-avatar>${iniciais(usuario.nome)}</span><span data-usuario-nome>${usuario.nome}</span></span>
            <a class="link-topo" href="../publico/login.html" data-acao="logout">Sair</a></div>
        </header>`), app, novo(rodapeApp()));
    }

    if (area === "gestor") {
      const itens = MENU_GESTOR.map(([id, ic, rot, href]) => `<a class="item-menu ${id === ativo ? "ativo" : ""}" href="${href}">${icone(ic, "currentColor", 18)}${rot}</a>`).join("");
      const raiz = novo(`
        <div class="gestor">
          <aside class="lateral-escura" aria-label="Menu do gestor">
            <a class="marca marca-lateral" href="../gestor/painel.html" aria-label="AutoVibe, painel do gestor">${LOGO(30)}AutoVibe</a>
            <span class="rotulo-gestor">Gestor</span>${itens}
          </aside>
          <div class="gestor-coluna">
            <div class="barra-gestor"><span class="barra-titulo">${body.dataset.titulo || "Painel"}</span>
              <div style="display:flex;align-items:center;gap:16px">
                <span class="usuario"><span class="avatar avatar-escuro" data-usuario-avatar>${iniciais(usuario.nome || "GE")}</span><span data-usuario-nome>${usuario.nome || "Gestor"}</span></span>
                <a class="link-acao" href="../publico/login.html" data-acao="logout">Sair</a>
              </div>
            </div>
          </div>
        </div>`);
      const coluna = raiz.querySelector(".gestor-coluna");
      coluna.append(main, novo(rodapeApp()));
      frag.append(raiz);
    }

    body.prepend(frag);
    document.querySelectorAll('[data-acao="logout"]').forEach((btn) => {
      btn.addEventListener("click", realizarLogout);
    });

    validarSessaoEProtegerRota(area);
  }

  document.addEventListener("DOMContentLoaded", montar);
})();
