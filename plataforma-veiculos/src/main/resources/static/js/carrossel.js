/* AutoVibe | Carrossel de fotos do anúncio
   montarCarrossel(viewport, miniaturas, veiculo)
   Usa fotosDoVeiculo() (dados.js). Sem fotos reais, mostra vistas ilustradas. */

const VISTAS_ILUSTRADAS = [
  { nome: "Lateral", svg: () => SVG_CARRO(360, 1.8) },
  { nome: "Frente", svg: () => `<svg width="300" height="190" viewBox="0 0 200 126" fill="none" stroke="#C9A24B" stroke-width="1.8" stroke-linejoin="round" stroke-linecap="round" aria-hidden="true"><path d="M34 100 L34 62 Q36 50 50 46 L66 22 Q70 16 80 16 L120 16 Q130 16 134 22 L150 46 Q164 50 166 62 L166 100 Z"/><path d="M72 46 L82 26 L118 26 L128 46 Z"/><rect x="44" y="64" width="26" height="12" rx="4"/><rect x="130" y="64" width="26" height="12" rx="4"/><path d="M84 84 L116 84 M88 92 L112 92"/><rect x="26" y="96" width="22" height="24" rx="4"/><rect x="152" y="96" width="22" height="24" rx="4"/></svg>` },
  { nome: "Traseira", svg: () => `<svg width="300" height="190" viewBox="0 0 200 126" fill="none" stroke="#C9A24B" stroke-width="1.8" stroke-linejoin="round" stroke-linecap="round" aria-hidden="true"><path d="M34 100 L34 58 Q36 46 50 42 L64 20 Q68 14 78 14 L122 14 Q132 14 136 20 L150 42 Q164 46 166 58 L166 100 Z"/><path d="M70 42 L78 24 L122 24 L130 42 Z"/><rect x="38" y="56" width="22" height="10" rx="3"/><rect x="140" y="56" width="22" height="10" rx="3"/><rect x="80" y="76" width="40" height="14" rx="2"/><rect x="26" y="96" width="22" height="24" rx="4"/><rect x="152" y="96" width="22" height="24" rx="4"/></svg>` },
  { nome: "Interior", svg: () => `<svg width="300" height="190" viewBox="0 0 200 126" fill="none" stroke="#C9A24B" stroke-width="1.8" stroke-linejoin="round" stroke-linecap="round" aria-hidden="true"><path d="M10 40 Q100 4 190 40"/><path d="M10 40 L10 62 L190 62 L190 40"/><circle cx="60" cy="86" r="26"/><circle cx="60" cy="86" r="5"/><path d="M34 86 L55 86 M65 86 L86 86 M60 91 L60 112"/><rect x="108" y="68" width="44" height="26" rx="4"/><path d="M158 70 L184 70 M158 80 L184 80 M158 90 L184 90"/></svg>` }
];

