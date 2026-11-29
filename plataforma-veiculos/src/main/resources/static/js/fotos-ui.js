/* AutoVibe | Interface de fotos: popup de zoom (lightbox) e miniaturas para tabelas e listas.
   Depende de dados.js (fotosDoVeiculo, fotosDaPasta, FOTOS_GARAGEM, SVG_CARRO). */

/* Lista de fotos de um veículo: tipo "cat" (catálogo) ou "gar" (garagem do usuário). */
function fotosPorTipo(tipo, id, titulo, fotoUrl) {
  if (tipo === "cat") {
    return fotosDoVeiculo({ id, marca: titulo || "", modelo: titulo || "", fotoUrl: fotoUrl || null });
  }
  return fotosDaGaragem(id, fotoUrl);
}

/* ---------- Popup de zoom ---------- */
let _lb = null;
function criarLightbox() {
  const d = document.createElement("dialog");
  d.className = "lightbox";
  d.setAttribute("aria-label", "Foto ampliada");
  d.innerHTML = `
    <div class="lb-topo"><span class="lb-titulo"></span><span class="lb-contador" aria-live="polite"></span>
      <button type="button" class="lb-btn lb-zoom" aria-label="Ampliar ao tamanho real" title="Ampliar / reduzir">+</button>
      <button type="button" class="lb-btn lb-fechar" aria-label="Fechar">×</button></div>
    <div class="lb-palco"><img alt=""></div>
    <button type="button" class="lb-seta lb-ant" aria-label="Foto anterior"><svg width="22" height="22" viewBox="0 0 20 20" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M13 4 L7 10 L13 16"/></svg></button>
    <button type="button" class="lb-seta lb-prox" aria-label="Próxima foto"><svg width="22" height="22" viewBox="0 0 20 20" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M7 4 L13 10 L7 16"/></svg></button>
    <div class="lb-minis"></div>`;
  document.body.appendChild(d);
  const q = (s) => d.querySelector(s), img = q(".lb-palco img"), palco = q(".lb-palco");
  const est = { lista: [], i: 0, zoom: false };
  function mostrar(i) {
    const n = est.lista.length;
    est.i = (i + n) % n; est.zoom = false; d.classList.remove("zoom"); q(".lb-zoom").textContent = "+";
    img.src = est.lista[est.i]; palco.scrollTo(0, 0);
    q(".lb-contador").textContent = n > 1 ? `${est.i + 1} / ${n}` : "";
    d.querySelectorAll(".lb-mini").forEach((m, k) => m.classList.toggle("ativa", k === est.i));
  }
  function alternarZoom() {
    est.zoom = !est.zoom; d.classList.toggle("zoom", est.zoom); q(".lb-zoom").textContent = est.zoom ? "−" : "+";
    q(".lb-zoom").setAttribute("aria-label", est.zoom ? "Reduzir" : "Ampliar ao tamanho real");
    if (est.zoom) { palco.scrollLeft = (palco.scrollWidth - palco.clientWidth) / 2; palco.scrollTop = (palco.scrollHeight - palco.clientHeight) / 2; }
  }
  img.addEventListener("click", alternarZoom);
  q(".lb-zoom").onclick = alternarZoom;
  q(".lb-fechar").onclick = () => d.close();
  q(".lb-ant").onclick = () => mostrar(est.i - 1);
  q(".lb-prox").onclick = () => mostrar(est.i + 1);
  d.addEventListener("click", (e) => { if (e.target === d || e.target === palco) d.close(); });
  d.addEventListener("keydown", (e) => {
    if (e.key === "ArrowLeft") { mostrar(est.i - 1); e.preventDefault(); }
    if (e.key === "ArrowRight") { mostrar(est.i + 1); e.preventDefault(); }
  });
  d.addEventListener("close", () => { document.body.classList.remove("lb-aberto"); });
  d.abrir = (lista, inicio, titulo) => {
    est.lista = lista; q(".lb-titulo").textContent = titulo || "";
    d.classList.toggle("uma", lista.length < 2);
    const m = q(".lb-minis"); m.innerHTML = "";
    if (lista.length > 1) lista.forEach((src, k) => {
      const b = document.createElement("button"); b.type = "button"; b.className = "lb-mini"; b.setAttribute("aria-label", `Foto ${k + 1}`);
      const im = document.createElement("img"); im.src = src; im.alt = ""; b.appendChild(im); b.onclick = () => mostrar(k); m.appendChild(b);
    });
    mostrar(inicio || 0); document.body.classList.add("lb-aberto"); d.showModal();
  };
  return d;
}
function abrirLightbox(lista, inicio, titulo) {
  if (!lista || !lista.length) return;
  if (!_lb) _lb = criarLightbox();
  _lb.abrir(lista, inicio, titulo);
}

