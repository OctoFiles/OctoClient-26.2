(() => {
  "use strict";

  const $ = (id) => document.getElementById(id);
  const els = {
    sections: $("sections"),
    chips: $("chips"),
    loading: $("loading"),
    offline: $("offline"),
    statusPill: $("statusPill"),
    statusText: $("statusText"),
    activeCount: $("activeCount"),
    totalCount: $("totalCount"),
    ringFg: $("ringFg"),
    allBtn: $("allBtn"),
    clearBtn: $("clearBtn"),
    search: $("search"),
    searchClear: $("searchClear"),
    toast: $("toast"),
    retryBtn: $("retryBtn"),
    installBtn: $("installBtn"),
    hostInfo: $("hostInfo"),
    fx: $("fx"),
    fullCard: $("fullCard"),
    fullTitle: $("fullTitle"),
    fullText: $("fullText"),
    fullBtn: $("fullBtn"),
    ignBtn: $("ignBtn"),
    ignLabel: $("ignLabel"),
    ignWarn: $("ignWarn"),
    ignWarnTitle: $("ignWarnTitle"),
    ignWarnText: $("ignWarnText"),
    ignWarnBtn: $("ignWarnBtn"),
    ignModal: $("ignModal"),
    ignInput: $("ignInput"),
    ignNote: $("ignNote"),
    ignSave: $("ignSave"),
    ignClose: $("ignClose"),
    prevModal: $("prevModal"),
    prevImg: $("prevImg"),
    prevFallback: $("prevFallback"),
    prevType: $("prevType"),
    prevName: $("prevName"),
    prevHint: $("prevHint"),
    prevToggle: $("prevToggle"),
    prevClose: $("prevClose"),
    onlineList: $("onlineList"),
    apiStatus: $("apiStatus"),
    apiLogs: $("apiLogs"),
    apiMeta: $("apiMeta"),
  };
  const HAS_BRIDGE = typeof window.OctoBridge !== "undefined";
  const API_KEY = new URLSearchParams(location.search).get("key") || "";
  function withKey(path) {
    if (!API_KEY) return path;
    return path + (path.includes("?") ? "&" : "?") + "key=" + encodeURIComponent(API_KEY);
  }
  let uploadBusy = false;
  let ignModalOpen = false;
  let previewToken = null;
  let previewItem = null;
  let previewObserver = null;
  let warnedMismatch = "";
  let stateEtag = "";
  let activitySig = "";
  let queryTimer = null;

  const GROUP_ICONS = {
    CAPE: "🧣",
    BANDANA: "🥷",
    WINGS: "🪽",
    HAT: "🎩",
    ACCESSORY: "🧸",
    AURA: "✨",
    HALO: "😇",
    COLORED_NAME: "🎨",
    NAME_TEXT: "🔤",
    SHIELD: "🛡️",
    SPRAY: "🎨",
    PET: "🐾",
    PLAYER_PET: "🐾",
    MASK: "🎭",
    EYES: "👁️",
    MOUTH: "👄",
    NOSE: "👃",
    EARS: "👂",
    NECK: "📿",
    TAIL: "🦊",
    BACK: "🎒",
    BOOTS: "👢",
    BELT: "🧵",
    BOW: "🏹",
    SWORD: "⚔️",
    PROJECTILE: "💥",
    ARM_BAND: "🎗️",
    INSIDER_NAMETAG_ICON: "🏷️",
    BLC_NAMETAG_ICON: "🏷️",
    INSIDER_NAMETAG_BORDER: "🖼️",
  };

  const MAX_RING = 2 * Math.PI * 50;
  let data = null;
  let ownedSet = new Set();
  let tokenIndex = new Map();
  let cardIndex = new Map();
  let structureKey = "";
  let activeChip = "ALL";
  let query = "";
  let lastActionAt = 0;
  let pending = 0;
  let pollTimer = null;
  let activityTimer = null;
  let toastTimer = null;
  let online = false;
  let deferredInstall = null;

  function haptic(ms = 8) {
    try { if (navigator.vibrate) navigator.vibrate(ms); } catch (_) {}
  }

  function toast(text, error = false) {
    els.toast.textContent = text;
    els.toast.classList.toggle("err", error);
    els.toast.classList.add("show");
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => els.toast.classList.remove("show"), 1700);
  }

  async function api(path, options) {
    const response = await fetch(withKey(path), {
      cache: "no-store",
      headers: { "Content-Type": "application/json" },
      ...options,
    });
    if (!response.ok) throw new Error("HTTP " + response.status);
    return response.json();
  }

  async function fetchState(force) {
    const headers = {};
    if (stateEtag && !force) headers["If-None-Match"] = stateEtag;
    const response = await fetch(withKey("/api/state"), { cache: "no-store", headers });
    if (response.status === 304) return { notModified: true };
    if (!response.ok) throw new Error("HTTP " + response.status);
    const etag = response.headers.get("ETag");
    if (etag) stateEtag = etag;
    return { notModified: false, data: await response.json() };
  }

  function setOnline(value) {
    online = value;
    els.offline.classList.toggle("hidden", value);
    els.statusPill.classList.toggle("off", !value);
    els.statusText.textContent = value ? "Verbunden" : "Offline";
  }

  function findItem(token) {
    const hit = tokenIndex.get(token);
    return hit ? { group: hit.group, item: hit.item, card: cardIndex.get(token) } : null;
  }

  function escapeHtml(text) {
    return String(text).replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
  }

  function computeStructureKey(next) {
    if (next.catalogRev) {
      return next.catalogRev + "|" + next.groups.map((g) => g.id + ":" + g.items.length).join(",");
    }
    return next.groups.map((g) => g.id + ":" + g.items.length).join(",") + "|" + next.total;
  }

  function rebuildIndex() {
    tokenIndex = new Map();
    for (const group of data.groups) {
      group.label = group.label || group.id;
      for (const item of group.items) tokenIndex.set(item.token, { group, item });
    }
  }

  function buildChips() {
    const chips = [{ id: "ALL", label: "Alle", count: data.total }];
    for (const group of data.groups) {
      chips.push({ id: group.id, label: group.label, count: group.items.length });
    }
    const fragment = document.createDocumentFragment();
    for (const chip of chips) {
      const btn = document.createElement("button");
      btn.className = "chip" + (activeChip === chip.id ? " active" : "");
      btn.dataset.chip = chip.id;
      btn.innerHTML = `<span>${escapeHtml(chip.label)}</span><b>${chip.count}</b>`;
      btn.addEventListener("click", () => {
        activeChip = chip.id;
        haptic(6);
        applyFilters();
        updateChips();
      });
      fragment.appendChild(btn);
    }
    els.chips.replaceChildren(fragment);
  }

  function updateChips() {
    if (!data) return;
    for (const chip of els.chips.children) {
      const id = chip.dataset.chip;
      chip.classList.toggle("active", id === activeChip);
      let anyActive = false;
      if (id !== "ALL") {
        const group = data.groups.find((g) => g.id === id);
        anyActive = !!group && group.items.some((i) => i.active);
      }
      chip.classList.toggle("has-active", id !== "ALL" && anyActive);
    }
  }

  function buildSections() {
    cardIndex = new Map();
    previewObserver = null;
    const rootFragment = document.createDocumentFragment();
    let index = 0;
    for (const group of data.groups) {
      const section = document.createElement("section");
      section.className = "section";
      section.dataset.group = group.id;
      const head = document.createElement("div");
      head.className = "section-head";
      head.innerHTML = `<span class="dot"></span><h3>${escapeHtml(group.label)}</h3><span class="count" data-count="${escapeHtml(group.id)}">0/${group.items.length}</span>`;
      section.appendChild(head);
      const grid = document.createElement("div");
      grid.className = "grid-cards";
      const icon = GROUP_ICONS[group.id] || "✦";
      const gridFragment = document.createDocumentFragment();
      for (const item of group.items) {
        const card = document.createElement("button");
        card.type = "button";
        card.className = "card";
        card.dataset.token = item.token;
        card.dataset.group = group.id;
        card.dataset.name = (item.name + " " + item.token).toLowerCase();
        card.style.setProperty("--i", String(index++ % 14));
        const hasPreview = !!item.catalog;
        card.innerHTML = `
          <span class="ico thumb${hasPreview ? " can-preview" : ""}" data-icon="${icon}">
            <span class="ico-fallback">${icon}</span>
            ${hasPreview ? '<img alt="" loading="lazy" decoding="async">' : ""}
          </span>
          <span class="meta">
            <span class="name">${escapeHtml(item.name)}</span>
            <span class="tag">${item.catalog ? "Katalog" : "Built-in"}</span>
          </span>
          <span class="check">✓</span>`;
        card.addEventListener("click", () => onToggle(item.token, card));
        if (hasPreview) {
          const thumb = card.querySelector(".thumb");
          thumb.addEventListener("click", (event) => {
            event.stopPropagation();
            openPreview(item);
          });
          observeThumb(thumb, item.token);
        }
        cardIndex.set(item.token, card);
        gridFragment.appendChild(card);
      }
      grid.appendChild(gridFragment);
      section.appendChild(grid);
      rootFragment.appendChild(section);
    }
    if (!data.groups.length) {
      const empty = document.createElement("div");
      empty.className = "empty";
      empty.innerHTML = "<strong>Keine Cosmetics gefunden</strong>Die Steuerung meldet keine verfügbaren Cosmetics.";
      rootFragment.appendChild(empty);
    }
    els.sections.replaceChildren(rootFragment);
    rebuildIndex();
  }

  function observeThumb(thumb, token) {
    const img = thumb.querySelector("img");
    if (!img) return;
    if (!("IntersectionObserver" in window)) {
      img.src = withKey("/api/preview?token=" + encodeURIComponent(token) + "&size=128");
      img.addEventListener("load", () => thumb.classList.add("has-img"));
      return;
    }
    if (!previewObserver) {
      previewObserver = new IntersectionObserver((entries) => {
        for (const entry of entries) {
          if (!entry.isIntersecting) continue;
          previewObserver.unobserve(entry.target);
          const targetImg = entry.target.querySelector("img");
          const card = entry.target.closest(".card");
          if (!targetImg || !card) continue;
          targetImg.addEventListener("load", () => {
            targetImg.classList.add("loaded");
            entry.target.classList.add("has-img");
          });
          targetImg.addEventListener("error", () => {
            targetImg.removeAttribute("src");
            entry.target.classList.remove("has-img");
          });
          targetImg.src = withKey("/api/preview?token=" + encodeURIComponent(card.dataset.token) + "&size=128");
        }
      }, { rootMargin: "240px 0px" });
    }
    previewObserver.observe(thumb);
  }

  function isOwned(token) {
    return ownedSet.has(token);
  }

  function updatePreviewToggle(found) {
    if (!found) return;
    const owned = isOwned(found.item.token);
    els.prevToggle.classList.toggle("active", !!found.item.active && !owned);
    els.prevToggle.classList.toggle("locked", owned);
    els.prevToggle.disabled = owned;
    if (owned) {
      els.prevToggle.textContent = "Hat der User schon";
      els.prevHint.textContent = "Dieses Cosmetic ist für " + ((data && data.ownedName) || "diesen User") + " gesperrt.";
    } else {
      els.prevToggle.textContent = found.item.active ? "Ausschalten" : "Aktivieren";
    }
  }

  async function openPreview(item) {
    previewItem = item;
    previewToken = item.token;
    els.prevName.textContent = item.name;
    els.prevType.textContent = item.groupLabel || item.token.split(":")[0] || "COSMETIC";
    els.prevHint.textContent = "";
    els.prevImg.classList.remove("loaded");
    els.prevImg.removeAttribute("src");
    els.prevFallback.classList.remove("hidden");
    els.prevModal.classList.remove("hidden");
    const found = findItem(item.token);
    if (found) {
      els.prevType.textContent = found.group.label || found.group.id;
      updatePreviewToggle(found);
    }
    if (!item.catalog) {
      els.prevHint.textContent = "Für Built-in-Cosmetics gibt es keine Katalog-Vorschau.";
      return;
    }
    const url = withKey("/api/preview?token=" + encodeURIComponent(item.token) + "&size=320");
    els.prevImg.onload = () => {
      if (previewToken !== item.token) return;
      els.prevFallback.classList.add("hidden");
      els.prevImg.classList.add("loaded");
    };
    els.prevImg.onerror = () => {
      if (previewToken !== item.token) return;
      els.prevImg.classList.remove("loaded");
      els.prevFallback.classList.remove("hidden");
      if (!isOwned(item.token)) {
        els.prevHint.textContent = data && !data.externalInstalled
          ? "Vorschau erscheint nach dem Full-Cosmetics-Install."
          : "Keine Vorschau für dieses Cosmetic verfügbar.";
      }
    };
    els.prevImg.src = url;
  }

  function closePreview() {
    previewToken = null;
    previewItem = null;
    els.prevModal.classList.add("hidden");
    els.prevImg.removeAttribute("src");
  }

  function updatePrevModal() {
    if (!previewToken) return;
    const found = findItem(previewToken);
    if (found) updatePreviewToggle(found);
  }

  function setIgnNote(text, ok = false) {
    els.ignNote.textContent = text || "";
    els.ignNote.classList.toggle("ok", !!ok);
  }

  function openIgnModal() {
    ignModalOpen = true;
    setIgnNote("");
    els.ignInput.value = (data && data.ign) || "";
    els.ignClose.classList.remove("hidden");
    els.ignModal.classList.remove("hidden");
    setTimeout(() => els.ignInput.focus(), 80);
  }

  function closeIgnModal() {
    ignModalOpen = false;
    els.ignModal.classList.add("hidden");
  }

  async function saveIgn() {
    const ign = els.ignInput.value.trim();
    if (!/^[A-Za-z0-9_]{3,16}$/.test(ign)) {
      setIgnNote("Bitte 3–16 Zeichen: Buchstaben, Zahlen oder _.", false);
      haptic(20);
      return;
    }
    els.ignSave.disabled = true;
    try {
      const res = await api("/api/ign", { method: "POST", body: JSON.stringify({ ign }) });
      if (!res.ok) {
        setIgnNote(res.error || "IGN konnte nicht gespeichert werden.", false);
        return;
      }
      if (data) data.ign = res.ign;
      const player = (res.playerName || (data && data.playerName) || "").trim();
      const matches = !player || player.toLowerCase() === res.ign.toLowerCase();
      setIgnNote(matches ? "IGN gespeichert ✓" : "Gespeichert – greift, sobald " + res.ign + " in Minecraft eingeloggt ist.", true);
      haptic(16);
      if (!matches) {
        toast("IGN gesetzt: " + res.ign + " (Account: " + player + ")", true);
      } else {
        toast("IGN gesetzt: " + res.ign + " – Cosmetics greifen ✦");
      }
      ignModalOpen = false;
      els.ignModal.classList.add("hidden");
      await refreshNow(true);
      scheduleRefresh(900);
    } catch (_) {
      setIgnNote("Keine Verbindung zum PC.", false);
    } finally {
      els.ignSave.disabled = false;
    }
  }

  function updateIgnUi() {
    if (!data) return;
    const ign = (data.ign || "").trim();
    const player = (data.playerName || "").trim();
    const mismatch = !!ign && !!player && ign.toLowerCase() !== player.toLowerCase();
    els.ignLabel.textContent = ign || "IGN fehlt";
    els.ignBtn.classList.toggle("missing", !ign);
    els.ignBtn.classList.toggle("mismatch", mismatch);
    els.ignBtn.title = ign
      ? (mismatch ? "IGN " + ign + " passt nicht zu " + player : "IGN: " + ign + " · " + player)
      : "Minecraft-IGN eingeben";
    if (!ign) {
      const active = Number(data.active || 0);
      els.ignWarnTitle.textContent = "Noch keine IGN gewählt";
      els.ignWarnText.textContent = active > 0
        ? active + " Cosmetics ausgewählt – IGN eingeben, damit der Account sie bekommt."
        : "Cosmetics auswählen und danach die Minecraft-IGN eingeben.";
      els.ignWarnBtn.textContent = "IGN eingeben";
      els.ignWarn.classList.remove("hidden");
      warnedMismatch = "";
      return;
    }
    els.ignWarnBtn.textContent = "Ändern";
    els.ignWarnTitle.textContent = "Cosmetics nur für " + ign;
    els.ignWarn.classList.toggle("hidden", !(player && mismatch));
    if (mismatch) {
      els.ignWarnText.textContent = "Eingeloggt in Minecraft: " + player + " – Cosmetics greifen, sobald " + ign + " eingeloggt ist.";
      if (warnedMismatch !== ign + "|" + player) {
        warnedMismatch = ign + "|" + player;
        toast("IGN " + ign + " passt nicht zu " + player, true);
      }
    } else {
      warnedMismatch = "";
    }
  }

  function handleActionError(res) {
    if (!res || res.ok !== false) return false;
    if (res.error === "ign_required") {
      toast("Zuerst deine Minecraft-IGN eingeben", true);
      openIgnModal();
    } else if (res.error === "ign_mismatch") {
      toast("IGN " + (res.ign || "") + " passt nicht zu " + (res.playerName || "?"), true);
    } else if (res.error === "owned") {
      toast((res.name || "Cosmetic") + " hat der User schon – gesperrt", true);
    } else {
      toast(res.error || "Aktion fehlgeschlagen", true);
    }
    return true;
  }

  function renderData(next, fullBuild = false) {
    data = next;
    ownedSet = new Set(next.owned || []);
    const key = computeStructureKey(next);
    if (fullBuild || key !== structureKey) {
      structureKey = key;
      if (activeChip !== "ALL" && !next.groups.some((g) => g.id === activeChip)) activeChip = "ALL";
      rebuildIndex();
      buildChips();
      buildSections();
    } else {
      rebuildIndex();
    }
    applyState();
    updatePrevModal();
    updateIgnUi();
    applyFilters();
  }

  function applyState() {
    if (!data) return;
    let activeTotal = 0;
    for (const group of data.groups) {
      let count = 0;
      for (const item of group.items) {
        const owned = ownedSet.has(item.token);
        const active = !!item.active && !owned;
        if (active) count++;
        const card = cardIndex.get(item.token);
        if (!card) continue;
        if (card.classList.contains("active") !== active) card.classList.toggle("active", active);
        if (card.classList.contains("owned") !== owned) card.classList.toggle("owned", owned);
        const tag = card.querySelector(".tag");
        if (tag) {
          const label = owned ? "Hat User schon" : (item.catalog ? "Katalog" : "Built-in");
          if (tag.textContent !== label) tag.textContent = label;
        }
      }
      activeTotal += count;
      const countEl = els.sections.querySelector(`[data-count="${CSS.escape(group.id)}"]`);
      if (countEl) {
        const text = `${count}/${group.items.length}`;
        if (countEl.textContent !== text) countEl.textContent = text;
      }
    }
    els.activeCount.textContent = String(activeTotal);
    els.totalCount.textContent = String(data.total);
    renderFullCard();
    const ratio = data.total > 0 ? Math.min(1, activeTotal / Math.max(1, data.groups.length)) : 0;
    els.ringFg.style.strokeDashoffset = String(MAX_RING * (1 - ratio));
    updateChips();
  }

  function renderFullCard() {
    if (!data || uploadBusy) return;
    const card = els.fullCard;
    const installed = !!data.externalInstalled;
    const restart = !!data.restartRequired;
    if (installed) {
      card.classList.add("hidden");
      return;
    }
    card.classList.remove("hidden");
    card.classList.toggle("done", restart);
    if (restart) {
      els.fullTitle.textContent = "Full-Cosmetics installiert ✓";
      els.fullText.textContent = "Minecraft neu starten – danach sind alle 3.397 Full-Cosmetics verfügbar.";
      els.fullBtn.classList.add("hidden");
      return;
    }
    els.fullBtn.classList.remove("hidden");
    els.fullTitle.textContent = "Full-Cosmetics Pack";
    els.fullText.textContent = HAS_BRIDGE
      ? "3.397 Cosmetics aus der Full-Version auf den PC übertragen (~120 MB)."
      : "Installiere die OctoClient-Dev APK, um die Full-Cosmetics zu übertragen.";
    els.fullBtn.textContent = HAS_BRIDGE ? "Auf PC installieren" : "Nur in der App";
    els.fullBtn.disabled = !HAS_BRIDGE;
  }

  function onInstallFull() {
    if (!HAS_BRIDGE || uploadBusy) return;
    uploadBusy = true;
    haptic(18);
    const card = els.fullCard;
    card.classList.add("busy");
    els.fullTitle.textContent = "Übertrage Full-Cosmetics…";
    els.fullText.textContent = "Bitte App offen lassen. Die Dateien gehen direkt an den PC.";
    els.fullBtn.disabled = true;
    els.fullBtn.textContent = "Läuft…";
    window.OctoBridgeResult = (result) => {
      uploadBusy = false;
      card.classList.remove("busy");
      els.fullBtn.disabled = false;
      let res = result;
      if (typeof result === "string") {
        try { res = JSON.parse(result); } catch (_) { res = { ok: false, error: result }; }
      }
      if (res && res.ok) {
        toast("Full-Cosmetics übertragen – Minecraft neu starten ✦");
        refreshNow(true);
      } else {
        toast((res && res.error) || "Übertragung fehlgeschlagen", true);
        renderFullCard();
      }
    };
    try {
      window.OctoBridge.uploadCosmetics();
    } catch (_) {
      uploadBusy = false;
      card.classList.remove("busy");
      els.fullBtn.disabled = false;
      toast("Übertragung konnte nicht starten", true);
      renderFullCard();
    }
  }

  function applyFilters() {
    const q = query.trim().toLowerCase();
    let shown = 0;
    for (const section of els.sections.querySelectorAll(".section")) {
      const groupId = section.dataset.group;
      const chipOk = activeChip === "ALL" || activeChip === groupId;
      let visibleInSection = 0;
      const cards = section.querySelectorAll(".card");
      for (const card of cards) {
        const ok = chipOk && (!q || card.dataset.name.includes(q) || card.dataset.group.toLowerCase().includes(q));
        if (card.classList.contains("hidden") === ok) card.classList.toggle("hidden", !ok);
        if (ok) visibleInSection++;
      }
      const hideSection = !chipOk || (q && visibleInSection === 0);
      const display = hideSection ? "none" : "";
      if (section.style.display !== display) section.style.display = display;
      shown += visibleInSection;
    }
    let empty = els.sections.querySelector(".empty");
    if (!shown && data && data.groups.length) {
      if (!empty) {
        empty = document.createElement("div");
        empty.className = "empty";
        empty.innerHTML = "<strong>Nichts gefunden</strong>Versuche einen anderen Suchbegriff.";
        els.sections.appendChild(empty);
      }
      empty.style.display = "";
    } else if (empty) {
      empty.style.display = "none";
    }
  }

  async function onToggle(token, card) {
    const found = findItem(token);
    if (!found) return;
    if (isOwned(token)) {
      haptic(18);
      toast(found.item.name + " hat der User schon – gesperrt", true);
      return;
    }
    const wasActive = found.item.active;
    lastActionAt = Date.now();
    for (const item of found.group.items) item.active = false;
    if (!wasActive) found.item.active = true;
    applyState();
    if (card) {
      card.classList.remove("pop");
      void card.offsetWidth;
      card.classList.add("pop");
    }
    haptic(wasActive ? 6 : 14);
    pending++;
    try {
      const res = await api("/api/toggle", { method: "POST", body: JSON.stringify({ token }) });
      if (res && res.ok === false) {
        found.item.active = wasActive;
        applyState();
        setOnline(true);
        handleActionError(res);
        return;
      }
      setOnline(true);
      toast(wasActive ? `${found.item.name} ausgezogen` : `${found.item.name} aktiviert ✦`);
      updatePrevModal();
      scheduleRefresh(120);
      refreshActivity();
      if (!wasActive && data && !data.ign && !ignModalOpen) {
        openIgnModal();
        setIgnNote("Cosmetics ausgewählt – jetzt IGN eingeben, damit der Account sie bekommt.", true);
      }
    } catch (_) {
      found.item.active = wasActive;
      applyState();
      setOnline(false);
      toast("Aktion fehlgeschlagen – keine Verbindung", true);
    } finally {
      pending--;
    }
  }

  async function onAll() {
    if (!data) return;
    haptic(20);
    burstConfetti();
    pending++;
    try {
      els.allBtn.disabled = true;
      const res = await api("/api/all", { method: "POST", body: "{}" });
      if (res && res.ok === false) {
        setOnline(true);
        handleActionError(res);
        return;
      }
      setOnline(true);
      toast("Alle freien Kategorien aktiviert ✦");
      await refreshNow(true);
      refreshActivity();
      if (data && !data.ign && !ignModalOpen) {
        openIgnModal();
        setIgnNote("Cosmetics ausgewählt – jetzt IGN eingeben, damit der Account sie bekommt.", true);
      }
    } catch (_) {
      setOnline(false);
      toast("Konnte nicht aktivieren", true);
    } finally {
      pending--;
      els.allBtn.disabled = false;
    }
  }

  async function onClear() {
    if (!data) return;
    haptic(12);
    pending++;
    try {
      const res = await api("/api/clear", { method: "POST", body: "{}" });
      if (res && res.ok === false) {
        setOnline(true);
        handleActionError(res);
        return;
      }
      setOnline(true);
      toast("Alles ausgezogen");
      await refreshNow(true);
      refreshActivity();
    } catch (_) {
      setOnline(false);
      toast("Konnte nicht ausschalten", true);
    } finally {
      pending--;
    }
  }

  async function refreshNow(force = false) {
    if (pending > 0) return;
    try {
      const result = await fetchState(force);
      if (pending > 0) return;
      if (result.notModified) {
        setOnline(true);
        if (!data) return refreshNow(true);
        return;
      }
      setOnline(true);
      renderData(result.data);
    } catch (_) {
      setOnline(false);
    }
  }

  function scheduleRefresh(delay = 0) {
    clearTimeout(pollTimer);
    pollTimer = setTimeout(async () => {
      if (pending === 0 && Date.now() - lastActionAt > 180) {
        await refreshNow();
      }
      scheduleRefresh(1800);
    }, delay || 1800);
  }

  function startPolling() {
    scheduleRefresh(200);
  }

  // ---------- Online & API activity ----------
  function renderActivity(activity) {
    if (!activity || !activity.ok) return;
    const local = activity.local || {};
    const apiInfo = activity.api || {};
    const logs = activity.logs || [];
    const players = apiInfo.players || [];
    const sig = JSON.stringify([
      local.name, local.running, local.server, apiInfo.ok, apiInfo.entries, apiInfo.error,
      players.map((p) => p.name + ":" + p.target).join(","),
      logs.length ? logs[logs.length - 1].t : 0, logs.length,
    ]);
    if (sig === activitySig) return;
    activitySig = sig;

    const localLine = local.running
      ? `<div class="online-row"><span class="online-dot on"></span><b>${escapeHtml(local.name || local.ign || "Spieler")}</b><small>${escapeHtml(local.server || "Minecraft läuft")}</small></div>`
      : `<div class="online-row"><span class="online-dot"></span><b>${escapeHtml(local.name || local.ign || "Kein Spieler")}</b><small>Minecraft aus</small></div>`;
    const playerLines = players.length
      ? players.map((p) => `<div class="online-row"><span class="online-dot api"></span><b>${escapeHtml(p.name)}</b><small>${p.target ? "Ziel-User" : "Loadout in API"}</small></div>`).join("")
      : `<div class="online-row muted"><span class="online-dot"></span><small>Keine Loadouts in der API</small></div>`;
    els.onlineList.innerHTML = localLine + playerLines;

    const statusOk = apiInfo.ok === true;
    els.apiMeta.textContent = apiInfo.url || "";
    els.apiStatus.innerHTML = statusOk
      ? `<span class="api-pill ok">API online</span><span>${Number(apiInfo.entries || 0)} Loadout(s)</span><span>${apiInfo.lastAt ? new Date(apiInfo.lastAt).toLocaleTimeString("de-DE") : ""}</span>`
      : `<span class="api-pill err">API ${apiInfo.ok === false ? "Fehler" : "…"}</span><span>${escapeHtml(apiInfo.error || "")}</span>`;

    if (!logs.length) {
      els.apiLogs.innerHTML = `<div class="log-row muted">Noch keine Ereignisse</div>`;
      return;
    }
    const rows = [];
    for (let i = logs.length - 1; i >= Math.max(0, logs.length - 40); i--) {
      const entry = logs[i];
      const time = new Date(entry.t).toLocaleTimeString("de-DE");
      rows.push(`<div class="log-row"><span>${time}</span><p>${escapeHtml(entry.msg)}</p></div>`);
    }
    els.apiLogs.innerHTML = rows.join("");
  }

  async function refreshActivity() {
    try {
      const activity = await api("/api/activity");
      renderActivity(activity);
    } catch (_) {
      if (els.apiStatus) {
        els.apiStatus.innerHTML = `<span class="api-pill err">Offline</span>`;
      }
    } finally {
      clearTimeout(activityTimer);
      activityTimer = setTimeout(refreshActivity, 4000);
    }
  }

  // ---------- Confetti ----------
  const fx = els.fx;
  const ctx = fx.getContext("2d");
  let particles = [];
  let fxRunning = false;
  function resizeFx() {
    const dpr = Math.min(2, window.devicePixelRatio || 1);
    fx.width = Math.floor(innerWidth * dpr);
    fx.height = Math.floor(innerHeight * dpr);
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
  }
  function burstConfetti() {
    resizeFx();
    const colors = ["#ff2d55", "#ff7a45", "#ffd166", "#7b2dff", "#3ee08a", "#ffffff"];
    for (let i = 0; i < 70; i++) {
      const angle = -Math.PI / 2 + (Math.random() - 0.5) * 1.8;
      const speed = 6 + Math.random() * 8;
      particles.push({
        x: innerWidth / 2 + (Math.random() - 0.5) * 80,
        y: innerHeight * 0.32,
        vx: Math.cos(angle) * speed,
        vy: Math.sin(angle) * speed - 2,
        size: 4 + Math.random() * 5,
        color: colors[(Math.random() * colors.length) | 0],
        rot: Math.random() * Math.PI,
        vr: (Math.random() - 0.5) * 0.3,
        life: 1,
      });
    }
    if (!fxRunning) {
      fxRunning = true;
      requestAnimationFrame(stepFx);
    }
  }
  function stepFx() {
    ctx.clearRect(0, 0, innerWidth, innerHeight);
    particles = particles.filter((p) => p.life > 0 && p.y < innerHeight + 40);
    for (const p of particles) {
      p.vy += 0.28;
      p.vx *= 0.985;
      p.x += p.vx;
      p.y += p.vy;
      p.rot += p.vr;
      p.life -= 0.012;
      ctx.save();
      ctx.translate(p.x, p.y);
      ctx.rotate(p.rot);
      ctx.globalAlpha = Math.max(0, p.life);
      ctx.fillStyle = p.color;
      ctx.fillRect(-p.size / 2, -p.size / 3, p.size, p.size * 0.66);
      ctx.restore();
    }
    if (particles.length) {
      requestAnimationFrame(stepFx);
    } else {
      fxRunning = false;
    }
  }

  // ---------- Boot ----------
  els.allBtn.addEventListener("click", onAll);
  els.fullBtn.addEventListener("click", onInstallFull);
  els.ignBtn.addEventListener("click", openIgnModal);
  els.ignWarnBtn.addEventListener("click", openIgnModal);
  els.ignSave.addEventListener("click", saveIgn);
  els.ignClose.addEventListener("click", closeIgnModal);
  els.ignInput.addEventListener("keydown", (event) => {
    if (event.key === "Enter") {
      event.preventDefault();
      saveIgn();
    }
  });
  els.prevClose.addEventListener("click", closePreview);
  els.prevModal.addEventListener("click", (event) => {
    if (event.target === els.prevModal) closePreview();
  });
  els.prevToggle.addEventListener("click", async () => {
    if (!previewToken || els.prevToggle.disabled) return;
    const token = previewToken;
    const card = cardIndex.get(token) || null;
    await onToggle(token, card);
    updatePrevModal();
  });
  els.clearBtn.addEventListener("click", onClear);
  els.retryBtn.addEventListener("click", () => { refreshNow(true); refreshActivity(); });
  els.search.addEventListener("input", () => {
    query = els.search.value;
    els.searchClear.classList.toggle("hidden", !query);
    clearTimeout(queryTimer);
    queryTimer = setTimeout(applyFilters, 110);
  });
  els.searchClear.addEventListener("click", () => {
    els.search.value = "";
    query = "";
    els.searchClear.classList.add("hidden");
    applyFilters();
    els.search.focus();
  });
  els.hostInfo.textContent = location.host;

  window.addEventListener("beforeinstallprompt", (event) => {
    event.preventDefault();
    deferredInstall = event;
    els.installBtn.classList.remove("hidden");
  });
  els.installBtn.addEventListener("click", async () => {
    if (!deferredInstall) return;
    deferredInstall.prompt();
    await deferredInstall.userChoice.catch(() => {});
    deferredInstall = null;
    els.installBtn.classList.add("hidden");
  });

  async function boot() {
    resizeFx();
    await refreshNow(true);
    els.loading.classList.add("hidden");
    startPolling();
    refreshActivity();
    if ("serviceWorker" in navigator) {
      navigator.serviceWorker.register("/sw.js").catch(() => {});
    }
  }

  boot();
})();