function montarCarrossel(viewport, miniaturas, v, buscar) {
  const rotuloVeic = `${v.marca} ${v.modelo}`;
  viewport.classList.add("carrossel");
  viewport.tabIndex = 0;
  const buscarPadrao = () => (typeof window.obterFotosVeiculo === "function"
    ? window.obterFotosVeiculo("cat", String(v.id), rotuloVeic, v.fotoUrl)
    : fotosDoVeiculo(v));
  (buscar ? buscar() : buscarPadrao()).then((reais) => {
    const slides = reais.length
      ? reais.map((src, i) => ({ src, alt: `${rotuloVeic}, foto ${i + 1} de ${reais.length}` }))
      : VISTAS_ILUSTRADAS.map((x) => ({ ilustra: x, alt: `${rotuloVeic}, vista ${x.nome.toLowerCase()} (ilustração)` }));
    desenhar(slides, reais.length > 0);
  });

  function desenhar(slides, reais) {
    const n = slides.length;
    let atual = 0;
    const selo = viewport.querySelector(".selo");
    viewport.classList.toggle("sem-foto", !reais);
    const faixa = document.createElement("div");
    faixa.className = "carrossel-faixa";
    slides.forEach((s, i) => {
      const li = document.createElement("div");
      li.className = "carrossel-slide";
      li.setAttribute("role", "group");
      li.setAttribute("aria-roledescription", "slide");
      li.setAttribute("aria-label", `${i + 1} de ${n}`);
      if (s.src) {
        const fundo = document.createElement("img");
        fundo.className = "fundo"; fundo.src = s.src; fundo.alt = ""; fundo.draggable = false; fundo.setAttribute("aria-hidden", "true");
        const img = document.createElement("img");
        img.className = "frente"; img.src = s.src; img.alt = s.alt; img.draggable = false;
        if (i > 0) { img.loading = "lazy"; fundo.loading = "lazy"; }
        li.append(fundo, img);
      } else {
        li.innerHTML = s.ilustra.svg();
        li.setAttribute("aria-label", s.alt);
      }
      faixa.appendChild(li);
    });
    viewport.prepend(faixa);

    const legenda = document.createElement("span");
    legenda.className = "foto-legenda";
    legenda.textContent = reais ? (slides[0].src.startsWith("data:") ? "Fotos enviadas no cadastro" : "Foto ilustrativa") : "Ilustração, sem fotos do veículo";
    viewport.appendChild(legenda);

    const contador = document.createElement("span");
    contador.className = "carrossel-contador";
    contador.setAttribute("aria-live", "polite");
    viewport.appendChild(contador);

    let thumbs = [];
    function ir(i) {
      atual = (i + n) % n;
      faixa.style.transform = `translateX(${-atual * 100}%)`;
      contador.textContent = `${atual + 1} / ${n}`;
      thumbs.forEach((t, k) => { t.classList.toggle("ativa", k === atual); t.setAttribute("aria-current", k === atual ? "true" : "false"); });
      if (thumbs[atual]) thumbs[atual].scrollIntoView({ block: "nearest", inline: "nearest" });
    }

    if (n > 1) {
      ["anterior", "proximo"].forEach((dir) => {
        const b = document.createElement("button");
        b.type = "button";
        b.className = `carrossel-seta ${dir}`;
        b.setAttribute("aria-label", dir === "anterior" ? "Foto anterior" : "Próxima foto");
        b.innerHTML = `<svg width="20" height="20" viewBox="0 0 20 20" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="${dir === "anterior" ? "M13 4 L7 10 L13 16" : "M7 4 L13 10 L7 16"}"/></svg>`;
        b.addEventListener("click", () => ir(atual + (dir === "anterior" ? -1 : 1)));
        viewport.appendChild(b);
      });
      viewport.addEventListener("keydown", (e) => {
        if (e.key === "ArrowLeft") { ir(atual - 1); e.preventDefault(); }
        if (e.key === "ArrowRight") { ir(atual + 1); e.preventDefault(); }
      });
      /* arrastar com mouse ou toque */
      let x0 = null;
      viewport.addEventListener("pointerdown", (e) => { if (e.target.closest("button")) return; x0 = e.clientX; });
      viewport.addEventListener("pointerup", (e) => {
        if (x0 === null) return;
        const dx = e.clientX - x0; x0 = null;
        if (Math.abs(dx) > 40) { ir(atual + (dx < 0 ? 1 : -1)); viewport.dataset.arrastou = "1"; setTimeout(() => delete viewport.dataset.arrastou, 0); }
      });
      viewport.addEventListener("pointercancel", () => { x0 = null; });

      miniaturas.hidden = false;
      miniaturas.innerHTML = "";
      thumbs = slides.map((s, i) => {
        const t = document.createElement("button");
        t.type = "button";
        t.className = "miniatura";
        t.setAttribute("aria-label", `Ver ${s.src ? "foto" : "vista"} ${i + 1}`);
        if (s.src) { const im = document.createElement("img"); im.src = s.src; im.alt = ""; im.draggable = false; t.appendChild(im); }
        else { t.classList.add("ilustra"); t.innerHTML = `<span>${s.ilustra.nome}</span>`; }
        t.addEventListener("click", () => ir(i));
        miniaturas.appendChild(t);
        return t;
      });
    }
    /* clique na foto abre o popup com zoom */
    if (reais) {
      viewport.classList.add("ampliavel");
      viewport.addEventListener("click", (e) => {
        if (e.target.closest("button") || viewport.dataset.arrastou) return;
        abrirLightbox(slides.map((x) => x.src), atual, rotuloVeic);
      });
      const dica = document.createElement("span");
      dica.className = "carrossel-dica"; dica.textContent = "Clique para ampliar";
      viewport.appendChild(dica);
    }
    ir(0);
  }
}
