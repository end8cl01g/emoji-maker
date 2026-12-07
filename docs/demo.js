// EmojiMaker Pages demo — static screens with a real interaction layer.
// Hotspots come from data.js (generated from AppState.kt). Widgets below redraw
// the baked-in controls on top of the image so the demo actually responds.
(() => {
  const DATA = window.EMOJI_MAKER_DATA || {};
  const ORDER = ["trim", "picker", "background", "size", "clips", "chat"];
  const W = 768;
  const H = 1376;
  const ACCENT = "#8b5cf6";
  const CARD = "#27282c";
  const PAGE = "#1e1f22";

  const img = document.getElementById("screen");
  const layer = document.getElementById("hotspots");
  const select = document.getElementById("screen-select");
  const toast = document.getElementById("toast");
  const settings = document.getElementById("settings");
  const settingsClose = document.getElementById("settings-close");
  const back = document.getElementById("back");
  const reset = document.getElementById("reset");
  const targetsToggle = document.getElementById("targets-toggle");
  const statusLine = document.getElementById("status-line");

  const state = {
    screen: "trim",
    filter: 0,
    fps: 15,
    server: 0,
    drop: true,
    speed: 1.5,
    playing: false,
    loop: 1,
    swatch: 6,
    chroma: 30,
    outline: 4,
  };

  const FILTERS = ["All Videos", "Screen Rec", "Downloads", "Favorites"];
  const FPS = [12, 15, 24];
  const SERVERS = ["Gaming Guild Server", "Meme Lords", "Art Corner"];

  let toastTimer = 0;

  ORDER.forEach((name) => {
    const preload = new Image();
    preload.src = `screens/screen_${name}.jpg`;
  });

  // ---------------------------------------------------------------- helpers
  const pct = (v, total) => `${(v / total) * 100}%`;
  const cqw = (px) => `${(px / W) * 100}cqw`;

  function el(tag, className, style = {}) {
    const node = document.createElement(tag);
    if (className) node.className = className;
    for (const [k, v] of Object.entries(style)) node.style.setProperty(k, v);
    return node;
  }

  function place(node, x, y, w, h) {
    node.style.left = pct(x, W);
    node.style.top = pct(y, H);
    node.style.width = pct(w, W);
    node.style.height = pct(h, H);
    return node;
  }

  function label(text, size, color, weight) {
    const node = el("span", "w-label", {
      "font-size": cqw(size),
      color,
      "font-weight": weight || 500,
    });
    node.textContent = text;
    return node;
  }

  function showToast(message) {
    toast.textContent = message;
    toast.classList.add("show");
    if (statusLine) statusLine.textContent = message;
    window.clearTimeout(toastTimer);
    toastTimer = window.setTimeout(() => toast.classList.remove("show"), 1900);
  }

  function openSettings() {
    settings.hidden = false;
    settingsClose.focus();
  }

  function closeSettings() {
    settings.hidden = true;
  }

  // ------------------------------------------------------------- interaction
  function act(action) {
    if (action.startsWith("go:")) {
      render(action.slice(3), true);
    } else if (action === "settings") {
      openSettings();
    } else if (action.startsWith("toast:")) {
      showToast(action.slice(6));
    }
  }

  function tapButton(x, y, w, h, text, active, onClick) {
    const node = place(el("button", "w-pill" + (active ? " is-active" : ""), {
      "font-size": cqw(27),
    }), x, y, w, h);
    node.type = "button";
    node.textContent = text;
    node.addEventListener("click", (event) => {
      event.stopPropagation();
      onClick();
    });
    return node;
  }

  // --------------------------------------------------------------- widgets
  function widgetsPicker() {
    // redraw the filter row so the active chip actually moves
    const wrap = el("div", "w-plain");
    wrap.style.position = "absolute";
    wrap.style.inset = "0";
    const cover = place(el("div", "w-cover", { background: PAGE }), 20, 648, 740, 90);
    wrap.appendChild(cover);
    const specs = [
      [32, 168],
      [210, 196],
      [420, 188],
      [617, 151],
    ];
    specs.forEach(([x, w], index) => {
      const chip = tapButton(x, 660, w, 64, FILTERS[index], index === state.filter, () => {
        state.filter = index;
        renderWidgets();
        showToast(`Filter: ${FILTERS[index]}`);
      });
      wrap.appendChild(chip);
    });
    return wrap;
  }

  function widgetsSize() {
    const wrap = el("div", "w-plain");
    const cover = place(el("div", "w-cover", { background: CARD }), 54, 940, 664, 78);
    wrap.appendChild(cover);

    const frame = place(el("div", "w-segment"), 62, 948, 648, 62);
    const specs = [
      [0, 216],
      [216, 208],
      [424, 222],
    ];
    specs.forEach(([offset, width], index) => {
      const active = FPS[index] === state.fps;
      const cell = place(el("button", "w-seg" + (active ? " is-active" : "")), offset, 0, width, 62);
      cell.style.position = "absolute";
      cell.type = "button";
      cell.appendChild(label(`${FPS[index]} FPS`, 27, active ? "#ffffff" : "#b5bac1", active ? 600 : 500));
      cell.addEventListener("click", (event) => {
        event.stopPropagation();
        state.fps = FPS[index];
        renderWidgets();
        showToast(`Frame rate: ${state.fps} FPS`);
      });
      frame.appendChild(cell);
    });
    wrap.appendChild(frame);

    // server row cycles through the list
    const server = place(el("button", "w-server"), 62, 1075, 648, 70);
    server.type = "button";
    server.appendChild(label(SERVERS[state.server], 28, "#f2f3f5", 600));
    server.addEventListener("click", (event) => {
      event.stopPropagation();
      state.server = (state.server + 1) % SERVERS.length;
      renderWidgets();
      showToast(SERVERS[state.server]);
    });
    wrap.appendChild(server);
    return wrap;
  }

  function widgetsClips() {
    const wrap = el("div", "w-plain");
    const cover = place(el("div", "w-cover", { background: CARD }), 600, 1062, 112, 74);
    wrap.appendChild(cover);

    const track = place(el("button", "w-switch" + (state.drop ? " is-on" : "")), 610, 1072, 90, 52);
    track.type = "button";
    track.appendChild(el("span", "w-knob"));
    track.addEventListener("click", (event) => {
      event.stopPropagation();
      state.drop = !state.drop;
      renderWidgets();
      showToast(`Drop every 2nd frame: ${state.drop ? "on" : "off"}`);
    });
    wrap.appendChild(track);

    // speed slider
    const sliderCover = place(el("div", "w-cover", { background: CARD }), 300, 995, 400, 55);
    wrap.appendChild(sliderCover);
    const slider = place(el("div", "w-slider"), 315, 1008, 360, 30);
    const rail = el("span", "w-rail");
    slider.appendChild(rail);
    const knob = el("span", "w-knob-yellow");
    const frac = Math.max(0, Math.min(1, (state.speed - 0.5) / 2));
    knob.style.left = `${frac * 100}%`;
    slider.appendChild(knob);
    slider.addEventListener("click", (event) => {
      const rect = slider.getBoundingClientRect();
      const f = Math.max(0, Math.min(1, (event.clientX - rect.left) / rect.width));
      state.speed = Math.round((0.5 + f * 2) * 4) / 4;
      document.querySelectorAll(".w-speed-label").forEach((n) => {
        n.textContent = `Speed: ${state.speed.toFixed(1)}x`;
      });
      knob.style.left = `${f * 100}%`;
      showToast(`Speed: ${state.speed.toFixed(1)}x`);
    });
    wrap.appendChild(slider);
    return wrap;
  }

  function widgetsTrim() {
    const wrap = el("div", "w-plain");
    const cover = place(el("div", "w-cover", { background: CARD }), 58, 886, 64, 62);
    wrap.appendChild(cover);
    const btn = place(el("button", "w-play"), 68, 896, 44, 44);
    btn.type = "button";
    btn.appendChild(el("span", state.playing ? "w-pause" : "w-triangle"));
    btn.addEventListener("click", (event) => {
      event.stopPropagation();
      state.playing = !state.playing;
      renderWidgets();
      showToast(state.playing ? "Playing 00:01.8s loop" : "Paused");
    });
    wrap.appendChild(btn);
    return wrap;
  }

  function widgetsBackground() {
    const wrap = el("div", "w-plain");
    const rings = [
      [64, 990, 44],
      [140, 990, 44],
      [216, 990, 44],
      [292, 990, 44],
      [368, 990, 44],
      [444, 990, 44],
      [520, 990, 44],
      [596, 990, 44],
      [672, 990, 44],
    ];
    rings.forEach(([x, y, size], index) => {
      const ring = place(el("button", "w-swatch"), x, y, size, size);
      ring.type = "button";
      if (index === state.swatch) ring.classList.add("is-active");
      ring.addEventListener("click", (event) => {
        event.stopPropagation();
        state.swatch = index;
        renderWidgets();
        showToast("Colour picked");
      });
      wrap.appendChild(ring);
    });
    return wrap;
  }

  function widgetsChat() {
    const wrap = el("div", "w-plain");
    const cover = place(el("div", "w-cover", { background: CARD }), 600, 862, 112, 80);
    wrap.appendChild(cover);
    const toggle = place(el("button", "w-switch" + (state.loop === 0 ? " is-on" : "")), 610, 878, 90, 48);
    toggle.type = "button";
    toggle.appendChild(el("span", "w-knob"));
    toggle.addEventListener("click", (event) => {
      event.stopPropagation();
      state.loop = state.loop === 0 ? 1 : 0;
      renderWidgets();
      showToast(state.loop === 0 ? "Ping-Pong loop" : "Normal loop");
    });
    wrap.appendChild(toggle);
    return wrap;
  }

  const WIDGET_BUILDERS = {
    trim: widgetsTrim,
    picker: widgetsPicker,
    background: widgetsBackground,
    size: widgetsSize,
    clips: widgetsClipWrapper,
    chat: widgetsChat,
  };

  function widgetsClipWrapper() {
    return widgetsClips();
  }

  let widgetLayer = null;

  function renderWidgets() {
    if (widgetLayer) widgetLayer.remove();
    const builder = WIDGET_BUILDERS[state.screen];
    if (!builder) return;
    widgetLayer = builder();
    widgetLayer.classList.add("widget-layer");
    layer.appendChild(widgetLayer);
  }

  // ----------------------------------------------------------------- render
  function render(name, push) {
    if (!DATA[name]) name = "trim";
    state.screen = name;
    img.src = `screens/screen_${name}.jpg`;
    img.alt = `EmojiMaker ${name} screen`;
    layer.replaceChildren();
    widgetLayer = null;

    for (const spot of DATA[name]) {
      const button = document.createElement("button");
      button.type = "button";
      button.className = "hotspot";
      button.setAttribute("aria-label", spot.label);
      button.title = spot.label;
      button.style.left = pct(spot.x, W);
      button.style.top = pct(spot.y, H);
      button.style.width = pct(spot.w, W);
      button.style.height = pct(spot.h, H);
      button.addEventListener("click", () => act(spot.action));
      layer.appendChild(button);
    }

    renderWidgets();
    select.value = name;
    if (statusLine) statusLine.textContent = `Screen: ${name}`;
    if (push && window.location.hash !== `#${name}`) {
      window.history.pushState({ screen: name }, "", `#${name}`);
    }
  }

  // -------------------------------------------------------------- chrome/ui
  function setTargetsVisible(visible) {
    document.body.classList.toggle("show-targets", visible);
    if (targetsToggle) targetsToggle.setAttribute("aria-pressed", String(visible));
    try {
      localStorage.setItem("emojiMakerTargets", visible ? "1" : "0");
    } catch (error) {
      /* private mode */
    }
  }

  if (targetsToggle) {
    let visible = true;
    try {
      visible = localStorage.getItem("emojiMakerTargets") !== "0";
    } catch (error) {
      /* private mode */
    }
    setTargetsVisible(visible);
    targetsToggle.addEventListener("click", () => {
      setTargetsVisible(!document.body.classList.contains("show-targets"));
    });
  }

  select.addEventListener("change", () => render(select.value, true));
  back.addEventListener("click", () => {
    if (window.history.length > 1) window.history.back();
    else render("trim", true);
  });
  reset.addEventListener("click", () => {
    state.filter = 0;
    state.fps = 15;
    state.drop = true;
    state.speed = 1.5;
    state.loop = 1;
    state.swatch = 6;
    window.history.pushState({ screen: "trim" }, "", "#trim");
    render("trim", false);
  });

  settingsClose.addEventListener("click", closeSettings);
  settings.addEventListener("click", (event) => {
    if (event.target === settings) closeSettings();
  });
  document.addEventListener("keydown", (event) => {
    if (event.key === "Escape") closeSettings();
  });

  window.addEventListener("popstate", () => {
    render((window.location.hash || "#trim").slice(1), false);
  });

  render((window.location.hash || "#trim").slice(1), false);

  window.emojiMaker = { render, act, state, get screen() { return state.screen; } };
})();
