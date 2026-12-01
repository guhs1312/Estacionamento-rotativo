(function () {
  "use strict";

  const { origin, destinations, locations, cashPoints } = window.PARKING_DATA;
  const STORAGE_KEY = "vagaPertoDemo.v2";
  const MAX_DURATION = 120;
  const SEARCH_RADIUS_METRES = 400;
  const DEMO_MINUTE_MS = 1000;
  const DURATION_OPTIONS = [30, 60, 90, 120];
  const PAGE_TITLES = {
    "parking-detail": "Detalhes do estacionamento",
    "spot-detail": "Detalhes da vaga",
    pricing: "Tempo e tarifa",
    payment: "Escolher pagamento",
    pix: "Pagamento demonstrativo via PIX",
    cash: "Pagar em ponto físico",
    "cash-code": "Código demonstrativo",
    confirmation: "Pagamento confirmado",
    cancelled: "Pagamento cancelado",
    "payment-error": "Pagamento não confirmado",
    receipt: "Comprovante digital",
    session: "Minha sessão",
    renewal: "Renovar estacionamento",
    renewed: "Renovação confirmada",
    history: "Histórico",
    notifications: "Avisos e lembretes",
    support: "Suporte demonstrativo",
    "cash-points": "Pontos presenciais",
    more: "Mais opções",
    accessibility: "Acessibilidade"
  };
  const rootPages = new Set(["discover", "session", "history", "support", "more"]);
  const pageNames = new Set(["discover", ...Object.keys(PAGE_TITLES)]);
  const main = document.querySelector("#app-main");
  const searchSuggestions = destinations.concat(locations).map((item) => item.name);
  const navStack = [];
  let toastTimer;
  let persistenceNotice = "";
  let lastRenderedMinute = -1;

  const defaults = {
    version: 2,
    currentPage: "discover",
    parkingId: locations[0].id,
    spotCode: "",
    durationMinutes: 60,
    renewalMinutes: 30,
    plate: "BRA-2E19",
    searchQuery: "",
    destinationName: "",
    filter: "all",
    sort: "distance",
    simulateFullArea: false,
    availabilityCycle: 0,
    lastAvailabilityAt: Date.now(),
    simpleMode: false,
    simplePaymentMethod: "pix",
    remindersEnabled: true,
    reminderMinutes: 5,
    pushEnabled: true,
    smsEnabled: false,
    phone: "(11) 98765-4321",
    session: null,
    paymentDraft: null,
    history: [],
    selectedReceiptId: "",
    chatMessages: []
  };

  function validHistoryRecord(record) {
    return record && typeof record.id === "string"
      && typeof record.parkingId === "string"
      && typeof record.authCode === "string"
      && Number.isFinite(record.amount)
      && Number.isFinite(record.durationMinutes)
      && typeof record.spotCode === "string";
  }

  function restoreState() {
    try {
      const raw = window.localStorage.getItem(STORAGE_KEY);
      if (!raw) return { ...defaults };
      const saved = JSON.parse(raw);
      if (!saved || typeof saved !== "object" || saved.version !== defaults.version) {
        persistenceNotice = "Os dados salvos da demonstração não puderam ser reconhecidos. A sessão foi reiniciada.";
        return { ...defaults };
      }

      const state = { ...defaults };
      if (pageNames.has(saved.currentPage)) state.currentPage = saved.currentPage;
      if (locations.some((item) => item.id === saved.parkingId)) state.parkingId = saved.parkingId;
      if (typeof saved.spotCode === "string") state.spotCode = saved.spotCode;
      if (DURATION_OPTIONS.includes(saved.durationMinutes)) state.durationMinutes = saved.durationMinutes;
      if (DURATION_OPTIONS.includes(saved.renewalMinutes)) state.renewalMinutes = saved.renewalMinutes;
      if (typeof saved.plate === "string") state.plate = saved.plate.slice(0, 10);
      if (typeof saved.searchQuery === "string") state.searchQuery = saved.searchQuery.slice(0, 120);
      if (typeof saved.destinationName === "string"
        && destinations.some((item) => item.name === saved.destinationName)) state.destinationName = saved.destinationName;
      if (["all", "available", "low-price"].includes(saved.filter)) state.filter = saved.filter;
      if (["distance", "price", "spaces"].includes(saved.sort)) state.sort = saved.sort;
      if (typeof saved.simulateFullArea === "boolean") state.simulateFullArea = saved.simulateFullArea;
      if (Number.isInteger(saved.availabilityCycle) && saved.availabilityCycle >= 0) state.availabilityCycle = saved.availabilityCycle;
      if (Number.isFinite(saved.lastAvailabilityAt)) state.lastAvailabilityAt = saved.lastAvailabilityAt;
      if (typeof saved.simpleMode === "boolean") state.simpleMode = saved.simpleMode;
      if (["pix", "cash"].includes(saved.simplePaymentMethod)) state.simplePaymentMethod = saved.simplePaymentMethod;
      if (typeof saved.remindersEnabled === "boolean") state.remindersEnabled = saved.remindersEnabled;
      if ([3, 5, 10, 15].includes(saved.reminderMinutes)) state.reminderMinutes = saved.reminderMinutes;
      if (typeof saved.pushEnabled === "boolean") state.pushEnabled = saved.pushEnabled;
      if (typeof saved.smsEnabled === "boolean") state.smsEnabled = saved.smsEnabled;
      if (typeof saved.phone === "string") state.phone = saved.phone.slice(0, 24);
      if (Array.isArray(saved.history)) state.history = saved.history.filter(validHistoryRecord).slice(-50);
      if (typeof saved.selectedReceiptId === "string") state.selectedReceiptId = saved.selectedReceiptId;
      if (Array.isArray(saved.chatMessages)) {
        state.chatMessages = saved.chatMessages
          .filter((message) => message && ["you", "agent"].includes(message.sender) && typeof message.text === "string")
          .slice(-30);
      }
      if (saved.session && locations.some((item) => item.id === saved.session.parkingId)
        && typeof saved.session.spotCode === "string"
        && Number.isFinite(saved.session.expiresAt)
        && Number.isFinite(saved.session.durationMinutes)) {
        state.session = saved.session;
        if (typeof state.session.active !== "boolean") state.session.active = state.session.expiresAt > Date.now();
      }
      if (saved.paymentDraft && locations.some((item) => item.id === saved.paymentDraft.parkingId)
        && typeof saved.paymentDraft.spotCode === "string"
        && Number.isFinite(saved.paymentDraft.amount)) {
        state.paymentDraft = saved.paymentDraft;
      }
      return state;
    } catch (error) {
      persistenceNotice = "O navegador não conseguiu ler os dados salvos da demonstração. Você ainda pode usar o protótipo nesta página.";
      return { ...defaults };
    }
  }

  let state = restoreState();

  const normalise = (value) => String(value)
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .toLowerCase()
    .trim();

  const escapeHtml = (value) => String(value).replace(/[&<>"']/g, (character) => ({
    "&": "&amp;",
    "<": "&lt;",
    ">": "&gt;",
    "\"": "&quot;",
    "'": "&#39;"
  })[character]);

  function saveState() {
    try {
      state.version = defaults.version;
      window.localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
    } catch (error) {
      persistenceNotice = "O navegador não conseguiu salvar as alterações. A demonstração continua nesta página.";
      renderGlobalAlert();
    }
  }

  function getParking(id = state.parkingId) {
    return locations.find((parking) => parking.id === id) || locations[0];
  }

  function getSessionParking() {
    return state.session ? locations.find((parking) => parking.id === state.session.parkingId) : null;
  }

  function currentDestination() {
    return destinations.find((destination) => destination.name === state.destinationName) || origin;
  }

  function distanceTo(parking) {
    const reference = currentDestination();
    return Math.round(Math.hypot(reference.x - parking.x, reference.y - parking.y) * 2);
  }

  function isInSimulatedFullArea(parking) {
    return state.simulateFullArea && distanceTo(parking) <= SEARCH_RADIUS_METRES;
  }

  function getParkingCounts(parking) {
    if (parking.unknown) return null;

    const unavailable = parking.unavailable;
    const baseAvailable = parking.total - parking.occupied - unavailable;
    const parkingIndex = locations.indexOf(parking);
    const updateOffset = state.availabilityCycle === 0
      ? 0
      : (state.availabilityCycle + parkingIndex) % 3 - 1;
    let available = baseAvailable > 0
      ? Math.max(1, Math.min(parking.total - unavailable, baseAvailable + updateOffset))
      : 0;

    if (isInSimulatedFullArea(parking)) available = 0;

    const session = state.session;
    if (session && session.active && session.parkingId === parking.id && !isInSimulatedFullArea(parking)) {
      const spotIndex = Number(session.spotCode.split("-")[1]) - 1;
      if (Number.isInteger(spotIndex) && spotIndex >= 0 && spotIndex < available) available--;
    }

    return { available, occupied: parking.total - unavailable - available, unavailable, total: parking.total };
  }

  function spotStatus(parking, index) {
    const counts = getParkingCounts(parking);
    if (!counts) return "unknown";
    if (index < counts.available) return "available";
    if (index < counts.available + counts.occupied) return "occupied";
    return "unavailable";
  }

  function getSelectedSpotStatus() {
    const parking = getParking();
    const spotIndex = Number(state.spotCode.split("-")[1]) - 1;
    if (!Number.isInteger(spotIndex) || spotIndex < 0 || spotIndex >= parking.total) return "unavailable";
    return spotStatus(parking, spotIndex);
  }

  function formatPrice(value) {
    return Number(value).toLocaleString("pt-BR", { style: "currency", currency: "BRL" });
  }

  function formatDuration(minutes) {
    if (minutes < 60) return `${minutes} min`;
    return minutes % 60 === 0
      ? `${minutes / 60} h`
      : `${Math.floor(minutes / 60)} h ${minutes % 60} min`;
  }

  function formatTime(date) {
    return new Date(date).toLocaleTimeString("pt-BR", { hour: "2-digit", minute: "2-digit" });
  }

  function formatDate(date) {
    return new Date(date).toLocaleString("pt-BR", {
      day: "2-digit", month: "short", hour: "2-digit", minute: "2-digit"
    });
  }

  function formatDistance(metres) {
    return metres < 1000 ? `${metres} m` : `${(metres / 1000).toFixed(1).replace(".", ",")} km`;
  }

  function icon(name, extraClass = "") {
    return `<svg class="icon ${extraClass}" aria-hidden="true"><use href="#icon-${name}"></use></svg>`;
  }

  function button(label, action, className = "button button-primary", extra = "") {
    return `<button type="button" class="${className}" data-action="${action}" ${extra}>${label}</button>`;
  }

  function backHeader() {
    const title = PAGE_TITLES[state.currentPage] || "";
    return `<div class="view-heading">
      <button class="back-button" type="button" data-action="back">${icon("arrow")}<span>Voltar</span></button>
      <div><span class="eyebrow eyebrow-small">VAGA PERTO · DEMONSTRAÇÃO</span><h1>${escapeHtml(title)}</h1></div>
    </div>`;
  }

  function showToast(message) {
    const toast = document.querySelector("#toast");
    window.clearTimeout(toastTimer);
    toast.textContent = message;
    toast.classList.add("is-visible");
    toastTimer = window.setTimeout(() => toast.classList.remove("is-visible"), 3200);
  }

  function updateNavState() {
    document.querySelectorAll("[data-nav]").forEach((item) => {
      const target = item.dataset.nav;
      const isActive = target === state.currentPage
        || (target === "discover" && ["parking-detail", "spot-detail", "pricing", "payment", "pix", "cash", "cash-code", "confirmation", "cancelled", "payment-error", "receipt"].includes(state.currentPage))
        || (target === "session" && ["renewal", "renewed", "notifications"].includes(state.currentPage));
      item.classList.toggle("is-active", isActive);
      if (isActive) item.setAttribute("aria-current", "page");
      else item.removeAttribute("aria-current");
    });
  }

  function renderGlobalAlert() {
    const alert = document.querySelector("#global-alert");
    let message = "";
    let alertClass = "global-alert-info";

    if (persistenceNotice) {
      message = persistenceNotice;
      alertClass = "global-alert-warning";
    } else if (state.session && state.session.active && state.session.reminderShown && !state.session.alertDismissed) {
      message = `Lembrete demonstrativo: seu estacionamento termina às ${formatTime(state.session.endsAt)}.`;
      alertClass = "global-alert-reminder";
    } else if (state.session && !state.session.active && state.session.endedNormally) {
      message = "A demonstração desta sessão terminou. Consulte o histórico ou encontre outra vaga.";
      alertClass = "global-alert-warning";
    }

    alert.hidden = !message;
    alert.className = `global-alert ${alertClass}`;
    if (!message) {
      alert.innerHTML = "";
      return;
    }

    const sessionAction = state.session && state.session.active
      ? `<button type="button" data-nav="session">Ver sessão</button>`
      : "";
    const dismissAction = state.session && state.session.active && state.session.reminderShown
      ? `<button type="button" class="alert-dismiss" data-action="dismiss-alert" aria-label="Fechar lembrete">${icon("close")}</button>`
      : "";
    alert.innerHTML = `<span>${icon("bell")}<span>${escapeHtml(message)}</span></span>${sessionAction}${dismissAction}`;
  }

  function render() {
    if (!pageNames.has(state.currentPage)) state.currentPage = "discover";
    document.body.classList.toggle("simple-mode", state.simpleMode);
    document.querySelector("#simple-mode").checked = state.simpleMode;
    updateNavState();
    renderGlobalAlert();
    main.classList.toggle("screen-discover", state.currentPage === "discover");
    main.innerHTML = state.currentPage === "discover"
      ? renderDiscovery()
      : `${backHeader()}${renderPage()}`;
    if (state.currentPage === "discover") populateSearchSuggestions();
  }

  function populateSearchSuggestions() {
    const dataList = document.querySelector("#search-suggestions");
    if (!dataList) return;
    dataList.innerHTML = searchSuggestions.map((name) => `<option value="${escapeHtml(name)}"></option>`).join("");
  }

  function navigate(page, replace = false) {
    if (!pageNames.has(page)) {
      showToast("Esta tela ainda não está disponível na demonstração.");
      return;
    }
    if (page === state.currentPage) return;
    if (!replace) navStack.push(state.currentPage);
    state.currentPage = page;
    saveState();
    render();
    window.scrollTo({ top: 0, behavior: state.simpleMode ? "auto" : "smooth" });
    main.focus({ preventScroll: true });
  }

  function navigateRoot(page) {
    navStack.length = 0;
    navigate(page, true);
  }

  function goBack() {
    const previousPage = navStack.pop();
    state.currentPage = pageNames.has(previousPage) ? previousPage : "discover";
    saveState();
    render();
    window.scrollTo({ top: 0, behavior: "smooth" });
    main.focus({ preventScroll: true });
  }

  function setFilter(filter) {
    if (!["all", "available", "low-price"].includes(filter)) return;
    state.filter = filter;
    saveState();
    render();
  }

  function findDestination(query) {
    const value = normalise(query);
    if (!value) return null;
    return destinations.find((destination) => {
      const name = normalise(destination.name);
      return name === value || (value.length >= 4 && name.startsWith(value));
    }) || null;
  }

  function matchesSearch(parking, query) {
    const text = normalise(`${parking.name} ${parking.address} ${parking.neighborhood} ${parking.feature}`);
    return text.includes(normalise(query));
  }

  function getVisibleParkings() {
    const query = state.searchQuery.trim();
    const destinationMatch = state.destinationName && query
      && (normalise(state.destinationName) === normalise(query)
        || normalise(state.destinationName).startsWith(normalise(query)));
    let result = locations.filter((parking) => {
      if (query && !destinationMatch && !matchesSearch(parking, query)) return false;
      if (state.filter === "available") {
        if (!(getParkingCounts(parking)?.available > 0)) return false;
        if (state.simulateFullArea && distanceTo(parking) > SEARCH_RADIUS_METRES) return false;
      }
      if (state.filter === "low-price" && parking.hourlyRate > 6) return false;
      return true;
    });

    result = result.slice();
    if (state.sort === "price") {
      result.sort((first, second) => first.hourlyRate - second.hourlyRate || distanceTo(first) - distanceTo(second));
    } else if (state.sort === "spaces") {
      result.sort((first, second) => (getParkingCounts(second)?.available ?? -1) - (getParkingCounts(first)?.available ?? -1));
    } else {
      result.sort((first, second) => distanceTo(first) - distanceTo(second));
    }
    return result;
  }

  function getNearestAlternative() {
    if (!state.simulateFullArea || state.searchQuery.trim()) return null;
    return locations
      .filter((parking) => !parking.unknown
        && distanceTo(parking) > SEARCH_RADIUS_METRES
        && parking.total - parking.occupied - parking.unavailable > 0)
      .sort((first, second) => distanceTo(first) - distanceTo(second))[0] || null;
  }

  function statusInfo(parking) {
    if (parking.unknown) return { key: "unknown", label: "Indisponível para consulta", symbol: "—" };
    const counts = getParkingCounts(parking);
    if (counts.available > 0) return {
      key: "available",
      label: `${counts.available} ${counts.available === 1 ? "vaga livre" : "vagas livres"}`,
      symbol: "✓"
    };
    return { key: "full", label: "Sem vagas disponíveis", symbol: "×" };
  }

  function statusBadge(parking) {
    const status = statusInfo(parking);
    return `<span class="status-badge status-${status.key}"><span class="status-symbol" aria-hidden="true">${status.symbol}</span>${escapeHtml(status.label)}</span>`;
  }

  function renderParkingCard(parking) {
    const counts = getParkingCounts(parking);
    const spaces = parking.unknown
      ? `<span class="space-value space-unknown">—</span><span class="space-label">sem leitura confirmada</span>`
      : `<span class="space-value ${counts.available === 0 ? "space-zero" : ""}">${counts.available}</span><span class="space-label">${counts.available === 1 ? "vaga disponível" : "vagas disponíveis"}</span>`;
    return `<article class="parking-card">
      <div class="card-icon" aria-hidden="true">${icon("building")}</div>
      <div class="card-content">
        <div class="card-title-row"><h3>${escapeHtml(parking.name)}</h3>${statusBadge(parking)}</div>
        <p class="card-address">${escapeHtml(parking.address)} <span>·</span> ${escapeHtml(parking.neighborhood)}</p>
        <div class="card-metrics">
          <span class="metric">${icon("route")}<strong>${formatDistance(distanceTo(parking))}</strong></span>
          <span class="metric"><strong>${formatPrice(parking.hourlyRate)}</strong><span>/ hora</span></span>
          <span class="metric metric-spaces">${spaces}</span>
        </div>
        <button class="card-detail" type="button" data-action="select-parking" data-parking-id="${escapeHtml(parking.id)}" aria-label="Ver vagas de ${escapeHtml(parking.name)}">Ver vagas ${icon("chevron")}</button>
      </div>
    </article>`;
  }

  function renderEmptyState() {
    const query = state.searchQuery.trim();
    const noSpaces = state.filter === "available" && !query;
    const nearest = noSpaces ? getNearestAlternative() : null;
    const heading = noSpaces ? "Sem vagas disponíveis por perto" : "Não encontramos estacionamentos";
    const copy = noSpaces
      ? state.simulateFullArea
        ? `A simulação deixou a área de ${SEARCH_RADIUS_METRES} m sem vagas. Veja uma opção próxima fora desse raio.`
        : "Não há estacionamentos com vagas disponíveis para os filtros atuais."
      : `Não há resultados para “${escapeHtml(query)}”. Confira o endereço ou tente outro nome.`;
    const alternative = nearest
      ? `<article class="alternative-card">
          <span class="alternative-tag">OPÇÃO LIVRE MAIS PRÓXIMA · FORA DO RAIO SIMULADO</span>
          <strong>${escapeHtml(nearest.name)}</strong>
          <span>${formatDistance(distanceTo(nearest))} · ${escapeHtml(nearest.address)}</span>
          ${statusBadge(nearest)}
          <button type="button" class="button button-secondary" data-action="select-parking" data-parking-id="${escapeHtml(nearest.id)}">Ver vagas e detalhes</button>
        </article>`
      : "";
    const action = noSpaces
      ? `<button type="button" class="empty-action" data-action="show-all">Ver todos os estacionamentos</button>`
      : `<button type="button" class="empty-action" data-action="clear-search">Limpar busca</button>`;
    return `<div class="empty-state">
      <span class="empty-icon">${icon(noSpaces ? "car" : "search")}</span>
      <h3>${heading}</h3>
      <p>${copy}</p>
      ${alternative}${action}
    </div>`;
  }

  function renderMap() {
    const visible = getVisibleParkings();
    const mapLocations = visible.concat(nearestAlternativeForMap())
      .filter((parking, index, list) => list.findIndex((item) => item.id === parking.id) === index);
    const markers = mapLocations.map((parking) => {
      const counts = getParkingCounts(parking);
      const count = parking.unknown ? "?" : counts.available;
      const status = statusInfo(parking);
      const x = 7 + (parking.x / 600) * 86;
      const y = 8 + (parking.y / 640) * 78;
      return `<button class="map-marker marker-${status.key}" type="button" data-action="select-parking" data-parking-id="${escapeHtml(parking.id)}" style="left:${x}%;top:${y}%" aria-label="${escapeHtml(parking.name)}: ${escapeHtml(status.label)}"><span class="marker-pin">${count}</span><span class="marker-tooltip">${escapeHtml(parking.name)}</span></button>`;
    }).join("");
    const destination = state.destinationName
      ? `<span class="destination-marker" aria-label="Destino fictício: ${escapeHtml(state.destinationName)}"><span>${icon("pin")}</span><span class="destination-tooltip">${escapeHtml(state.destinationName)}</span></span>`
      : "";

    return `<section class="map-column" aria-label="Mapa ilustrativo dos estacionamentos">
      <div class="map-card">
        <div class="map-topline">
          <span class="map-caption"><span class="map-caption-icon">${icon("pin")}</span>Mapa da região</span>
          <span class="map-not-real">ILUSTRATIVO</span>
        </div>
        <div class="map-viewport">
          <svg class="map-art" viewBox="0 0 660 560" preserveAspectRatio="xMidYMid slice" role="img" aria-labelledby="map-title map-desc" xmlns="http://www.w3.org/2000/svg">
            <title id="map-title">Mapa ilustrativo de Vila Serena</title>
            <desc id="map-desc">Ruas fictícias e locais de estacionamento privados; marcadores abrem detalhes e vagas demonstrativas.</desc>
            <rect width="660" height="560" fill="#eef3ef"/>
            <path d="M0 10h660M0 148h660M0 295h660M0 445h660M110 0v560M330 0v560M548 0v560" stroke="#fff" stroke-width="31" stroke-linecap="round"/>
            <path d="M0 10h660M0 148h660M0 295h660M0 445h660M110 0v560M330 0v560M548 0v560" stroke="#e0e6e2" stroke-width="1.5" stroke-dasharray="3 7"/>
            <g fill="#e1eadf">
              <rect x="17" y="35" width="77" height="93" rx="13"/><rect x="128" y="35" width="183" height="93" rx="13"/>
              <rect x="350" y="35" width="184" height="93" rx="13"/><rect x="570" y="35" width="72" height="93" rx="13"/>
              <rect x="17" y="172" width="77" height="104" rx="13"/><rect x="128" y="172" width="183" height="104" rx="13"/>
              <rect x="350" y="172" width="184" height="104" rx="13"/><rect x="570" y="172" width="72" height="104" rx="13"/>
              <rect x="17" y="319" width="77" height="108" rx="13"/><rect x="128" y="319" width="183" height="108" rx="13"/>
              <rect x="350" y="319" width="184" height="108" rx="13"/><rect x="570" y="319" width="72" height="108" rx="13"/>
              <rect x="17" y="467" width="77" height="75" rx="13"/><rect x="128" y="467" width="183" height="75" rx="13"/>
              <rect x="350" y="467" width="184" height="75" rx="13"/><rect x="570" y="467" width="72" height="75" rx="13"/>
            </g>
            <g fill="#b9d1b3">
              <rect x="26" y="43" width="60" height="37" rx="8"/><rect x="364" y="182" width="67" height="39" rx="9"/>
              <rect x="466" y="329" width="53" height="47" rx="9"/><rect x="138" y="476" width="48" height="54" rx="9"/>
            </g>
            <g fill="#718078" font-family="Inter, Arial, sans-serif" font-size="12" font-weight="600">
              <text x="169" y="20">R. Itapuã</text><text x="390" y="157">Av. Tupi</text>
              <text x="357" y="305">R. das Acácias</text><text x="126" y="453">R. Pará</text>
              <text x="565" y="435">R. Bahia</text><text x="24" y="286">Centro</text>
            </g>
            <g fill="#4d7450" font-family="Inter, Arial, sans-serif" font-size="11" font-weight="600" text-anchor="middle">
              <text x="56" y="99">Praça</text><text x="56" y="113">da Matriz</text>
              <text x="397" y="204">Jardim</text><text x="397" y="218">central</text>
            </g>
          </svg>
          <span class="map-street-tag street-west">R. Itapuã</span>
          <span class="map-street-tag street-south">R. das Acácias</span>
          <span class="user-location" aria-label="Sua localização simulada"><span class="user-location-halo"></span><span class="user-location-dot"></span><span class="user-location-label">Local fictício</span></span>
          <div class="map-markers">${destination}${markers}</div>
          <button class="map-recenter" type="button" data-action="recenter" aria-label="Voltar para o Centro fictício">${icon("crosshair")}</button>
          <span class="map-scale">Desenho sem escala</span>
        </div>
        <div class="map-footer">${icon("info")}<span>Ruas e marcadores são fictícios. Toque num estacionamento para consultar as vagas.</span></div>
      </div>
    </section>`;
  }

  function renderDiscovery() {
    const visible = getVisibleParkings();
    const availablePlaces = visible.filter((parking) => (getParkingCounts(parking)?.available ?? 0) > 0).length;
    const alternatives = getNearestAlternative();
    const updateAge = Math.max(0, Math.floor((Date.now() - state.lastAvailabilityAt) / 1000));
    const filterLabel = {
      all: "Todos os locais",
      available: "Com vagas",
      "low-price": "Até R$ 6 por hora"
    }[state.filter];
    return `<div class="discovery-view">
      <section class="intro discovery-intro" aria-labelledby="page-title">
        <div class="intro-copy">
          <span class="eyebrow"><span class="eyebrow-line"></span>ESTACIONAMENTOS PRIVADOS</span>
          <h1 id="page-title">${state.simpleMode ? "Encontre uma vaga." : "Chegue. Estacione."}<br><span>${state.simpleMode ? "Sem complicação." : "Sem dar voltas."}</span></h1>
          <p>${state.simpleMode ? "Busque, escolha um lugar e confira o preço antes de pagar." : "Encontre um lugar para o seu carro perto do que importa."}</p>
        </div>
        <aside class="demo-note" aria-label="Aviso sobre os dados">
          ${icon("info")}<span><strong>Disponibilidade demonstrativa.</strong> Vagas, preços e endereços são exemplos e não representam tempo real.</span>
        </aside>
      </section>

      <section class="search-panel" aria-label="Buscar estacionamento">
        <form class="search-form" id="search-form" role="search">
          <label class="sr-only" for="search-input">Endereço, bairro ou destino</label>
          ${icon("search", "search-icon")}
          <input id="search-input" name="q" type="search" placeholder="Endereço, bairro ou destino" autocomplete="off" list="search-suggestions" value="${escapeHtml(state.searchQuery)}">
          <datalist id="search-suggestions"></datalist>
          <button class="search-submit" type="submit">Buscar vagas</button>
        </form>
        <div class="search-location">${icon("pin")}<span>Explorando: <strong>${escapeHtml(state.destinationName ? `${state.destinationName}, ${currentDestination().neighborhood}` : origin.label)}</strong></span><span class="location-fiction">local fictício</span></div>
      </section>

      <section class="filter-toolbar" aria-label="Filtros e ordenação">
        <div class="filter-group" role="group" aria-label="Filtrar estacionamentos">
          <button class="filter-chip ${state.filter === "all" ? "is-active" : ""}" type="button" data-action="set-filter" data-filter="all" aria-pressed="${state.filter === "all"}">Todos</button>
          <button class="filter-chip ${state.filter === "available" ? "is-active" : ""}" type="button" data-action="set-filter" data-filter="available" aria-pressed="${state.filter === "available"}"><span class="chip-dot dot-available" aria-hidden="true"></span>Com vagas</button>
          <button class="filter-chip ${state.filter === "low-price" ? "is-active" : ""}" type="button" data-action="set-filter" data-filter="low-price" aria-pressed="${state.filter === "low-price"}">Até R$ 6/h</button>
        </div>
        <label class="sort-control">${icon("sliders")}<span class="sr-only">Ordenar estacionamentos</span><select id="sort-select" aria-label="Ordenar estacionamentos">
          <option value="distance" ${state.sort === "distance" ? "selected" : ""}>Mais próximos</option>
          <option value="price" ${state.sort === "price" ? "selected" : ""}>Menor preço</option>
          <option value="spaces" ${state.sort === "spaces" ? "selected" : ""}>Mais vagas</option>
        </select></label>
      </section>

      <section class="status-legend" aria-label="Legenda de status das vagas">
        <span class="legend-heading">STATUS DAS VAGAS</span>
        <span class="legend-item"><span class="legend-marker available-marker" aria-hidden="true">✓</span>Disponível</span>
        <span class="legend-item"><span class="legend-marker occupied-marker" aria-hidden="true">×</span>Ocupada / lotado</span>
        <span class="legend-item"><span class="legend-marker unavailable-marker" aria-hidden="true">—</span>Indisponível para consulta</span>
      </section>

      <div class="demo-control-row">
        <span class="simulation-label">${icon("info")} Estado de apresentação; não é disponibilidade real.</span>
        <button type="button" class="simulation-button ${state.simulateFullArea ? "is-simulated" : ""}" data-action="simulate-area" aria-pressed="${state.simulateFullArea}">${icon("car")}<span>${state.simulateFullArea ? "Restaurar vagas simuladas" : "Simular área lotada"}</span></button>
        <span class="update-label" id="last-updated" aria-live="polite">${icon("clock")} Atualizado há ${updateAge} s (simulação)</span>
      </div>

      <div class="discovery-grid">
        <section class="results-column" aria-labelledby="results-title">
          <div class="section-heading">
            <div><span class="eyebrow eyebrow-small">${escapeHtml(filterLabel.toUpperCase())}</span><h2 id="results-title">Estacionamentos próximos</h2></div>
            <span class="result-count" aria-live="polite">${visible.length} ${visible.length === 1 ? "local" : "locais"}</span>
          </div>
          <div class="results-summary-row"><p class="results-summary">${availablePlaces} ${availablePlaces === 1 ? "com vaga livre" : "com vagas livres"}<span class="summary-price"> · preços indicativos por hora</span></p></div>
          <div class="results-list" aria-live="polite">${visible.length ? visible.map(renderParkingCard).join("") : renderEmptyState()}</div>
          <p class="list-disclaimer">Exemplos fictícios · Vagas e preços não são consultados em tempo real.</p>
        </section>
        ${renderMap()}
      </div>
    </div>`;
  }

  function paymentDraftAmount() {
    const parking = getParking(state.paymentDraft && state.paymentDraft.parkingId);
    const minutes = state.paymentDraft ? state.paymentDraft.durationMinutes : state.durationMinutes;
    return parking.hourlyRate * minutes / 60;
  }

  function currentPaymentDraft() {
    if (!state.paymentDraft) {
      const parking = getParking();
      state.paymentDraft = {
        id: makeId("PAY"),
        parkingId: parking.id,
        spotCode: state.spotCode,
        durationMinutes: state.durationMinutes,
        amount: parking.hourlyRate * state.durationMinutes / 60,
        status: "pending",
        method: "",
        pointId: "",
        createdAt: Date.now(),
        cashCode: makeId("PONTO")
      };
    }
    state.paymentDraft.status = "pending";
    state.paymentDraft.amount = paymentDraftAmount();
    return state.paymentDraft;
  }

  function makeId(prefix) {
    return `${prefix}-${Date.now().toString(36).toUpperCase()}-${Math.floor(1000 + Math.random() * 9000)}`;
  }

  function makeFakePixKey() {
    const draft = currentPaymentDraft();
    return `00020126580014br.gov.bcb.pix0136vaga-perto-demo-${draft.id.toLowerCase()}5204000053039865405${draft.amount.toFixed(2)}5802BR6304A1B2`;
  }

  function renderMapSlotGrid(parking) {
    const maxVisible = parking.unknown ? Math.min(parking.total, 40) : parking.total;
    const spots = Array.from({ length: maxVisible }, (_, index) => {
      const code = `${parking.zone}-${String(index + 1).padStart(2, "0")}`;
      const status = parking.unknown ? "unknown" : spotStatus(parking, index);
      const symbol = status === "available" ? "✓" : status === "occupied" ? "×" : status === "unavailable" ? "—" : "?";
      const statusLabel = status === "available" ? "Disponível" : status === "occupied" ? "Ocupada" : status === "unknown" ? "Status indisponível" : "Indisponível";
      if (status === "available") {
        return `<button type="button" class="spot-tile spot-${status}" data-action="select-spot" data-spot="${code}" aria-label="Selecionar vaga ${code}, disponível"><span aria-hidden="true">${symbol}</span><strong>${code}</strong><small>Disponível</small></button>`;
      }
      return `<div class="spot-tile spot-${status}" aria-label="Vaga ${code}: ${statusLabel}"><span aria-hidden="true">${symbol}</span><strong>${code}</strong><small>${statusLabel}</small></div>`;
    }).join("");
    return `<div class="spot-grid" role="group" aria-label="Vagas fictícias de ${escapeHtml(parking.name)}">${spots}</div>`;
  }

  function renderParkingDetail() {
    const parking = getParking();
    const counts = getParkingCounts(parking);
    return `<section class="page-content detail-page">
      <div class="parking-detail-hero card-surface">
        <div class="parking-detail-icon">${icon("building")}</div>
        <div class="parking-detail-content">
          <div class="detail-title-line"><h2>${escapeHtml(parking.name)}</h2>${statusBadge(parking)}</div>
          <p>${escapeHtml(parking.address)} · ${escapeHtml(parking.neighborhood)}</p>
          <span class="detail-distance">${icon("route")}${formatDistance(distanceTo(parking))} do local de referência fictício</span>
        </div>
        <div class="rate-pill"><span>PREÇO INDICATIVO</span><strong>${formatPrice(parking.hourlyRate)}<small> / hora</small></strong></div>
      </div>
      <div class="detail-stat-grid">
        <div class="detail-stat"><span class="stat-label">CAPACIDADE</span><strong>${parking.total}<small> vagas totais</small></strong></div>
        <div class="detail-stat"><span class="stat-label">FUNCIONAMENTO</span><strong class="stat-hours">${escapeHtml(parking.hours)}</strong></div>
        ${parking.unknown ? `<div class="detail-stat"><span class="stat-label">STATUS</span><strong class="stat-hours">Indisponível para consulta</strong></div>` : `<div class="detail-stat"><span class="stat-label">DISPONÍVEIS</span><strong>${counts.available}<small> vagas</small></strong></div><div class="detail-stat"><span class="stat-label">OCUPADAS / INDISPONÍVEIS</span><strong>${counts.occupied} / ${counts.unavailable}<small> vagas</small></strong></div>`}
      </div>
      ${parking.unknown ? `<div class="notice-card notice-neutral">${icon("info")}<span><strong>Não há leitura confirmada.</strong><br>Por segurança, nenhuma vaga é indicada como livre.</span></div>` : ""}
      <section class="card-surface parking-layout">
        <div class="section-heading"><div><span class="eyebrow eyebrow-small">PLANTA ESQUEMÁTICA</span><h2>Toque em uma vaga disponível</h2></div><span class="result-count">${parking.total} vagas</span></div>
        <p class="section-hint">O desenho e as posições são demonstrativos, não um mapa arquitetônico.</p>
        <div class="spot-legend"><span><i class="occupancy-dot dot-available"></i>Disponível</span><span><i class="occupancy-dot dot-occupied"></i>Ocupada</span><span><i class="occupancy-dot dot-unavailable"></i>Indisponível</span></div>
        ${renderMapSlotGrid(parking)}
      </section>
      <div class="page-actions">${button(`${icon("check")} Escolher uma vaga disponível`, "use-selected-spot", "button button-primary", "data-selection-required")}</div>
      <p class="detail-disclaimer">Todos os estados, horários, endereços e preços são fictícios para apresentação.</p>
    </section>`;
  }

  function renderSpotDetail() {
    const parking = getParking();
    const status = getSelectedSpotStatus();
    const isAvailable = status === "available";
    const symbol = isAvailable ? "✓" : status === "occupied" ? "×" : "—";
    const title = isAvailable ? "Vaga disponível" : status === "occupied" ? "Vaga ocupada" : "Vaga indisponível";
    return `<section class="page-content narrow-page">
      <div class="spot-detail-card card-surface">
        <span class="spot-status-icon ${isAvailable ? "spot-status-free" : "spot-status-muted"}" aria-hidden="true">${symbol}</span>
        <span class="eyebrow eyebrow-small">DETALHE DEMONSTRATIVO · ${escapeHtml(parking.name)}</span>
        <h2>${title}</h2>
        <p class="spot-code-large">${escapeHtml(state.spotCode || `${parking.zone}-01`)}</p>
        <div class="detail-summary-lines">
          <div>${icon("pin")}<span><strong>${escapeHtml(parking.address)}</strong><br>${escapeHtml(parking.neighborhood)}</span></div>
          <div>${icon("clock")}<span><strong>${escapeHtml(parking.hours)}</strong><br>Horário apenas ilustrativo</span></div>
          <div>${icon("wallet")}<span><strong>${formatPrice(parking.hourlyRate)} por hora</strong><br>Sem taxas de serviço na simulação</span></div>
        </div>
        <div class="notice-card notice-blue">${icon("info")}<span>Esta vaga é fictícia. O valor total aparecerá antes de qualquer confirmação.</span></div>
        ${isAvailable
          ? button("Escolher período e ver tarifa", "continue-to-pricing", "button button-primary button-wide")
          : `<p class="form-error">Esta vaga não pode ser selecionada enquanto estiver ${status === "occupied" ? "ocupada" : "indisponível"} na demonstração.</p>${button("Voltar às vagas", "back", "button button-secondary button-wide")}`}
      </div>
    </section>`;
  }

  function renderDurationOptions(selected) {
    return DURATION_OPTIONS.map((minutes) => `<button type="button" class="duration-preset ${selected === minutes ? "is-selected" : ""}" data-action="set-duration" data-minutes="${minutes}" aria-pressed="${selected === minutes}">${formatDuration(minutes)}</button>`).join("");
  }

  function renderSimpleMethodSelector() {
    if (!state.simpleMode) return "";
    const selected = state.paymentDraft && state.paymentDraft.method
      ? state.paymentDraft.method
      : state.simplePaymentMethod || "pix";
    return `<fieldset class="method-selector"><legend>Como prefere simular o pagamento?</legend>
      <button type="button" class="method-option ${selected === "pix" ? "is-selected" : ""}" data-action="simple-method" data-method="pix" aria-pressed="${selected === "pix"}">${icon("wallet")}<span><strong>PIX demonstrativo</strong><small>Confirmação simulada nesta apresentação.</small></span></button>
      <button type="button" class="method-option ${selected === "cash" ? "is-selected" : ""}" data-action="simple-method" data-method="cash" aria-pressed="${selected === "cash"}">${icon("cash")}<span><strong>Dinheiro em ponto fictício</strong><small>Você verá o ponto e o código de apresentação.</small></span></button>
    </fieldset>`;
  }

  function renderPricing() {
    const parking = getParking();
    const duration = state.durationMinutes;
    const amount = parking.hourlyRate * duration / 60;
    const selectionValid = getSelectedSpotStatus() === "available";
    const simplePix = state.simpleMode
      && (state.paymentDraft?.method || state.simplePaymentMethod || "pix") === "pix";
    return `<section class="page-content narrow-page">
      <div class="card-surface tariff-summary">
        <div class="tariff-location">${icon("pin")}<span><strong>${escapeHtml(parking.name)}</strong><br>${escapeHtml(parking.address)} · vaga ${escapeHtml(state.spotCode)}</span></div>
        <span class="demo-tag">SEM CADASTRO · DEMONSTRAÇÃO</span>
      </div>

      <section class="card-surface duration-card">
        <div class="section-heading"><div><span class="eyebrow eyebrow-small">ERV-4 · SIMULAÇÃO</span><h2>Tempo de permanência</h2></div><span class="max-duration">Máx. 2 h</span></div>
        <p class="section-hint">Escolha o período. O valor é recalculado antes de prosseguir.</p>
        <div class="duration-stepper">
          <button type="button" class="stepper-button" data-action="duration-down" aria-label="Diminuir tempo" ${duration <= 30 ? "disabled" : ""}>−</button>
          <div class="duration-display"><strong>${formatDuration(duration)}</strong><span>Término estimado: ${formatTime(Date.now() + duration * 60_000)} (horário ilustrativo)</span></div>
          <button type="button" class="stepper-button" data-action="duration-up" aria-label="Aumentar tempo" ${duration >= MAX_DURATION ? "disabled" : ""}>+</button>
        </div>
        <div class="duration-presets" aria-label="Atalhos de duração">${renderDurationOptions(duration)}</div>
      </section>

      <section class="card-surface tariff-breakdown">
        <div class="section-heading"><div><span class="eyebrow eyebrow-small">VALOR ANTES DE CONFIRMAR</span><h2>Detalhamento da tarifa</h2></div></div>
        <div class="price-row"><span>Tarifa do local · ${formatPrice(parking.hourlyRate)} / hora</span><strong>${formatPrice(parking.hourlyRate * duration / 60)}</strong></div>
        <div class="price-row"><span>Taxa de serviço demonstrativa</span><strong class="free-label">Gratuito</strong></div>
        <div class="price-total"><span>Total estimado</span><strong>${formatPrice(amount)}</strong></div>
        <p class="no-hidden-fees">${icon("check")} Sem taxas ocultas na demonstração.</p>
      </section>
      ${renderSimpleMethodSelector()}
      ${!selectionValid ? `<div class="notice-card notice-error">${icon("info")}<span>O status desta vaga mudou na simulação. Volte e selecione uma vaga disponível.</span></div>` : ""}
      <div class="page-actions">${button(simplePix ? `Confirmar PIX demonstrativo · ${formatPrice(amount)}` : "Continuar para escolher pagamento", simplePix ? "complete-simple-payment" : "continue-to-payment", "button button-primary button-wide", selectionValid ? "" : "disabled aria-disabled=\"true\"")}
      <p class="action-note">${simplePix ? "Modo simples: confirmação demonstrativa direta; a tela PIX completa também está disponível ao desativar o modo simples." : "Ainda não haverá cobrança. Nenhum cadastro é solicitado."}</p></div>
    </section>`;
  }

  function paymentSummary(draft = currentPaymentDraft()) {
    const parking = getParking(draft.parkingId);
    return `<div class="payment-summary">
      <div class="summary-top"><span>LOCAL E PERÍODO</span><strong>${escapeHtml(parking.name)}</strong></div>
      <div class="summary-line"><span>Endereço</span><strong>${escapeHtml(parking.address)} · vaga ${escapeHtml(draft.spotCode)}</strong></div>
      <div class="summary-line"><span>Tempo escolhido</span><strong>${formatDuration(draft.durationMinutes)}</strong></div>
      <div class="summary-line summary-total"><span>Total demonstrativo</span><strong>${formatPrice(draft.amount)}</strong></div>
    </div>`;
  }

  function renderPayment() {
    const draft = currentPaymentDraft();
    saveState();
    return `<section class="page-content narrow-page">
      ${paymentSummary(draft)}
      <div class="card-surface method-list">
        <span class="eyebrow eyebrow-small">ESCOLHA UMA FORMA</span>
        <h2>Como deseja continuar?</h2>
        <p class="section-hint">Sem login e sem serviços externos. Escolha um fluxo demonstrativo.</p>
        <button type="button" class="payment-choice" data-action="choose-payment" data-method="pix">
          <span class="payment-choice-icon pix-icon">PIX</span><span><strong>PIX simulado</strong><small>Exibir QR Code e chave fictícios.</small></span>${icon("chevron")}
        </button>
        <button type="button" class="payment-choice" data-action="choose-payment" data-method="cash">
          <span class="payment-choice-icon cash-icon">${icon("cash")}</span><span><strong>Dinheiro em ponto físico</strong><small>Escolher um ponto fictício e gerar código.</small></span>${icon("chevron")}
        </button>
        <div class="notice-card notice-blue">${icon("info")}<span>Os botões seguintes simulam pagamentos. Nenhuma operação financeira é realizada.</span></div>
        ${button(`${icon("arrow")} Cancelar e voltar`, "cancel-payment", "button button-quiet")}
      </div>
    </section>`;
  }

  function finderPattern(x, y, size, offset) {
    const cells = [];
    for (let row = 0; row < 7; row++) {
      for (let col = 0; col < 7; col++) {
        const outer = row === 0 || row === 6 || col === 0 || col === 6;
        const center = row >= 2 && row <= 4 && col >= 2 && col <= 4;
        if (outer || center) cells.push(`<rect x="${offset + x + col}" y="${offset + y + row}" width="1" height="1"/>`);
      }
    }
    return cells.join("");
  }

  function renderIllustrativeQr(key) {
    const size = 25;
    let pattern = "";
    for (let row = 0; row < size; row++) {
      for (let col = 0; col < size; col++) {
        const inFinder = (row < 7 && col < 7) || (row < 7 && col >= size - 7) || (row >= size - 7 && col < 7);
        const hash = (row * 47 + col * 31 + key.charCodeAt((row + col) % key.length)) % 7;
        const inLogo = row >= 10 && row <= 14 && col >= 10 && col <= 14;
        if (!inFinder && !inLogo && hash < 3) pattern += `<rect x="${col}" y="${row}" width="1" height="1"/>`;
      }
    }
    pattern += finderPattern(0, 0, 7, 0);
    pattern += finderPattern(size - 7, 0, 7, 0);
    pattern += finderPattern(0, size - 7, 7, 0);
    return `<svg class="qr-illustration" viewBox="0 0 ${size} ${size}" role="img" aria-label="QR Code ilustrativo, não pagável" xmlns="http://www.w3.org/2000/svg"><rect width="${size}" height="${size}" fill="#fff"/><g fill="#17243b">${pattern}</g><rect x="10" y="10" width="5" height="5" rx="1" fill="#fff"/><rect x="11" y="11" width="3" height="3" rx=".7" fill="#32bcad"/><path d="M12.5 11.6v1.1h1.1" fill="none" stroke="#fff" stroke-width=".45"/></svg>`;
  }

  function renderPix() {
    const draft = currentPaymentDraft();
    const key = makeFakePixKey();
    const preview = escapeHtml(key);
    return `<section class="page-content narrow-page pix-page">
      <div class="card-surface pix-card">
        <span class="demo-tag">${icon("info")} QR CODE E CHAVE FICTÍCIOS</span>
        <div class="pix-total"><span>Valor a pagar</span><strong>${formatPrice(draft.amount)}</strong></div>
        <div class="qr-wrap">${renderIllustrativeQr(key)}<span>Ilustração · não efetue pagamentos</span></div>
        <div class="awaiting-status"><span class="awaiting-dot" aria-hidden="true"></span>Aguardando confirmação demonstrativa</div>
        <label class="input-label" for="pix-key">PIX copia e cola fictício</label>
        <div class="copy-field"><input id="pix-key" value="${preview}" readonly><button type="button" data-action="copy-pix" aria-label="Copiar chave PIX fictícia">${icon("copy")}<span>Copiar</span></button></div>
        <p class="section-hint">Este QR Code e esta chave não pertencem a uma conta e não são válidos para pagamento.</p>
        <div class="notice-card notice-blue">${icon("info")}<span>Na demonstração, toque em “Simular pagamento recebido” para continuar sem transação real.</span></div>
        <div class="stacked-actions">
          ${button(`${icon("check")} Simular pagamento recebido`, "complete-payment", "button button-primary button-wide")}
          ${button("Simular erro de pagamento", "simulate-payment-error", "button button-secondary button-wide")}
          ${button("Cancelar pagamento", "cancel-payment", "button button-quiet")}
        </div>
      </div>
    </section>`;
  }

  function renderCash() {
    const draft = currentPaymentDraft();
    return `<section class="page-content narrow-page">
      ${paymentSummary(draft)}
      <div class="card-surface method-list">
        <span class="eyebrow eyebrow-small">ALTERNATIVA PRESENCIAL</span>
        <h2>Escolha um ponto fictício</h2>
        <p class="section-hint">Estes endereços são exemplos para apresentação; não são parceiros nem locais de pagamento reais.</p>
        <div class="cash-point-list">${cashPoints.map((point) => `<article class="cash-point-card">
          <span class="cash-point-icon">${icon("cash")}</span>
          <div><strong>${escapeHtml(point.name)}</strong><span>${escapeHtml(point.address)}</span><small>${formatDistance(point.distanceFromOrigin)} do Centro fictício</small></div>
          <button type="button" data-action="choose-cash-point" data-point-id="${escapeHtml(point.id)}">Usar este ponto</button>
        </article>`).join("")}</div>
        ${button("Cancelar e voltar", "cancel-payment", "button button-quiet")}
      </div>
    </section>`;
  }

  function renderCashCode() {
    const draft = currentPaymentDraft();
    const point = cashPoints.find((item) => item.id === draft.pointId) || cashPoints[0];
    return `<section class="page-content narrow-page">
      <div class="card-surface cash-code-card">
        <span class="cash-code-icon">${icon("ticket")}</span>
        <span class="eyebrow eyebrow-small">CÓDIGO DE APRESENTAÇÃO · FICTÍCIO</span>
        <h2>Leve este resumo ao ponto</h2>
        <div class="cash-code">${escapeHtml(draft.cashCode)}</div>
        <div class="detail-summary-lines">
          <div>${icon("building")}<span><strong>${escapeHtml(point.name)}</strong><br>${escapeHtml(point.address)}</span></div>
          <div>${icon("car")}<span><strong>Estacionamento: ${escapeHtml(getParking(draft.parkingId).name)}</strong><br>Vaga ${escapeHtml(draft.spotCode)} · ${formatDuration(draft.durationMinutes)}</span></div>
          <div>${icon("wallet")}<span><strong>${formatPrice(draft.amount)}</strong><br>Valor indicativo, sem transação real</span></div>
        </div>
        <div class="notice-card notice-neutral">${icon("info")}<span>${escapeHtml(point.instructions)} O ponto é inventado e este código não tem validade fora do protótipo.</span></div>
        <div class="stacked-actions">
          ${button(`${icon("copy")} Copiar código fictício`, "copy-cash-code", "button button-secondary button-wide")}
          ${button(`${icon("check")} Simular pagamento em dinheiro`, "complete-payment", "button button-primary button-wide")}
          ${button("Simular indisponibilidade no ponto", "simulate-payment-error", "button button-quiet")}
          ${button("Cancelar e voltar", "cancel-payment", "button button-quiet")}
        </div>
      </div>
    </section>`;
  }

  function renderConfirmation() {
    const transaction = state.history.find((item) => item.id === state.selectedReceiptId) || state.history[state.history.length - 1];
    const paymentLabel = transaction ? paymentMethodLabel(transaction.method) : "Pagamento demonstrativo";
    return `<section class="page-content narrow-page">
      <div class="confirmation-card card-surface">
        <span class="success-emblem">${icon("check")}</span>
        <span class="demo-tag">CONFIRMAÇÃO DE APRESENTAÇÃO</span>
        <h2>Pagamento simulado com sucesso!</h2>
        <p>Nenhuma cobrança foi feita. O comprovante abaixo registra somente os dados fictícios da demonstração.</p>
        <div class="confirmation-total">${transaction ? formatPrice(transaction.amount) : formatPrice(0)}<span>${escapeHtml(paymentLabel)}</span></div>
        <div class="notice-card notice-success">${icon("check")}<span>Vaga demonstrativa ativada. Você já pode acompanhar o período e testar os lembretes.</span></div>
        <div class="stacked-actions">
          ${button(`${icon("ticket")} Ver comprovante digital`, "view-receipt", "button button-primary button-wide")}
          ${button(`${icon("clock")} Acompanhar minha sessão`, "open-session", "button button-secondary button-wide")}
          <button type="button" class="text-action" data-nav="history">Ir para o histórico</button>
        </div>
      </div>
    </section>`;
  }

  function getReceipt() {
    return state.history.find((item) => item.id === state.selectedReceiptId)
      || state.history[state.history.length - 1]
      || null;
  }

  function paymentMethodLabel(method) {
    if (method === "cash") return "Dinheiro em ponto (simulado)";
    if (method === "renewal") return "Renovação PIX (simulada)";
    return "PIX demonstrativo";
  }

  function renderReceipt() {
    const record = getReceipt();
    if (!record) {
      return `<section class="page-content narrow-page"><div class="empty-state"><span class="empty-icon">${icon("ticket")}</span><h3>Nenhum comprovante ainda</h3><p>Conclua uma etapa de pagamento demonstrativo para gerar um comprovante.</p>${button("Encontrar uma vaga", "open-discover", "button button-primary")}</div></section>`;
    }
    const parking = getParking(record.parkingId);
    const point = record.pointId ? cashPoints.find((item) => item.id === record.pointId) : null;
    return `<section class="page-content narrow-page">
      <article class="receipt-ticket card-surface">
        <div class="receipt-header"><span class="receipt-brand">${icon("parking")} VAGA PERTO</span><span class="receipt-active">${icon("check")} Demonstração concluída</span></div>
        <div class="receipt-success"><span class="success-emblem">${icon("check")}</span><span class="eyebrow eyebrow-small">PAGAMENTO SIMULADO · ${escapeHtml(paymentMethodLabel(record.method).toUpperCase())}</span><h2>Comprovante digital</h2><p>Confirmação apenas visual, sem cobrança financeira.</p></div>
        <div class="receipt-auth"><span>Identificação demonstrativa</span><strong>${escapeHtml(record.authCode)}</strong><button type="button" data-action="copy-receipt" aria-label="Copiar identificação demonstrativa">${icon("copy")}</button></div>
        <div class="receipt-rows">
          <div><span>Estacionamento</span><strong>${escapeHtml(parking.name)}</strong></div>
          <div><span>Endereço</span><strong>${escapeHtml(parking.address)} · ${escapeHtml(parking.neighborhood)}</strong></div>
          <div><span>Vaga</span><strong>${escapeHtml(record.spotCode)}</strong></div>
          <div><span>Forma demonstrativa</span><strong>${escapeHtml(paymentMethodLabel(record.method))}</strong></div>
          ${point ? `<div><span>Ponto presencial fictício</span><strong>${escapeHtml(point.name)}</strong></div>` : ""}
          <div><span>Período escolhido</span><strong>${formatDuration(record.durationMinutes)}</strong></div>
          <div><span>Início / término estimado</span><strong>${formatTime(record.startedAt)} – ${formatTime(record.endsAt)}</strong></div>
          <div><span>Registrado na demonstração</span><strong>${formatDate(record.createdAt)}</strong></div>
        </div>
        <div class="receipt-total"><span>Valor indicativo</span><strong>${formatPrice(record.amount)}</strong></div>
        <p class="detail-disclaimer">Este comprovante não é fiscal, não representa pagamento real e não deve ser usado para validar estacionamento fora do protótipo.</p>
      </article>
      <div class="page-actions">
        ${button(`${icon("clock")} Acompanhar período e lembrete`, "open-session", "button button-primary button-wide")}
        ${button(`${icon("history")} Consultar histórico`, "open-history", "button button-secondary button-wide")}
      </div>
    </section>`;
  }

  function remainingDemoMinutes(session = state.session) {
    if (!session) return 0;
    return Math.max(0, Math.ceil((session.expiresAt - Date.now()) / DEMO_MINUTE_MS));
  }

  function formatRemaining(minutes) {
    const hours = Math.floor(minutes / 60);
    const rest = minutes % 60;
    return `${String(hours).padStart(2, "0")}:${String(rest).padStart(2, "0")}`;
  }

  function renderSession() {
    const session = state.session;
    if (!session || !session.active) {
      const expired = session && session.endedNormally;
      return `<section class="page-content narrow-page"><div class="empty-state session-empty"><span class="empty-icon">${icon(expired ? "clock" : "parking")}</span><h3>${expired ? "O tempo demonstrativo terminou" : "Nenhuma vaga ativa"}</h3><p>${expired ? "Consulte o histórico para ver o período ou inicie uma nova demonstração." : "Quando você concluir um pagamento simulado, poderá acompanhar a sessão nesta tela."}</p>${button("Encontrar uma vaga", "open-discover", "button button-primary")}${state.history.length ? button("Ver histórico", "open-history", "button button-secondary") : ""}</div></section>`;
    }
    const parking = getParking(session.parkingId);
    const remaining = remainingDemoMinutes(session);
    const progress = Math.max(0, Math.min(100, (remaining / Math.max(session.durationMinutes, 1)) * 100));
    const warning = state.remindersEnabled && session.reminderShown
      ? `<div class="notice-card notice-warning">${icon("bell")}<span><strong>Lembrete demonstrativo</strong><br>Faltam aproximadamente ${remaining} min simulados para o fim.</span></div>`
      : `<div class="notice-card notice-blue">${icon("bell")}<span>${state.remindersEnabled ? `Aviso configurado para ${state.reminderMinutes} min antes (tempo acelerado para demonstração).` : "Os lembretes estão desativados."}</span></div>`;
    const extensionRemaining = Math.max(0, MAX_DURATION - session.durationMinutes);
    return `<section class="page-content narrow-page session-page">
      <div class="session-status-row"><span class="status-badge status-available"><span class="status-symbol">✓</span>Sessão demonstrativa ativa</span><span class="demo-tag">1 s = 1 min simulado</span></div>
      ${warning}
      <section class="card-surface timer-card">
        <div class="timer-ring" style="--timer-progress:${progress}%"><div class="timer-center"><span>FALTAM</span><strong data-session-minutes>${formatRemaining(remaining)}</strong><small>HH:MM simulados</small></div></div>
        <div class="timer-caption"><strong data-session-status>${remaining <= 5 ? "Atenção: o período está acabando" : remaining <= 15 ? "Atenção" : "Tempo seguro"}</strong><span>${Math.round(progress)}% do período escolhido</span></div>
      </section>
      <section class="card-surface session-details">
        <span class="eyebrow eyebrow-small">DETALHES DA SESSÃO</span>
        <div class="detail-summary-lines">
          <div>${icon("building")}<span><strong>${escapeHtml(parking.name)}</strong><br>${escapeHtml(parking.address)}</span></div>
          <div>${icon("car")}<span><strong>Vaga ${escapeHtml(session.spotCode)} · ${escapeHtml(session.plate || state.plate)}</strong><br>Placa fictícia</span></div>
          <div>${icon("clock")}<span><strong>Início ${formatTime(session.startedAt)} · término estimado ${formatTime(session.endsAt)}</strong><br>${formatDuration(session.durationMinutes)} no total</span></div>
          <div>${icon("wallet")}<span><strong>${formatPrice(session.totalAmount)}</strong><br>Valor demonstrativo já registrado</span></div>
        </div>
      </section>
      <section class="card-surface reminder-settings">
        <div class="reminder-title"><span class="feature-icon">${icon("bell")}</span><span><strong>Avisar antes de acabar</strong><small>Alertas somente na interface do protótipo.</small></span>
          <label class="switch-control"><input type="checkbox" data-action="toggle-reminders" ${state.remindersEnabled ? "checked" : ""} aria-label="Ativar ou desativar lembretes"><span aria-hidden="true"></span></label>
        </div>
        <button type="button" class="text-action" data-nav="notifications">Configurar horário e canais</button>
      </section>
      ${button(`${icon("bell")} Simular lembrete agora`, "simulate-reminder", "button button-secondary button-wide")}
      <div class="page-actions">
        ${extensionRemaining > 0
          ? button(`${icon("clock")} Renovar ou estender tempo`, "start-renewal", "button button-primary button-wide")
          : `<div class="notice-card notice-neutral">${icon("info")}<span>Esta demonstração já atingiu o limite de 2 h para esta sessão.</span></div>`}
        ${button("Ver comprovante", "view-receipt", "button button-quiet")}
        ${button("Encerrar sessão demonstrativa", "end-session", "button button-quiet")}
      </div>
    </section>`;
  }

  function renderRenewal() {
    const session = state.session;
    if (!session || !session.active) return renderSession();
    const parking = getParking(session.parkingId);
    const maxExtension = Math.max(0, MAX_DURATION - session.durationMinutes);
    const price = parking.hourlyRate * state.renewalMinutes / 60;
    const newEnd = session.endsAt + state.renewalMinutes * 60_000;
    const options = [30, 60, 90].filter((minutes) => minutes <= maxExtension);
    return `<section class="page-content narrow-page">
      <div class="notice-card notice-blue">${icon("info")}<span>A renovação é uma simulação local. O total aparece antes da confirmação.</span></div>
      <div class="card-surface renewal-card">
        <span class="eyebrow eyebrow-small">RESUMO DA RENOVAÇÃO</span>
        <h2>${escapeHtml(parking.name)} · vaga ${escapeHtml(session.spotCode)}</h2>
        <div class="renewal-times"><div><span>Término atual</span><strong>${formatTime(session.endsAt)}</strong></div><div><span>Após renovar</span><strong>${formatTime(newEnd)}</strong></div></div>
        <span class="input-label">Escolha quanto tempo adicionar</span>
        <div class="duration-presets">${options.map((minutes) => `<button type="button" class="duration-preset ${state.renewalMinutes === minutes ? "is-selected" : ""}" data-action="set-renewal-duration" data-minutes="${minutes}" aria-pressed="${state.renewalMinutes === minutes}">+ ${formatDuration(minutes)}</button>`).join("")}</div>
        <div class="renewal-total"><span>Estimativa · ${formatPrice(parking.hourlyRate)} / hora</span><strong>${formatPrice(price)}</strong></div>
        <p class="section-hint">Forma de confirmação: PIX demonstrativo. O serviço não fará cobrança.</p>
        ${button(`${icon("check")} Confirmar renovação demonstrativa`, "confirm-renewal", "button button-primary button-wide")}
        ${button("Voltar à sessão", "back", "button button-quiet")}
      </div>
    </section>`;
  }

  function renderRenewed() {
    const session = state.session;
    const receipt = getReceipt();
    return `<section class="page-content narrow-page"><div class="confirmation-card card-surface">
      <span class="success-emblem">${icon("check")}</span><span class="demo-tag">RENOVAÇÃO SIMULADA</span>
      <h2>Tempo estendido com sucesso!</h2>
      <p>A demonstração atualizou o término da sessão. Nenhum pagamento foi processado.</p>
      <div class="renewal-times"><div><span>Novo término estimado</span><strong>${session ? formatTime(session.endsAt) : "—"}</strong></div><div><span>Valor adicional indicativo</span><strong>${receipt ? formatPrice(receipt.amount) : "—"}</strong></div></div>
      <div class="stacked-actions">${button("Voltar à sessão", "open-session", "button button-primary button-wide")}${button("Ver comprovante da renovação", "view-receipt", "button button-secondary button-wide")}</div>
    </div></section>`;
  }

  function renderHistory() {
    const records = state.history.slice().reverse();
    const content = records.length
      ? `<div class="history-list">${records.map((record) => {
        const parking = getParking(record.parkingId);
        const isRenewal = record.type === "renewal";
        return `<article class="history-card card-surface">
          <span class="history-icon ${isRenewal ? "history-renewal" : ""}">${icon(isRenewal ? "clock" : "ticket")}</span>
          <div class="history-main"><div class="history-heading"><strong>${isRenewal ? "Renovação demonstrativa" : "Estacionamento demonstrativo"}</strong><span>${formatDate(record.createdAt)}</span></div>
          <span>${escapeHtml(parking.name)} · vaga ${escapeHtml(record.spotCode)}</span>
          <span>${formatDuration(record.durationMinutes)} · ${formatTime(record.startedAt)}–${formatTime(record.endsAt)}</span>
          <span class="history-method">${escapeHtml(paymentMethodLabel(record.method))}</span></div>
          <div class="history-amount"><strong>${formatPrice(record.amount)}</strong>${button("Ver comprovante", "open-history-receipt", "text-action", `data-record-id="${escapeHtml(record.id)}"`)}</div>
        </article>`;
      }).join("")}</div>`
      : `<div class="empty-state"><span class="empty-icon">${icon("history")}</span><h3>Seu histórico começa aqui</h3><p>Comprovantes e renovações demonstrativos aparecerão nesta lista depois que você concluir um fluxo.</p>${button("Encontrar uma vaga", "open-discover", "button button-primary")}</div>`;
    return `<section class="page-content history-page">
      <div class="history-intro"><span class="eyebrow eyebrow-small">RECIBOS E PERÍODOS FICTÍCIOS</span><h2>Atividades da demonstração</h2><p>${records.length} ${records.length === 1 ? "registro" : "registros"} salvos neste navegador · pagamentos apenas simulados.</p></div>
      ${content}
      ${records.length ? button("Encontrar outra vaga", "open-discover", "button button-secondary") : ""}
    </section>`;
  }

  function renderNotifications() {
    const sessionParking = getSessionParking() || getParking();
    return `<section class="page-content narrow-page">
      <div class="notice-card notice-blue">${icon("info")}<span>Os avisos só aparecem nesta interface. Nenhuma notificação push ou SMS será enviada.</span></div>
      <form class="card-surface settings-form" id="notification-form">
        <label class="setting-row"><span><strong>Ativar lembretes</strong><small>Mostrar um aviso na tela antes do término.</small></span><input type="checkbox" name="enabled" ${state.remindersEnabled ? "checked" : ""}></label>
        <fieldset><legend>Antecedência do lembrete</legend><div class="duration-presets">${[3, 5, 10, 15].map((minutes) => `<button type="button" class="duration-preset ${state.reminderMinutes === minutes ? "is-selected" : ""}" data-action="set-reminder-lead" data-minutes="${minutes}" aria-pressed="${state.reminderMinutes === minutes}">${minutes} min</button>`).join("")}</div></fieldset>
        <fieldset><legend>Canais simulados</legend>
          <label class="setting-row"><span><strong>Push (apenas na interface)</strong><small>Exibe o lembrete nesta página.</small></span><input type="checkbox" name="push" ${state.pushEnabled ? "checked" : ""}></label>
          <label class="setting-row"><span><strong>SMS demonstrativo</strong><small>Nenhuma mensagem será enviada.</small></span><input type="checkbox" name="sms" ${state.smsEnabled ? "checked" : ""}></label>
          ${state.smsEnabled ? `<label class="input-label" for="demo-phone">Telefone de exemplo</label><input id="demo-phone" class="text-input" name="phone" type="tel" value="${escapeHtml(state.phone)}" placeholder="(11) 99999-0000" autocomplete="off">` : ""}
        </fieldset>
        <div class="notice-card notice-neutral">${icon("clock")}<span>Prévia: faltam ${state.reminderMinutes} min simulados para encerrar ${escapeHtml(sessionParking.name)}.</span></div>
        <button type="submit" class="button button-primary button-wide">Salvar preferências demonstrativas</button>
        ${button("Testar lembrete visual", "simulate-reminder", "button button-secondary button-wide")}
      </form>
    </section>`;
  }

  function renderSupport() {
    const messages = state.chatMessages.map((message) => `<div class="chat-message chat-${message.sender}"><span>${message.sender === "agent" ? "Atendimento demonstrativo" : "Você"}</span><p>${escapeHtml(message.text)}</p></div>`).join("");
    return `<section class="page-content support-page">
      <div class="notice-card notice-blue">${icon("info")}<span>Atendimento fictício: este protótipo não liga, envia SMS ou se conecta a uma equipe.</span></div>
      <div class="support-grid">
        <section class="card-surface chat-card">
          <span class="eyebrow eyebrow-small">CANAL DEMONSTRATIVO</span><h2>Converse com a ajuda</h2>
          <div class="chat-transcript" id="chat-transcript" role="log" aria-live="polite">${messages || `<div class="chat-message chat-agent"><span>Atendimento demonstrativo</span><p>Olá! Posso orientar sobre busca, tarifa e pagamentos simulados. Como posso ajudar?</p></div>`}</div>
          <form id="support-form" class="chat-form"><label class="sr-only" for="support-message">Escreva uma mensagem de demonstração</label><input id="support-message" name="message" class="text-input" maxlength="240" placeholder="Escreva uma mensagem curta..." autocomplete="off"><button type="submit" class="button button-primary">${icon("chat")} Enviar</button></form>
          <p class="section-hint">As mensagens ficam somente neste navegador e recebem uma resposta pré-definida.</p>
        </section>
        <div class="support-side">
          <section class="card-surface contact-card"><span class="feature-icon">${icon("phone")}</span><h2>Telefone fictício</h2><p>0800 000 0000</p><small>Não inicia uma ligação. Número apenas ilustrativo para a apresentação.</small><button type="button" class="button button-secondary" data-action="show-support-phone">Ver orientação</button></section>
          <section class="card-surface contact-card"><span class="feature-icon">${icon("help")}</span><h2>Ajuda rápida</h2><p>O que você pode demonstrar</p><ul><li>Como buscar e selecionar uma vaga.</li><li>Onde conferir a tarifa antes do pagamento.</li><li>Como consultar comprovante ou lembrete.</li></ul></section>
        </div>
      </div>
    </section>`;
  }

  function renderCashPoints() {
    return `<section class="page-content narrow-page">
      <div class="notice-card notice-warning">${icon("info")}<span>Pontos, endereços e distâncias fictícios. Este protótipo não tem estabelecimentos parceiros.</span></div>
      <div class="cash-point-list">${cashPoints.map((point) => `<article class="cash-point-card card-surface">
        <span class="cash-point-icon">${icon("cash")}</span><div><strong>${escapeHtml(point.name)}</strong><span>${escapeHtml(point.address)}</span><small>${formatDistance(point.distanceFromOrigin)} do Centro fictício</small><p>${escapeHtml(point.instructions)}</p></div>
        <span class="status-badge status-unknown">Ponto de exemplo</span>
      </article>`).join("")}</div>
    </section>`;
  }

  function renderAccessibility() {
    return `<section class="page-content narrow-page">
      <div class="card-surface accessibility-card">
        <span class="feature-icon">${icon("sparkles")}</span><span class="eyebrow eyebrow-small">ACESSIBILIDADE · PREFERÊNCIA LOCAL</span>
        <h2>Mais fácil de usar</h2><p>Ative o modo simples para destacar as ações principais, aumentar os alvos de toque e usar textos ainda mais diretos.</p>
        <label class="setting-row"><span><strong>Interface simplificada</strong><small>Esta escolha fica salva neste navegador.</small></span><input type="checkbox" data-action="toggle-simple-mode" ${state.simpleMode ? "checked" : ""}></label>
        <ul class="accessibility-list"><li>Foco visível e navegação por teclado.</li><li>Estados acompanhados por ícones e rótulos.</li><li>Filtros e valores apresentados em português simples.</li><li>No modo simples, pagamento PIX pode ser confirmado numa etapa demonstrativa.</li></ul>
        ${button("Voltar para encontrar vagas", "open-discover", "button button-primary button-wide")}
      </div>
    </section>`;
  }

  function renderMore() {
    const sessionText = state.session && state.session.active ? "Sessão em andamento" : "Nenhuma sessão ativa";
    return `<section class="page-content more-page">
      <div class="more-grid">
        <button type="button" class="more-card card-surface" data-nav="accessibility"><span class="feature-icon">${icon("sparkles")}</span><strong>Acessibilidade</strong><small>Ative uma interface simplificada.</small>${icon("chevron")}</button>
        <button type="button" class="more-card card-surface" data-nav="notifications"><span class="feature-icon">${icon("bell")}</span><strong>Avisos e lembretes</strong><small>Preferências de alertas demonstrativos.</small>${icon("chevron")}</button>
        <button type="button" class="more-card card-surface" data-nav="cash-points"><span class="feature-icon">${icon("cash")}</span><strong>Pontos presenciais</strong><small>Endereços fictícios e instruções.</small>${icon("chevron")}</button>
        <button type="button" class="more-card card-surface" data-nav="support"><span class="feature-icon">${icon("chat")}</span><strong>Suporte demonstrativo</strong><small>Chat e telefone fictícios.</small>${icon("chevron")}</button>
        <button type="button" class="more-card card-surface" data-nav="session"><span class="feature-icon">${icon("clock")}</span><strong>Minha sessão</strong><small>${sessionText}</small>${icon("chevron")}</button>
        <button type="button" class="more-card card-surface" data-nav="history"><span class="feature-icon">${icon("history")}</span><strong>Histórico</strong><small>${state.history.length} comprovantes ou renovações.</small>${icon("chevron")}</button>
      </div>
    </section>`;
  }

  function renderCancelled() {
    return `<section class="page-content narrow-page"><div class="empty-state cancelled-state">
      <span class="empty-icon">${icon("close")}</span><span class="demo-tag">ESTADO DE DEMONSTRAÇÃO</span>
      <h3>Pagamento cancelado</h3><p>Nenhuma cobrança foi feita e a vaga não foi ativada. Você pode tentar novamente ou voltar à tarifa.</p>
      <div class="stacked-actions">${button("Tentar outra vez", "retry-payment", "button button-primary button-wide")}${button("Voltar à tarifa", "return-to-pricing", "button button-secondary button-wide")}${button("Voltar para buscar vagas", "open-discover", "button button-quiet")}</div>
    </div></section>`;
  }

  function renderPaymentError() {
    return `<section class="page-content narrow-page"><div class="empty-state error-state">
      <span class="empty-icon">${icon("info")}</span><span class="demo-tag">FALHA SIMULADA · SEM TRANSAÇÃO</span>
      <h3>Não foi possível confirmar</h3><p>O erro foi criado pela própria demonstração. Nenhum pagamento foi enviado.</p>
      <div class="stacked-actions">${button("Tentar novamente", "retry-payment", "button button-primary button-wide")}${button("Cancelar pagamento", "cancel-payment", "button button-secondary button-wide")}</div>
    </div></section>`;
  }

  function renderPage() {
    switch (state.currentPage) {
      case "parking-detail": return renderParkingDetail();
      case "spot-detail": return renderSpotDetail();
      case "pricing": return renderPricing();
      case "payment": return renderPayment();
      case "pix": return renderPix();
      case "cash": return renderCash();
      case "cash-code": return renderCashCode();
      case "confirmation": return renderConfirmation();
      case "cancelled": return renderCancelled();
      case "payment-error": return renderPaymentError();
      case "receipt": return renderReceipt();
      case "session": return renderSession();
      case "renewal": return renderRenewal();
      case "renewed": return renderRenewed();
      case "history": return renderHistory();
      case "notifications": return renderNotifications();
      case "support": return renderSupport();
      case "cash-points": return renderCashPoints();
      case "more": return renderMore();
      case "accessibility": return renderAccessibility();
      default: return renderDiscovery();
    }
  }

  function beginPayment() {
    if (getSelectedSpotStatus() !== "available") {
      showToast("Selecione uma vaga que esteja disponível na demonstração.");
      navigate("parking-detail");
      return;
    }
    const draft = currentPaymentDraft();
    draft.parkingId = state.parkingId;
    draft.spotCode = state.spotCode;
    draft.durationMinutes = state.durationMinutes;
    draft.amount = getParking().hourlyRate * state.durationMinutes / 60;
    draft.status = "pending";
    draft.plate = state.plate;
    saveState();
    navigate("payment");
  }

  function makeTransaction(type, fields) {
    const id = makeId(type === "renewal" ? "REN" : "REC");
    const record = {
      id,
      type,
      parkingId: fields.parkingId,
      spotCode: fields.spotCode,
      amount: fields.amount,
      durationMinutes: fields.durationMinutes,
      method: fields.method,
      pointId: fields.pointId || "",
      startedAt: fields.startedAt,
      endsAt: fields.endsAt,
      createdAt: Date.now(),
      authCode: `#VP-${Math.floor(10000 + Math.random() * 90000)}-${id.slice(-4)}`
    };
    state.history.push(record);
    if (state.history.length > 50) state.history.shift();
    state.selectedReceiptId = record.id;
    return record;
  }

  function finishPayment() {
    const draft = state.paymentDraft;
    if (!draft || draft.status === "cancelled") {
      showToast("Não há pagamento pendente para confirmar. Escolha novamente uma forma de pagamento.");
      navigate("payment");
      return;
    }
    if (!draft.method) draft.method = "pix";
    const startedAt = Date.now();
    const endsAt = startedAt + draft.durationMinutes * 60_000;
    draft.status = "paid-demo";
    state.session = {
      active: true,
      endedNormally: false,
      parkingId: draft.parkingId,
      spotCode: draft.spotCode,
      plate: draft.plate || state.plate,
      durationMinutes: draft.durationMinutes,
      totalAmount: draft.amount,
      startedAt,
      endsAt,
      expiresAt: Date.now() + draft.durationMinutes * DEMO_MINUTE_MS,
      paymentMethod: draft.method,
      authCode: "",
      reminderShown: false,
      reminderPreview: false,
      alertDismissed: false
    };
    const transaction = makeTransaction("payment", {
      parkingId: draft.parkingId,
      spotCode: draft.spotCode,
      amount: draft.amount,
      durationMinutes: draft.durationMinutes,
      method: draft.method,
      pointId: draft.pointId,
      startedAt,
      endsAt
    });
    state.session.authCode = transaction.authCode;
    state.session.transactionId = transaction.id;
    saveState();
    navigate("confirmation");
    showToast("Pagamento demonstrativo confirmado. Nenhuma cobrança foi feita.");
  }

  function cancelPayment() {
    if (state.paymentDraft) {
      state.paymentDraft.status = "cancelled";
      state.paymentDraft.cancelledAt = Date.now();
      saveState();
    }
    navigate("cancelled");
    showToast("Pagamento cancelado. Nenhuma cobrança foi feita.");
  }

  function startRenewal() {
    const session = state.session;
    if (!session || !session.active) {
      showToast("Não existe uma sessão ativa para renovar.");
      navigateRoot("session");
      return;
    }
    const remaining = MAX_DURATION - session.durationMinutes;
    if (remaining < 30) {
      showToast("Esta sessão já atingiu o limite demonstrativo de 2 horas.");
      return;
    }
    state.renewalMinutes = Math.min(30, remaining);
    navigate("renewal");
  }

  function confirmRenewal() {
    const session = state.session;
    if (!session || !session.active) {
      showToast("A sessão não está ativa. Não foi possível simular a renovação.");
      navigateRoot("session");
      return;
    }
    const extension = Math.min(state.renewalMinutes, MAX_DURATION - session.durationMinutes);
    if (extension < 30) {
      showToast("O limite de 2 horas foi atingido; não há período para adicionar.");
      navigateRoot("session");
      return;
    }
    const parking = getParking(session.parkingId);
    const now = Date.now();
    const previousEnd = Math.max(session.endsAt, now);
    session.durationMinutes += extension;
    session.totalAmount += parking.hourlyRate * extension / 60;
    session.endsAt = previousEnd + extension * 60_000;
    session.expiresAt = Math.max(session.expiresAt, now) + extension * DEMO_MINUTE_MS;
    session.reminderShown = false;
    session.reminderPreview = false;
    session.alertDismissed = false;
    const record = makeTransaction("renewal", {
      parkingId: session.parkingId,
      spotCode: session.spotCode,
      amount: parking.hourlyRate * extension / 60,
      durationMinutes: extension,
      method: "renewal",
      startedAt: previousEnd,
      endsAt: session.endsAt
    });
    session.transactionId = record.id;
    saveState();
    navigate("renewed");
    showToast("Renovação demonstrativa concluída.");
  }

  function simulateReminder() {
    if (!state.session || !state.session.active) {
      if (state.remindersEnabled) showToast("Ative uma sessão demonstrativa para testar o lembrete.");
      else showToast("Os lembretes estão desativados.");
      return;
    }
    if (!state.remindersEnabled) {
      showToast("Os lembretes estão desativados. Ative-os para ver o aviso.");
      return;
    }
    state.session.reminderShown = true;
    state.session.reminderPreview = true;
    state.session.alertDismissed = false;
    saveState();
    render();
    showToast(`Lembrete demonstrativo: término às ${formatTime(state.session.endsAt)}.`);
  }

  function startQrOrCash(method) {
    const draft = currentPaymentDraft();
    draft.method = method;
    draft.status = "pending";
    saveState();
    navigate(method === "cash" ? "cash" : "pix");
  }

  async function copyToClipboard(text, label) {
    let copied = false;
    try {
      if (navigator.clipboard && window.isSecureContext) {
        await navigator.clipboard.writeText(text);
        copied = true;
      } else {
        const input = document.createElement("textarea");
        input.value = text;
        input.setAttribute("readonly", "");
        input.style.position = "fixed";
        input.style.left = "-1000px";
        document.body.append(input);
        input.select();
        copied = document.execCommand("copy");
        input.remove();
      }
    } catch (error) {
      copied = false;
    }
    showToast(copied ? `${label} copiado para a área de transferência.` : `Copie manualmente o ${label.toLowerCase()} exibido na tela.`);
  }

  function nearestAlternativeForMap() {
    if (state.filter !== "available" || !state.simulateFullArea || state.searchQuery.trim()) return [];
    const nearest = getNearestAlternative();
    return nearest ? [nearest] : [];
  }

  function handleAction(action, target) {
    const parkingId = target.dataset.parkingId;
    const spot = target.dataset.spot;
    const minutes = Number(target.dataset.minutes);
    switch (action) {
      case "back": goBack(); break;
      case "open-discover": navigateRoot("discover"); break;
      case "open-history": navigateRoot("history"); break;
      case "open-session": navigateRoot("session"); break;
      case "view-receipt": {
        if (state.session) state.selectedReceiptId = state.session.transactionId || state.selectedReceiptId;
        saveState();
        navigate("receipt");
        break;
      }
      case "select-parking": {
        if (!locations.some((item) => item.id === parkingId)) return;
        state.parkingId = parkingId;
        state.spotCode = "";
        state.paymentDraft = null;
        state.simplePaymentMethod = "pix";
        saveState();
        navigate("parking-detail");
        break;
      }
      case "select-spot": {
        const parking = getParking();
        const spotIndex = Number(spot && spot.split("-")[1]) - 1;
        if (!spot || !Number.isInteger(spotIndex) || spotStatus(parking, spotIndex) !== "available") {
          showToast("Essa vaga não está disponível na demonstração. Escolha outra.");
          render();
          return;
        }
        if (state.spotCode !== spot) {
          state.paymentDraft = null;
          state.simplePaymentMethod = "pix";
        }
        state.spotCode = spot;
        saveState();
        navigate("spot-detail");
        break;
      }
      case "use-selected-spot": {
        const available = main.querySelector(".spot-tile.spot-available");
        if (available) handleAction("select-spot", available);
        else showToast("Este estacionamento não tem vagas livres confirmadas na demonstração.");
        break;
      }
      case "continue-to-pricing":
        if (getSelectedSpotStatus() !== "available") {
          showToast("A vaga selecionada não está mais disponível.");
          navigate("parking-detail");
          break;
        }
        navigate("pricing");
        break;
      case "duration-down":
        state.durationMinutes = Math.max(30, state.durationMinutes - 30);
        saveState();
        render();
        break;
      case "duration-up":
        state.durationMinutes = Math.min(MAX_DURATION, state.durationMinutes + 30);
        saveState();
        render();
        break;
      case "set-duration":
        if (DURATION_OPTIONS.includes(minutes)) {
          state.durationMinutes = minutes;
          saveState();
          render();
        }
        break;
      case "continue-to-payment": beginPayment(); break;
      case "simple-method":
        if (["pix", "cash"].includes(target.dataset.method)) {
          state.simplePaymentMethod = target.dataset.method;
          saveState();
          render();
        }
        break;
      case "complete-simple-payment": {
        const method = state.paymentDraft?.method || state.simplePaymentMethod || "pix";
        if (method === "cash") {
          const draft = currentPaymentDraft();
          draft.method = "cash";
          saveState();
          navigate("cash");
        } else {
          const draft = currentPaymentDraft();
          draft.method = "pix";
          saveState();
          finishPayment();
        }
        break;
      }
      case "choose-payment":
        if (["pix", "cash"].includes(target.dataset.method)) startQrOrCash(target.dataset.method);
        break;
      case "copy-pix": copyToClipboard(makeFakePixKey(), "Chave PIX fictícia"); break;
      case "copy-cash-code":
        if (state.paymentDraft) copyToClipboard(state.paymentDraft.cashCode, "Código fictício");
        break;
      case "choose-cash-point": {
        const point = cashPoints.find((item) => item.id === target.dataset.pointId);
        if (!point) {
          showToast("Esse ponto não está disponível na demonstração.");
          break;
        }
        const draft = currentPaymentDraft();
        draft.method = "cash";
        draft.pointId = point.id;
        draft.status = "pending";
        saveState();
        navigate("cash-code");
        break;
      }
      case "complete-payment": finishPayment(); break;
      case "simulate-payment-error":
        if (state.paymentDraft) state.paymentDraft.status = "error-demo";
        saveState();
        navigate("payment-error");
        showToast("Erro de pagamento criado pela demonstração.");
        break;
      case "cancel-payment": cancelPayment(); break;
      case "retry-payment":
        if (state.paymentDraft) {
          state.paymentDraft.status = "pending";
          state.paymentDraft.cancelledAt = null;
          saveState();
          navigate(state.paymentDraft.method === "cash" ? "cash" : "payment");
        } else {
          navigateRoot("discover");
        }
        break;
      case "return-to-pricing":
        if (state.paymentDraft) {
          state.parkingId = state.paymentDraft.parkingId;
          state.spotCode = state.paymentDraft.spotCode;
          state.durationMinutes = state.paymentDraft.durationMinutes;
        }
        navigate("pricing");
        break;
      case "simulate-area":
        state.simulateFullArea = !state.simulateFullArea;
        if (state.simulateFullArea) state.filter = "available";
        saveState();
        render();
        showToast(state.simulateFullArea
          ? `Simulação ativa: área de ${SEARCH_RADIUS_METRES} m lotada.`
          : "Disponibilidade demonstrativa restaurada.");
        break;
      case "set-filter": setFilter(target.dataset.filter); break;
      case "show-all":
        state.filter = "all";
        saveState();
        render();
        break;
      case "clear-search":
      case "recenter":
        state.searchQuery = "";
        state.destinationName = "";
        saveState();
        render();
        if (action === "recenter") showToast("Exibindo o ponto de referência fictício.");
        break;
      case "simulate-reminder": simulateReminder(); break;
      case "dismiss-alert":
        if (state.session) {
          state.session.alertDismissed = true;
          saveState();
          renderGlobalAlert();
        }
        break;
      case "toggle-reminders":
        state.remindersEnabled = target.checked;
        if (!target.checked && state.session) {
          state.session.reminderShown = false;
          state.session.reminderPreview = false;
          state.session.alertDismissed = true;
        }
        saveState();
        if (state.currentPage === "session") render();
        showToast(target.checked ? "Lembretes demonstrativos ativados." : "Lembretes desativados.");
        break;
      case "start-renewal": startRenewal(); break;
      case "set-renewal-duration":
        if (DURATION_OPTIONS.includes(minutes) && state.session
          && minutes <= MAX_DURATION - state.session.durationMinutes) {
          state.renewalMinutes = minutes;
          saveState();
          render();
        }
        break;
      case "confirm-renewal": confirmRenewal(); break;
      case "end-session":
        if (state.session && state.session.active) {
          state.session.active = false;
          state.session.endedNormally = false;
          state.session.endedAt = Date.now();
          saveState();
          navigateRoot("discover");
          showToast("Sessão demonstrativa encerrada. Nenhuma cobrança foi feita.");
        }
        break;
      case "open-history-receipt":
        if (state.history.some((item) => item.id === target.dataset.recordId)) {
          state.selectedReceiptId = target.dataset.recordId;
          saveState();
          navigate("receipt");
        }
        break;
      case "copy-receipt": {
        const receipt = getReceipt();
        if (receipt) copyToClipboard(receipt.authCode, "Identificação demonstrativa");
        break;
      }
      case "set-reminder-lead":
        if ([3, 5, 10, 15].includes(minutes)) {
          const form = state.currentPage === "notifications"
            ? document.querySelector("#notification-form")
            : null;
          if (form) {
            state.remindersEnabled = form.elements.enabled.checked;
            state.pushEnabled = form.elements.push.checked;
            state.smsEnabled = form.elements.sms.checked;
            if (form.elements.phone) state.phone = form.elements.phone.value.trim();
          }
          state.reminderMinutes = minutes;
          if (state.session) {
            state.session.reminderShown = false;
            state.session.alertDismissed = false;
          }
          saveState();
          render();
        }
        break;
      case "test-support-phone":
      case "show-support-phone":
        showToast("Telefone fictício: 0800 000 0000. Nenhuma ligação foi iniciada.");
        break;
      case "toggle-simple-mode":
        state.simpleMode = target.checked;
        saveState();
        render();
        showToast(state.simpleMode ? "Modo simples ativado." : "Modo completo ativado.");
        break;
      default: showToast("Ação indisponível. Tente voltar para a tela anterior.");
    }
  }

  function submitSupportMessage(form) {
    const input = form.elements.message;
    const text = input.value.trim();
    if (!text) {
      showToast("Escreva uma dúvida curta para testar o chat demonstrativo.");
      input.focus();
      return;
    }
    const query = normalise(text);
    state.chatMessages.push({ sender: "you", text });
    let reply = "Este é um atendimento fictício. Você pode continuar navegando ou voltar à busca.";
    if (query.includes("pix") || query.includes("pagamento")) reply = "O PIX desta apresentação é ilustrativo. Use “Simular pagamento recebido” para avançar sem cobrança.";
    else if (query.includes("vaga") || query.includes("endereco") || query.includes("endereço")) reply = "Use a busca por endereço ou destino e abra um estacionamento para ver a planta fictícia das vagas.";
    else if (query.includes("preco") || query.includes("preço") || query.includes("tarifa")) reply = "A tarifa estimada aparece antes do pagamento. Ajuste 30, 60, 90 ou 120 minutos para comparar.";
    else if (query.includes("dinheiro") || query.includes("ponto")) reply = "Escolha dinheiro na tela de pagamento para ver os pontos e códigos totalmente fictícios.";
    state.chatMessages.push({ sender: "agent", text: reply });
    state.chatMessages = state.chatMessages.slice(-30);
    saveState();
    render();
    const transcript = document.querySelector("#chat-transcript");
    transcript.scrollTop = transcript.scrollHeight;
    document.querySelector("#support-message").focus();
  }

  function handleSubmit(event) {
    event.preventDefault();
    if (event.target.id === "search-form") {
      const input = event.target.elements.q;
      state.searchQuery = input.value.trim();
      const destination = findDestination(state.searchQuery);
      state.destinationName = destination ? destination.name : "";
      saveState();
      render();
      const heading = document.querySelector("#results-title");
      if (heading) heading.scrollIntoView({ behavior: state.simpleMode ? "auto" : "smooth", block: "start" });
    } else if (event.target.id === "support-form") {
      submitSupportMessage(event.target);
    } else if (event.target.id === "notification-form") {
      const form = event.target;
      const phone = form.elements.phone ? form.elements.phone.value.trim() : state.phone;
      if (form.elements.sms.checked && phone.replace(/\D/g, "").length < 10) {
        showToast("Informe um telefone fictício com DDD para salvar a preferência de exemplo.");
        form.elements.phone?.focus();
        return;
      }
      state.remindersEnabled = form.elements.enabled.checked;
      state.pushEnabled = form.elements.push.checked;
      state.smsEnabled = form.elements.sms.checked;
      state.phone = phone;
      saveState();
      render();
      showToast("Preferências demonstrativas salvas neste navegador.");
    }
  }

  function tick() {
    const session = state.session;
    if (session && session.active) {
      const remaining = remainingDemoMinutes(session);
      if (remaining <= 0) {
        session.active = false;
        session.endedNormally = true;
        session.endedAt = Date.now();
        saveState();
        render();
        showToast("O período da demonstração terminou.");
      } else if (state.remindersEnabled && !session.reminderShown && remaining <= state.reminderMinutes) {
        session.reminderShown = true;
        session.reminderPreview = false;
        session.alertDismissed = false;
        saveState();
        renderGlobalAlert();
        if (state.currentPage === "session") render();
        showToast(`Lembrete demonstrativo: faltam ${remaining} min simulados.`);
      }
      updateSessionTimer();
    }

    if (Date.now() - state.lastAvailabilityAt >= 12_000) {
      state.availabilityCycle++;
      state.lastAvailabilityAt = Date.now();
      saveState();
      if (state.currentPage === "discover" && document.activeElement?.id !== "search-input") render();
    } else {
      updateAvailabilityAge();
    }
  }

  function updateSessionTimer() {
    if (!state.session || !state.session.active) return;
    const remaining = remainingDemoMinutes(state.session);
    const minutesDisplay = document.querySelector("[data-session-minutes]");
    if (minutesDisplay) minutesDisplay.textContent = formatRemaining(remaining);
    const ring = document.querySelector(".timer-ring");
    if (ring) ring.style.setProperty("--timer-progress", `${Math.max(0, Math.min(100, remaining / Math.max(state.session.durationMinutes, 1) * 100))}%`);
    const status = document.querySelector("[data-session-status]");
    if (status) status.textContent = remaining <= 5 ? "Atenção: o período está acabando" : remaining <= 15 ? "Atenção" : "Tempo seguro";
    const label = document.querySelector("#last-updated");
    if (label) label.innerHTML = `${icon("clock")} Atualizado há ${Math.floor((Date.now() - state.lastAvailabilityAt) / 1000)} s (simulação)`;
  }

  function updateAvailabilityAge() {
    const label = document.querySelector("#last-updated");
    if (!label) return;
    const age = Math.max(0, Math.floor((Date.now() - state.lastAvailabilityAt) / 1000));
    if (age === lastRenderedMinute) return;
    lastRenderedMinute = age;
    label.innerHTML = `${icon("clock")} Atualizado há ${age} s (simulação)`;
  }

  main.addEventListener("click", (event) => {
    const control = event.target.closest("[data-action], [data-nav]");
    if (!control) return;
    if (control.dataset.nav) {
      if (rootPages.has(control.dataset.nav) || pageNames.has(control.dataset.nav)) navigateRoot(control.dataset.nav);
      return;
    }
    handleAction(control.dataset.action, control);
  });

  main.addEventListener("change", (event) => {
    const control = event.target;
    if (control.id === "sort-select") {
      if (["distance", "price", "spaces"].includes(control.value)) {
        state.sort = control.value;
        saveState();
        render();
      }
      return;
    }
    if (control.matches('[data-action="toggle-reminders"]')) handleAction("toggle-reminders", control);
    if (control.matches('[data-action="toggle-simple-mode"]')) handleAction("toggle-simple-mode", control);
  });

  main.addEventListener("submit", handleSubmit);

  document.querySelector(".primary-nav").addEventListener("click", (event) => {
    const control = event.target.closest("[data-nav]");
    if (control) navigateRoot(control.dataset.nav);
  });

  document.querySelector(".bottom-nav").addEventListener("click", (event) => {
    const control = event.target.closest("[data-nav]");
    if (control) navigateRoot(control.dataset.nav);
  });

  document.querySelector(".app-footer").addEventListener("click", (event) => {
    const control = event.target.closest("[data-nav]");
    if (control) navigateRoot(control.dataset.nav);
  });

  document.querySelector("#brand-home").addEventListener("click", (event) => {
    event.preventDefault();
    state.searchQuery = "";
    state.destinationName = "";
    state.filter = "all";
    state.sort = "distance";
    state.simulateFullArea = false;
    saveState();
    navigateRoot("discover");
  });

  document.querySelector("#simple-mode").addEventListener("change", (event) => {
    handleAction("toggle-simple-mode", event.currentTarget);
  });

  document.querySelector("#global-alert").addEventListener("click", (event) => {
    const control = event.target.closest("[data-nav], [data-action]");
    if (!control) return;
    if (control.dataset.nav) navigateRoot(control.dataset.nav);
    else handleAction(control.dataset.action, control);
  });

  if (state.session && state.session.active && state.session.expiresAt <= Date.now()) {
    state.session.active = false;
    state.session.endedNormally = true;
    state.session.endedAt = Date.now();
    saveState();
  }

  if (state.currentPage === "discover") {
    const filters = document.querySelector(".filter-group");
    if (filters) filters.setAttribute("aria-label", "Filtros de estacionamentos");
  }
  render();
  if (persistenceNotice) renderGlobalAlert();
  window.setInterval(tick, 1000);
}());
