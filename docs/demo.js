// EmojiMaker Pages demo — static screens with transparent hit areas.
(() => {
  const DATA = window.EMOJI_MAKER_DATA || {};
  const ORDER = ["trim", "picker", "background", "size", "clips", "chat"];
  const W = 768;
  const H = 1376;

  const img = document.getElementById("screen");
  const layer = document.getElementById("hotspots");
  const select = document.getElementById("screen-select");
  const toast = document.getElementById("toast");
  const settings = document.getElementById("settings");
  const settingsClose = document.getElementById("settings-close");
  const back = document.getElementById("back");
  const reset = document.getElementById("reset");

  let current = "trim";
  let toastTimer = 0;

  ORDER.forEach((name) => {
    const preload = new Image();
    preload.src = `screens/screen_${name}.jpg`;
  });

  function showToast(message) {
    toast.textContent = message;
    toast.classList.add("show");
    window.clearTimeout(toastTimer);
    toastTimer = window.setTimeout(() => toast.classList.remove("show"), 1800);
  }

  function openSettings() {
    settings.hidden = false;
    settingsClose.focus();
  }

  function closeSettings() {
    settings.hidden = true;
  }

  function act(action) {
    if (action.startsWith("go:")) {
      render(action.slice(3), true);
    } else if (action === "settings") {
      openSettings();
    } else if (action.startsWith("toast:")) {
      showToast(action.slice(6));
    }
  }

  function render(name, push) {
    if (!DATA[name]) name = "trim";
    current = name;
    img.src = `screens/screen_${name}.jpg`;
    img.alt = `EmojiMaker ${name} screen`;
    layer.replaceChildren();

    for (const spot of DATA[name]) {
      const button = document.createElement("button");
      button.type = "button";
      button.className = "hotspot";
      button.setAttribute("aria-label", spot.label);
      button.title = spot.label;
      button.style.left = `${(spot.x / W) * 100}%`;
      button.style.top = `${(spot.y / H) * 100}%`;
      button.style.width = `${(spot.w / W) * 100}%`;
      button.style.height = `${(spot.h / H) * 100}%`;
      button.addEventListener("click", () => act(spot.action));
      layer.appendChild(button);
    }

    select.value = name;
    if (push && window.location.hash !== `#${name}`) {
      window.history.pushState({ screen: name }, "", `#${name}`);
    }
  }

  select.addEventListener("change", () => render(select.value));
  back.addEventListener("click", () => {
    if (window.history.length > 1) window.history.back();
    else render("trim");
  });
  reset.addEventListener("click", () => {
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

  // expose a tiny API for the e2e check in tools/check_pages.mjs
  window.emojiMaker = { render, act, get screen() { return current; } };
})();
