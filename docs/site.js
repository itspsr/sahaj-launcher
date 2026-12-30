(() => {
  "use strict";
  const menu = document.querySelector(".menu");
  const nav = document.querySelector(".nav");
  menu.hidden = false;
  nav.classList.add("ready");
  function toggleMenu(open) {
    menu.setAttribute("aria-expanded", String(open));
    menu.setAttribute("aria-label", open ? "Close menu" : "Open menu");
    nav.classList.toggle("open", open);
  }
  menu.onclick = () => toggleMenu(menu.getAttribute("aria-expanded") !== "true");
  nav.querySelectorAll("nav a").forEach(a =>
    a.addEventListener("click", () => toggleMenu(false)));
  addEventListener("resize", () => {
    if (innerWidth > 1080) toggleMenu(false);
  });
  document.addEventListener("click", e => {
    if (!menu.contains(e.target)) toggleMenu(false);
  });
  document.addEventListener("keydown", e => {
    if (e.key === "Escape" && menu.getAttribute("aria-expanded") === "true") {
      toggleMenu(false);
      menu.focus();
    }
  });
  nav.addEventListener("focusout", e => {
    if (e.relatedTarget && !nav.contains(e.relatedTarget)) toggleMenu(false);
  });

  const legacy = {features:"features",icons:"icons",customize:"themes",velvet:"velvet",pro:"free-vs-pro","premium-lite":"lite-mode","privacy-battery":"privacy",download:"download",faq:"faq",support:"support"};
  const key = location.hash.slice(1);
  if (document.body.classList.contains("index") && Object.hasOwn(legacy, key))
    location.replace(legacy[key] + ".html");
  if (document.querySelector("#preview")) {
  const preview = document.getElementById("preview");
  const shots = document.querySelectorAll("[data-shot]");
  const captions = ["Clean Home", "App drawer", "Local search", "Screen recording"];
  document.querySelector(".switcher").hidden = false;
  shots.forEach((button, index) => {
    button.onclick = () => {
      const stop = index === 3 && button.getAttribute("aria-pressed") === "true";
      const next = stop ? 0 : index;
      shots.forEach((el, i) => el.setAttribute("aria-pressed", String(next === i)));
      shots[3].textContent = next === 3 ? "Stop GIF" : "Play GIF";
      preview.src = "assets/" + shots[next].dataset.shot;
      preview.alt = "Sahaj Launcher · " + captions[next];
      document.getElementById("caption").textContent = "Android 13 · " + captions[next];
    };
  });

  }
  if (document.querySelector("#iconGrid")) {
  /* ---- icon gallery: 10 treatments x 10 shapes from one sprite ---- */
  var treatments = ["Original", "Mono Accent", "Grayscale", "Pastel",
    "Neon Edge", "Glass", "Dark", "Light", "Duotone", "Dot"];
  var shapes = ["Circle", "Rounded", "Squircle", "Square", "Teardrop",
    "Hexagon", "Diamond", "Pill", "Arch", "Original"];
  var grid = document.getElementById("iconGrid");
  var countEl = document.getElementById("galleryCount");
  var select = document.getElementById("treatmentFilter");
  var cells = [];

  treatments.forEach(function (name, t) {
    var opt = document.createElement("option");
    opt.value = String(t);
    opt.textContent = name;
    select.appendChild(opt);
  });

  for (var t = 0; t < 10; t++) {
    for (var s = 0; s < 10; s++) {
      var index = t * 10 + s;               /* index = treatment*10 + shape */
      var isFree = true;
      var fig = document.createElement("figure");
      fig.className = "icon-cell";
      fig.dataset.tier = isFree ? "free" : "pro";
      fig.dataset.treatment = String(t);

      var badge = document.createElement("span");
      badge.className = "badge " + (isFree ? "free" : "pro");
      badge.textContent = isFree ? "FREE" : "PRO";
      fig.appendChild(badge);

      var sprite = document.createElement("div");
      sprite.className = "sprite";
      sprite.setAttribute("role", "img");
      sprite.setAttribute("aria-label",
        shapes[s] + " shape, " + treatments[t] + " treatment icon style");
      /* 10x10 sprite: background-size 1000%, position in ninths */
      sprite.style.backgroundPosition =
        (s * 100 / 9) + "% " + (t * 100 / 9) + "%";
      fig.appendChild(sprite);

      var cap = document.createElement("figcaption");
      var strong = document.createElement("b");
      strong.textContent = shapes[s] + " · " + treatments[t];
      cap.appendChild(strong);
      cap.appendChild(document.createTextNode(
        isFree ? "Free" : "Pro"));
      fig.appendChild(cap);

      grid.appendChild(fig);
      cells.push(fig);
    }
  }

  document.querySelector(".gallery-tools").hidden = false;
  var tierFilter = "all";
  function applyFilter() {
    var treatment = select.value;
    var shown = 0, shownFree = 0, shownPro = 0;
    cells.forEach(function (cell) {
      var ok = (tierFilter === "all" || cell.dataset.tier === tierFilter) &&
               (treatment === "all" || cell.dataset.treatment === treatment);
      cell.hidden = !ok;
      if (ok) {
        shown++;
        if (cell.dataset.tier === "free") shownFree++; else shownPro++;
      }
    });
    countEl.innerHTML = "Showing <b>" + shown + "</b> of 100 icon styles — " +
      "all free.";
  }
  document.querySelectorAll("[data-filter]").forEach(function (btn) {
    btn.addEventListener("click", function () {
      tierFilter = btn.dataset.filter;
      select.value = "all";
      document.querySelectorAll("[data-filter]").forEach(function (b) {
        b.setAttribute("aria-pressed", b === btn ? "true" : "false");
      });
      applyFilter();
    });
  });
  select.addEventListener("change", () => {
    tierFilter = "all";
    document.querySelectorAll("[data-filter]").forEach(btn =>
      btn.setAttribute("aria-pressed", String(btn.dataset.filter === "all")));
    applyFilter();
  });
  applyFilter();
  }
})();