/* ---------- Miniatura para tabelas e listas ---------- */
function miniFoto(tipo, id, titulo, fotoUrl) {
  const b = document.createElement("button");
  b.type = "button"; b.className = "mini-foto sem";
  b.setAttribute("aria-label", `Ver fotos de ${titulo || "veículo"}`);
  b.innerHTML = SVG_CARRO(34, 1.6);
  fotosPorTipo(tipo, id, titulo, fotoUrl).then((lista) => {
    if (!lista.length) { b.disabled = true; b.removeAttribute("aria-label"); return; }
    const img = document.createElement("img"); img.alt = ""; img.loading = "lazy";
    img.addEventListener("load", () => { b.classList.remove("sem"); b.querySelector("svg") && b.querySelector("svg").remove(); });
    img.src = lista[0]; b.prepend(img);
    b.onclick = (e) => { e.stopPropagation(); abrirLightbox(lista, 0, titulo); };
  });
  return b;
}
/* Coloca a miniatura à esquerda do conteúdo de uma célula/elemento. */
function comMiniFoto(el, tipo, id, titulo, fotoUrl) {
  if (!el || id === undefined || id === null) return;
  const txt = document.createElement("div"); txt.className = "cel-txt";
  while (el.firstChild) txt.appendChild(el.firstChild);
  const w = document.createElement("div"); w.className = "cel-veic";
  w.appendChild(miniFoto(tipo, id, titulo, fotoUrl)); w.appendChild(txt); el.appendChild(w);
}

/* ---------- Envio de fotos (cadastro do veículo do usuário e do catálogo) ---------- */
/* Reduz a imagem a no máximo 1280 px e converte para JPEG (cabe no armazenamento do navegador). */
function reduzirImagem(arquivo) {
  return new Promise((ok, falha) => {
    const url = URL.createObjectURL(arquivo), im = new Image();
    im.onload = () => {
      const k = Math.min(1, 1280 / Math.max(im.width, im.height)), c = document.createElement("canvas");
      c.width = Math.round(im.width * k); c.height = Math.round(im.height * k);
      c.getContext("2d").drawImage(im, 0, 0, c.width, c.height);
      URL.revokeObjectURL(url); ok(c.toDataURL("image/jpeg", 0.82));
    };
    im.onerror = () => { URL.revokeObjectURL(url); falha(); };
    im.src = url;
  });
}
/* Monta o campo "Fotos do anúncio" dentro de `raiz`. Retorna { obter(), definir(lista) }. */
function montarEnvioFotos(raiz, inicial) {
  let fotos = [...(inicial || [])];
  raiz.classList.add("fotos-envio");
  raiz.innerHTML = `<div class="envio-linha"><button type="button" class="btn btn-contorno btn-envio">Adicionar fotos</button><span class="envio-contagem"></span></div>
    <input type="file" class="envio-arquivo" accept="image/jpeg,image/png,image/webp" multiple tabindex="-1" aria-hidden="true">
    <small>Até ${MAX_FOTOS} fotos (JPG, PNG ou WebP). A primeira é a capa. As imagens são reduzidas e guardadas só neste navegador (demonstração).</small>
    <div class="fotos-lista"></div><span class="msg-erro" role="alert" style="display:block"></span>`;
  const entrada = raiz.querySelector("input"), lista = raiz.querySelector(".fotos-lista"), msg = raiz.querySelector(".msg-erro");
  const contagem = raiz.querySelector(".envio-contagem");
  raiz.querySelector(".btn-envio").addEventListener("click", () => entrada.click());
  function desenhar() {
    contagem.textContent = fotos.length ? `${fotos.length} de ${MAX_FOTOS} fotos` : "Nenhuma foto adicionada";
    lista.innerHTML = "";
    fotos.forEach((src, i) => {
      const d = document.createElement("div"); d.className = "foto-item";
      d.innerHTML = `${i === 0 ? '<span class="capa">Capa</span>' : ""}<img alt="Foto ${i + 1}"><div class="acoes"><button type="button" data-a="e" aria-label="Mover para a esquerda" ${i === 0 ? "disabled" : ""}>←</button><button type="button" data-a="d" aria-label="Mover para a direita" ${i === fotos.length - 1 ? "disabled" : ""}>→</button><button type="button" data-a="x" class="rm" aria-label="Remover foto">×</button></div>`;
      d.querySelector("img").src = src;
      d.querySelectorAll("button").forEach((b) => b.onclick = () => {
        const a = b.dataset.a;
        if (a === "x") fotos.splice(i, 1);
        else { const j = a === "e" ? i - 1 : i + 1; [fotos[i], fotos[j]] = [fotos[j], fotos[i]]; }
        desenhar();
      });
      lista.appendChild(d);
    });
  }
  entrada.addEventListener("change", async () => {
    msg.textContent = "";
    const arquivos = [...entrada.files]; entrada.value = "";
    let ignoradas = 0;
    for (const f of arquivos) {
      if (fotos.length >= MAX_FOTOS) { ignoradas++; continue; }
      try { fotos.push(await reduzirImagem(f)); } catch (x) { ignoradas++; }
    }
    if (ignoradas) msg.textContent = `${ignoradas} arquivo(s) não foram adicionados (limite de ${MAX_FOTOS} fotos ou formato inválido).`;
    desenhar();
  });
  desenhar();
  return { obter: () => [...fotos], definir: (l) => { fotos = [...l]; msg.textContent = ""; desenhar(); }, erro: (t) => { msg.textContent = t; } };
}
