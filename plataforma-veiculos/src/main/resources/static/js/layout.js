/* AutoVibe | Estrutura comum das páginas (cabeçalho, menus e rodapé padrão).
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

  const usuario = (() => {
    try { return JSON.parse(sessionStorage.getItem("autovibe.usuario")) || { nome: "Ana Souza" }; }
    catch (e) { return { nome: "Ana Souza" }; }
  })();
  const iniciais = (n) => n.split(" ").filter(Boolean).slice(0, 2).map((p) => p[0].toUpperCase()).join("");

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

  function montar() {
    const body = document.body;
    const area = body.dataset.area;
    const ativo = body.dataset.ativo;
    const main = document.querySelector("main");
    if (!main || !area) return;
    main.classList.add("conteudo");
    const frag = document.createDocumentFragment();
    const novo = (html) => { const t = document.createElement("template"); t.innerHTML = html.trim(); return t.content.firstElementChild; };

    if (area === "publico") {
      frag.append(novo(`
        <header class="topo">
          <a class="marca" href="../publico/index.html" aria-label="AutoVibe, página inicial">${LOGO(32)}AutoVibe</a>
          <nav class="menu" aria-label="Principal"><a href="../publico/index.html">Início</a><a href="../publico/catalogo.html" ${ativo === "catalogo" ? 'aria-current="page"' : ""}>Catálogo</a></nav>
          <div class="acoes"><a class="link-entrar" href="../publico/login.html">Entrar</a><a class="btn btn-primario btn-sm" href="../publico/cadastro.html">Criar conta</a></div>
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
            <span class="usuario"><span class="avatar">${iniciais(usuario.nome)}</span>${usuario.nome}</span></div>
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
              <span class="usuario"><span class="avatar avatar-escuro">GE</span>Gestor</span></div>
          </div>
        </div>`);
      const coluna = raiz.querySelector(".gestor-coluna");
      coluna.append(main, novo(rodapeApp()));
      frag.append(raiz);
    }
    body.prepend(frag);
  }
  document.addEventListener("DOMContentLoaded", montar);
})();
