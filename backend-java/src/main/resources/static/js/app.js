const API = "/api";
let state = {
  token: localStorage.getItem("rp_token"),
  user: JSON.parse(localStorage.getItem("rp_user") || "null"),
  barrios: [],
  equipo: [],
  expertTabs: [],
  activeView: "agenda",
  weekOffset: 0
};

// Catálogo unificado de niveles (Rol + Rango) con nombres limpios para el usuario
const NIVELES_CARRERA = [
  { key: "EXPERTO|EXPERTO", rol: "EXPERTO", rango: "EXPERTO", label: "Experto" },
  { key: "DISTRIBUIDOR|DISTRIBUIDOR_JUNIOR", rol: "DISTRIBUIDOR", rango: "DISTRIBUIDOR_JUNIOR", label: "Distribuidor Junior" },
  { key: "DISTRIBUIDOR|DISTRIBUIDOR_NIVEL_3", rol: "DISTRIBUIDOR", rango: "DISTRIBUIDOR_NIVEL_3", label: "Distribuidor Nivel 3" },
  { key: "DISTRIBUIDOR|DISTRIBUIDOR_NIVEL_2", rol: "DISTRIBUIDOR", rango: "DISTRIBUIDOR_NIVEL_2", label: "Distribuidor Nivel 2" },
  { key: "DISTRIBUIDOR|DISTRIBUIDOR_NIVEL_1", rol: "DISTRIBUIDOR", rango: "DISTRIBUIDOR_NIVEL_1", label: "Distribuidor Nivel 1" },
  { key: "DISTRIBUIDOR|BLUE_NETWORK", rol: "DISTRIBUIDOR", rango: "BLUE_NETWORK", label: "Distribuidor Blue Network" },
  { key: "DISTRIBUIDOR|ROYAL_NETWORK", rol: "DISTRIBUIDOR", rango: "ROYAL_NETWORK", label: "Distribuidor Royal Network" },
  { key: "DISTRIBUIDOR|PREMIER_NETWORK_LEADER_DT", rol: "DISTRIBUIDOR", rango: "PREMIER_NETWORK_LEADER_DT", label: "Premier Network Leader" },
  { key: "DISTRIBUIDOR|MASTER_NETWORK_LEADER", rol: "DISTRIBUIDOR", rango: "MASTER_NETWORK_LEADER", label: "Master Network Leader" },
  { key: "DISTRIBUIDOR|ELITE_NETWORK_LEADER", rol: "DISTRIBUIDOR", rango: "ELITE_NETWORK_LEADER", label: "Elite Network Leader" }
];

const ETIQUETAS_LIMPIAS = {
  // Roles y rangos
  DISTRIBUIDOR: "Distribuidor",
  EXPERTO: "Experto",
  EXPERTO_INICIAL: "Experto",
  EXPERTO_SENIOR: "Experto",
  DISTRIBUIDOR_JUNIOR: "Distribuidor Junior",
  DISTRIBUIDOR_NIVEL_3: "Distribuidor Nivel 3",
  DISTRIBUIDOR_NIVEL_2: "Distribuidor Nivel 2",
  DISTRIBUIDOR_NIVEL_1: "Distribuidor Nivel 1",
  BLUE_NETWORK: "Distribuidor Blue Network",
  ROYAL_NETWORK: "Distribuidor Royal Network",
  PREMIER_NETWORK_LEADER_DT: "Premier Network Leader",
  MASTER_NETWORK_LEADER: "Master Network Leader",
  ELITE_NETWORK_LEADER: "Elite Network Leader",
  // Estados de cita
  PENDIENTE_ASIGNACION: "Pendiente de asignación",
  ASIGNADA: "Asignada",
  ACEPTADA: "Aceptada",
  RECHAZADA_EN_REASIGNACION: "En reasignación",
  REALIZADA: "Realizada",
  CANCELADA: "Cancelada",
  // Tipos de demostración
  PERSONAL: "Personal",
  COMPARTIDA: "Compartida",
  ENTRENAMIENTO: "Entrenamiento",
  // Motivos de rechazo
  UBICACION_LEJANA: "Ubicación lejana",
  MOTIVOS_PERSONALES: "Motivos personales",
  OTRA: "Otro motivo",
  // Códigos de resultado
  COD_72: "Código 72",
  COD_47: "Código 47",
  NP: "No presentó (NP)",
  PC: "Por confirmar (PC)",
  PD: "Pendiente (PD)",
  CC: "Cerrada con compra (CC)"
};

function textoLimpio(valor) {
  if (!valor) return "";
  return ETIQUETAS_LIMPIAS[valor] || String(valor).replace(/_/g, " ");
}

async function apiFetch(path, options = {}) {
  const headers = { "Content-Type": "application/json", ...(options.headers || {}) };
  if (state.token) headers["Authorization"] = `Bearer ${state.token}`;
  const res = await fetch(`${API}${path}`, { ...options, headers });
  const text = await res.text();
  const data = text ? JSON.parse(text) : null;
  if (!res.ok) {
    const err = new Error(data?.mensaje || "Error en la solicitud");
    err.status = res.status;
    err.data = data;
    throw err;
  }
  return data;
}

window.copiarTexto = async (texto, btnEl) => {
  try {
    await navigator.clipboard.writeText(texto);
    if (btnEl) {
      const orig = btnEl.textContent;
      btnEl.textContent = "✔ Copiado";
      setTimeout(() => (btnEl.textContent = orig), 1800);
    } else {
      alert("Ubicación copiada al portapapeles.");
    }
  } catch {
    prompt("Copia esta ubicación:", texto);
  }
};

function formatDateISO(d) { return d.toISOString().split("T")[0]; }

function getWeekDates(offset = 0) {
  const now = new Date();
  const day = now.getDay();
  const diffToMonday = day === 0 ? -6 : 1 - day;
  const monday = new Date(now);
  monday.setDate(now.getDate() + diffToMonday + offset * 7);
  return Array.from({ length: 7 }, (_, i) => {
    const d = new Date(monday);
    d.setDate(monday.getDate() + i);
    return d;
  });
}

// ---- SELECTOR UNIFICADO OPENSTREETMAP (NOMINATIM + LEAFLET + COPIAR) ----
const mapInstances = {};

function renderOsmPickerHtml(prefix, labelTitulo = "Dirección en mapa") {
  return `
    <div class="field full" style="background:#F8FAFC;padding:14px;border-radius:12px;border:1px solid var(--border);">
      <label>${labelTitulo}</label>
      <div style="display:flex;gap:8px;flex-wrap:wrap;">
        <input id="${prefix}Dir" style="flex:1;min-width:220px;" required placeholder="Ej. Calle 85 # 15-20, Bogotá (o mueve el marcador)" />
        <button type="button" class="btn-gold" onclick="buscarDireccionOSM('${prefix}')">Buscar en mapa</button>
        <button type="button" class="btn-outline" onclick="copiarUbicacionPicker('${prefix}', this)">Copiar ubicación</button>
      </div>
      <div class="form-grid" style="margin-top:10px;">
        <div class="field"><label>Barrio o Sector</label><input id="${prefix}Barrio" required placeholder="Se completa automático o escríbelo" /></div>
        <div class="field"><label>Ciudad</label><input id="${prefix}Ciudad" required value="Bogotá" /></div>
      </div>
      <input type="hidden" id="${prefix}Lat" value="4.6533" />
      <input type="hidden" id="${prefix}Lon" value="-74.0836" />
      <div id="${prefix}Map" style="height:220px;border-radius:10px;border:1px solid var(--border);margin-top:10px;"></div>
      <small id="${prefix}CoordsLabel" class="muted" style="margin-top:6px;">Haz clic en el mapa o arrastra el marcador azul para ajustar el punto exacto.</small>
    </div>
  `;
}

function initOsmPicker(prefix, lat = 4.6533, lon = -74.0836) {
  setTimeout(() => {
    const el = document.getElementById(`${prefix}Map`);
    if (!el || typeof L === "undefined") return;
    if (mapInstances[prefix]) mapInstances[prefix].remove();

    const map = L.map(`${prefix}Map`).setView([lat, lon], 14);
    L.tileLayer("https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png", {
      attribution: "&copy; OpenStreetMap"
    }).addTo(map);

    const marker = L.marker([lat, lon], { draggable: true }).addTo(map);
    const updatePoint = async (newLat, newLon, reverse = true) => {
      document.getElementById(`${prefix}Lat`).value = newLat.toFixed(8);
      document.getElementById(`${prefix}Lon`).value = newLon.toFixed(8);
      document.getElementById(`${prefix}CoordsLabel`).textContent =
        `Coordenadas seleccionadas: ${newLat.toFixed(5)}, ${newLon.toFixed(5)}`;
      if (reverse) {
        try {
          const r = await fetch(`https://nominatim.openstreetmap.org/reverse?format=json&lat=${newLat}&lon=${newLon}&addressdetails=1`);
          const data = await r.json();
          if (data?.address) {
            const addr = data.address;
            const barrio = addr.suburb || addr.neighbourhood || addr.quarter || addr.city_district || "Zona Centro";
            const ciudad = addr.city || addr.town || addr.state || "Bogotá";
            if (!document.getElementById(`${prefix}Dir`).value.trim()) {
              document.getElementById(`${prefix}Dir`).value = data.display_name.split(",").slice(0, 3).join(", ");
            }
            document.getElementById(`${prefix}Barrio`).value = barrio;
            document.getElementById(`${prefix}Ciudad`).value = ciudad;
          }
        } catch {}
      }
    };

    marker.on("dragend", () => {
      const pos = marker.getLatLng();
      updatePoint(pos.lat, pos.lng, true);
    });
    map.on("click", (e) => {
      marker.setLatLng(e.latlng);
      updatePoint(e.latlng.lat, e.latlng.lng, true);
    });

    mapInstances[prefix] = map;
    mapInstances[prefix + "_marker"] = marker;
  }, 150);
}


async function asegurarGeocodificacion(prefix) {
  const latEl = document.getElementById(`${prefix}Lat`);
  const lonEl = document.getElementById(`${prefix}Lon`);
  const dir = document.getElementById(`${prefix}Dir`).value.trim();
  const ciudad = document.getElementById(`${prefix}Ciudad`).value.trim();
  const lat = parseFloat(latEl.value);
  const lon = parseFloat(lonEl.value);
  if (dir && Math.abs(lat - 4.6533) < 0.0001 && Math.abs(lon - (-74.0836)) < 0.0001) {
    try {
      const q = encodeURIComponent(`${dir}, ${ciudad}`);
      const res = await fetch(`https://nominatim.openstreetmap.org/search?format=json&limit=1&q=${q}`);
      const list = await res.json();
      if (list && list.length > 0) {
        latEl.value = parseFloat(list[0].lat).toFixed(8);
        lonEl.value = parseFloat(list[0].lon).toFixed(8);
      }
    } catch {}
  }
}

window.buscarDireccionOSM = async (prefix) => {
  const q = document.getElementById(`${prefix}Dir`).value.trim();
  const ciudad = document.getElementById(`${prefix}Ciudad`).value.trim();
  if (!q) return alert("Escribe una dirección para buscarla en el mapa.");
  const query = encodeURIComponent(`${q}, ${ciudad}`);
  try {
    const res = await fetch(`https://nominatim.openstreetmap.org/search?format=json&addressdetails=1&limit=1&q=${query}`);
    const list = await res.json();
    if (!list || list.length === 0) {
      return alert("No se encontró esa dirección exacta. Puedes mover el marcador manualmente en el mapa.");
    }
    const item = list[0];
    const lat = parseFloat(item.lat);
    const lon = parseFloat(item.lon);
    document.getElementById(`${prefix}Lat`).value = lat.toFixed(8);
    document.getElementById(`${prefix}Lon`).value = lon.toFixed(8);
    const addr = item.address || {};
    document.getElementById(`${prefix}Barrio`).value =
      addr.suburb || addr.neighbourhood || addr.quarter || addr.city_district || "Zona General";
    if (addr.city || addr.town) {
      document.getElementById(`${prefix}Ciudad`).value = addr.city || addr.town;
    }
    document.getElementById(`${prefix}CoordsLabel`).textContent =
      `Ubicado en mapa: ${lat.toFixed(5)}, ${lon.toFixed(5)}`;

    const map = mapInstances[prefix];
    const marker = mapInstances[prefix + "_marker"];
    if (map && marker) {
      map.setView([lat, lon], 16);
      marker.setLatLng([lat, lon]);
    }
  } catch {
    alert("No fue posible consultar el mapa en este momento.");
  }
};

window.copiarUbicacionPicker = (prefix, btn) => {
  const dir = document.getElementById(`${prefix}Dir`).value.trim();
  window.copiarTexto(dir, btn);
};

// ---- LOGIN Y NAVEGACIÓN ----
document.addEventListener("DOMContentLoaded", () => {
  document.getElementById("loginForm").addEventListener("submit", handleLogin);
  document.getElementById("btnLogout").addEventListener("click", logout);
  document.getElementById("btnMiPassword").addEventListener("click", () => openCambiarPasswordModal(state.user.idUsuario, state.user.nombreCompleto));
  document.getElementById("modalClose").addEventListener("click", closeModal);
  document.getElementById("btnNuevaCitaGlobal").addEventListener("click", openNuevaCitaModal);
  if (state.token && state.user) initApp();
});

async function handleLogin(e) {
  e.preventDefault();
  const errBox = document.getElementById("loginError");
  errBox.classList.add("hidden");
  try {
    const data = await apiFetch("/auth/login", {
      method: "POST",
      body: JSON.stringify({
        usuario: document.getElementById("loginUsuario").value.trim(),
        password: document.getElementById("loginPassword").value
      })
    });
    state.token = data.token;
    state.user = data;
    localStorage.setItem("rp_token", data.token);
    localStorage.setItem("rp_user", JSON.stringify(data));
    initApp();
  } catch (err) {
    errBox.textContent = err.message;
    errBox.classList.remove("hidden");
  }
}

function logout() {
  localStorage.clear();
  state.token = null;
  state.user = null;
  state.expertTabs = [];
  document.getElementById("appShell").classList.add("hidden");
  document.getElementById("loginView").classList.remove("hidden");
}

async function initApp() {
  document.getElementById("loginView").classList.add("hidden");
  document.getElementById("appShell").classList.remove("hidden");
  document.getElementById("userNombre").textContent = state.user.nombreCompleto;
  document.getElementById("userRolBadge").textContent =
    textoLimpio(state.user.rol) + (state.user.esPrincipal ? " Principal" : "");
  document.getElementById("userRangoBadge").textContent = textoLimpio(state.user.rango);
  document.getElementById("sidebarDist").textContent = state.user.nombreDistribucion;
  state.barrios = await apiFetch("/barrios");
  renderSidebar();
  state.activeView = state.user.rol === "DISTRIBUIDOR" ? "equipo" : "agenda";
  renderActiveView();
}

function renderSidebar() {
  const nav = document.getElementById("sidebarNav");
  const isDist = state.user.rol === "DISTRIBUIDOR";
  const items = isDist
    ? [
        { id: "equipo", label: "Mis Expertos y Horarios" },
        { id: "rechazos", label: "Rechazos y Reasignación" },
        { id: "ascensos", label: state.user.esPrincipal ? "Ascensos y Rangos" : "Registrar Experto" }
      ]
    : [{ id: "agenda", label: "Mi Calendario (4 horas)" }];
  nav.innerHTML = items.map(it => `
    <button class="nav-item ${state.activeView === it.id ? "active" : ""}" onclick="switchView('${it.id}')">${it.label}</button>
  `).join("");
}

function switchView(viewId) {
  state.activeView = viewId;
  renderSidebar();
  renderActiveView();
}

async function renderActiveView() {
  const container = document.getElementById("mainContainer");
  if (state.activeView === "agenda") {
    document.getElementById("viewTitle").textContent = "Mi Calendario de Demostraciones";
    document.getElementById("viewSubtitle").textContent = "Bloques de 4 horas • Acepta, rechaza o registra el cierre de tus citas";
    await renderCalendarioExperto(container, state.user.idUsuario, state.user.nombreCompleto, true);
  } else if (state.activeView === "equipo") {
    document.getElementById("viewTitle").textContent = "Equipo de Expertos y Horarios";
    document.getElementById("viewSubtitle").textContent = "Haz clic en cualquier experto para abrir su horario en una pestaña";
    await renderVistaEquipo(container);
  } else if (state.activeView === "rechazos") {
    document.getElementById("viewTitle").textContent = "Monitor de Rechazos y Reasignación";
    document.getElementById("viewSubtitle").textContent = "Trazabilidad de citas migradas por cercanía en mapa";
    await renderVistaRechazos(container);
  } else if (state.activeView === "ascensos") {
    document.getElementById("viewTitle").textContent = state.user.esPrincipal ? "Gestión de Equipo, Rangos y Ascensos" : "Registrar Nuevo Experto";
    document.getElementById("viewSubtitle").textContent = state.user.esPrincipal
      ? "Asigna direcciones reales en mapa y gestiona ascensos de carrera"
      : "Los expertos que registres quedarán asignados a tu nombre";
    await renderVistaAscensos(container);
  }
}

// ---- CALENDARIO ----
async function renderCalendarioExperto(container, idExperto, nombreExperto, esPropio) {
  const days = getWeekDates(state.weekOffset);
  const inicio = formatDateISO(days[0]);
  const fin = formatDateISO(days[6]);
  const endpoint = esPropio ? `/citas/agenda?inicio=${inicio}&fin=${fin}` : `/citas/experto/${idExperto}/agenda?inicio=${inicio}&fin=${fin}`;
  const citas = await apiFetch(endpoint);
  const nombresDias = ["Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom"];

  let tabsHtml = "";
  if (!esPropio && state.expertTabs.length > 0) {
    tabsHtml = `
      <div class="tabs-bar">
        <div class="tab-chip" onclick="switchView('equipo')">Volver a la lista</div>
        ${state.expertTabs.map(t => `
          <div class="tab-chip ${t.idUsuario === idExperto ? "active" : ""}" onclick="abrirTabExperto(${t.idUsuario}, '${t.nombreCompleto}')">
            <span>${t.nombreCompleto}</span>
            <span class="tab-close" onclick="event.stopPropagation(); cerrarTabExperto(${t.idUsuario})">&times;</span>
          </div>
        `).join("")}
      </div>
    `;
  }

  container.innerHTML = `
    ${tabsHtml}
    <div class="kpi-row">
      <div class="kpi-card"><div class="kpi-label">Experto</div><div class="kpi-value" style="font-size:18px">${nombreExperto}</div></div>
      <div class="kpi-card"><div class="kpi-label">Citas de la semana</div><div class="kpi-value">${citas.length}</div></div>
      <div class="kpi-card"><div class="kpi-label">Aceptadas</div><div class="kpi-value">${citas.filter(c => c.estadoCita === "ACEPTADA").length}</div></div>
      <div class="kpi-card"><div class="kpi-label">Realizadas</div><div class="kpi-value">${citas.filter(c => c.estadoCita === "REALIZADA").length}</div></div>
    </div>
    <div class="card">
      <div class="calendar-toolbar">
        <div>
          <button class="btn-outline" onclick="cambiarSemana(-1, ${idExperto}, '${nombreExperto}', ${esPropio})">Semana anterior</button>
          <button class="btn-outline" onclick="cambiarSemana(0, ${idExperto}, '${nombreExperto}', ${esPropio})">Hoy</button>
          <button class="btn-outline" onclick="cambiarSemana(1, ${idExperto}, '${nombreExperto}', ${esPropio})">Semana siguiente</button>
        </div>
        <span class="muted"><strong>${inicio}</strong> al <strong>${fin}</strong> (Bloques de 4 horas)</span>
      </div>
      <div class="calendar-grid">
        ${days.map((d, idx) => {
          const iso = formatDateISO(d);
          const citasDia = citas.filter(c => c.fechaCita === iso);
          return `
            <div class="day-col">
              <div class="day-header">${nombresDias[idx]}<span>${iso}</span></div>
              <div class="day-body">
                ${citasDia.length === 0 ? `<div class="muted" style="text-align:center;margin-top:20px;font-size:12px;">Libre</div>` : ""}
                ${citasDia.map(c => `
                  <div class="cita-block estado-${c.estadoCita}" onclick='openDetalleCita(${JSON.stringify(c)})'>
                    <div class="cita-time">${c.horaCita.slice(0,5)} (${c.duracionEstimadaHoras}h)</div>
                    <div><strong>${c.datosCliente.nombreCliente}</strong></div>
                    <div class="muted">${c.datosCliente.barrio.nombreBarrio}</div>
                    <div style="margin-top:5px;"><span class="badge badge-blue">${textoLimpio(c.estadoCita)}</span></div>
                  </div>
                `).join("")}
              </div>
            </div>
          `;
        }).join("")}
      </div>
    </div>
  `;
}

window.cambiarSemana = async (delta, idExp, nombre, esPropio) => {
  state.weekOffset = delta === 0 ? 0 : state.weekOffset + delta;
  await renderCalendarioExperto(document.getElementById("mainContainer"), idExp, nombre, esPropio);
};

// ---- LISTA DE EXPERTOS ----
async function renderVistaEquipo(container) {
  state.equipo = await apiFetch("/usuarios/mi-equipo");
  const expertos = state.equipo.filter(u => u.rol === "EXPERTO");

  container.innerHTML = `
    ${state.expertTabs.length > 0 ? `
      <div class="tabs-bar">
        <div class="tab-chip active">Lista de Expertos</div>
        ${state.expertTabs.map(t => `
          <div class="tab-chip" onclick="abrirTabExperto(${t.idUsuario}, '${t.nombreCompleto}')">
            <span>${t.nombreCompleto}</span>
            <span class="tab-close" onclick="event.stopPropagation(); cerrarTabExperto(${t.idUsuario})">&times;</span>
          </div>
        `).join("")}
      </div>
    ` : ""}
    <div class="kpi-row">
      <div class="kpi-card"><div class="kpi-label">Expertos a Cargo</div><div class="kpi-value">${expertos.length}</div></div>
      <div class="kpi-card"><div class="kpi-label">Activos</div><div class="kpi-value">${expertos.filter(e => e.activo).length}</div></div>
      <div class="kpi-card"><div class="kpi-label">Pestañas Abiertas</div><div class="kpi-value">${state.expertTabs.length}</div></div>
    </div>
    <div class="card">
      <div class="card-header">
        <div class="card-title">Directorio de Expertos</div>
        <button class="btn-outline" onclick="switchView('ascensos')">+ Nuevo Experto</button>
      </div>
      <div class="table-wrap">
        <table>
          <thead><tr><th>Nombre</th><th>Usuario</th><th>Nivel</th><th>Dirección Base</th><th>Acciones</th></tr></thead>
          <tbody>
            ${expertos.map(e => {
              const dir = e.direccionBase || e.barrioBase?.nombreBarrio || "-";
              const copyStr = dir;
              return `
                <tr>
                  <td><strong>${e.nombreCompleto}</strong></td>
                  <td>${e.username}</td>
                  <td><span class="badge badge-gold">${textoLimpio(e.rango)}</span></td>
                  <td>${dir}</td>
                  <td style="display:flex;gap:6px;flex-wrap:wrap;">
                    <button class="btn-primary" style="padding:6px 10px;font-size:12px;" onclick="abrirTabExperto(${e.idUsuario}, '${e.nombreCompleto}')">Ver Horario</button>
                    <button class="btn-outline" style="padding:6px 10px;font-size:12px;" onclick='copiarTexto(${JSON.stringify(copyStr)}, this)'>Copiar ubicación</button>
                    <button class="btn-gold" style="padding:6px 10px;font-size:12px;" onclick="openCambiarPasswordModal(${e.idUsuario}, '${e.nombreCompleto}')">Cambiar clave</button>
                    <button class="btn-danger" style="padding:6px 10px;font-size:12px;" onclick="eliminarIntegrante(${e.idUsuario}, '${e.nombreCompleto}')">Eliminar</button>
                  </td>
                </tr>
              `;
            }).join("")}
          </tbody>
        </table>
      </div>
    </div>
  `;
}

window.abrirTabExperto = async (idUsuario, nombreCompleto) => {
  if (!state.expertTabs.some(t => t.idUsuario === idUsuario)) {
    state.expertTabs.push({ idUsuario, nombreCompleto });
  }
  state.weekOffset = 0;
  document.getElementById("viewTitle").textContent = `Horario de ${nombreCompleto}`;
  document.getElementById("viewSubtitle").textContent = "Pestaña de horario del experto • Bloques de 4 horas";
  await renderCalendarioExperto(document.getElementById("mainContainer"), idUsuario, nombreCompleto, false);
};

window.cerrarTabExperto = async (idUsuario) => {
  state.expertTabs = state.expertTabs.filter(t => t.idUsuario !== idUsuario);
  await renderVistaEquipo(document.getElementById("mainContainer"));
};

// ---- RECHAZOS ----
async function renderVistaRechazos(container) {
  const [pendientes, historial] = await Promise.all([
    apiFetch("/citas/rechazadas"),
    apiFetch("/citas/rechazos-historial")
  ]);
  container.innerHTML = `
    <div class="card">
      <div class="card-header"><div class="card-title">Citas Pendientes de Reasignación Manual (${pendientes.length})</div></div>
      ${pendientes.length === 0 ? `<p class="muted">Todas las citas rechazadas han sido reasignadas automáticamente por proximidad.</p>` : `
        <div class="table-wrap"><table><thead><tr><th>Orden</th><th>Cliente</th><th>Barrio</th><th>Fecha y Hora</th></tr></thead>
          <tbody>${pendientes.map(c => `<tr><td>#${c.numeroOrden}</td><td>${c.datosCliente.nombreCliente}</td><td>${c.datosCliente.barrio.nombreBarrio}</td><td>${c.fechaCita} ${c.horaCita.slice(0,5)}</td></tr>`).join("")}</tbody>
        </table></div>`}
    </div>
    <div class="card">
      <div class="card-header"><div class="card-title">Historial de Rechazos</div></div>
      <div class="table-wrap"><table><thead><tr><th>Orden</th><th>Experto</th><th>Motivo</th><th>Detalle</th><th>Fecha y Hora</th></tr></thead>
        <tbody>${historial.length === 0 ? `<tr><td colspan="5" class="muted">Sin rechazos registrados.</td></tr>` :
          historial.map(r => `<tr><td>#${r.ordenCita.numeroOrden}</td><td>${r.experto.nombreCompleto}</td><td><span class="badge badge-warn">${textoLimpio(r.motivo)}</span></td><td>${r.detalleOtroMotivo || "-"}</td><td>${r.fechaHoraRechazo.replace("T", " ").slice(0,16)}</td></tr>`).join("")}</tbody>
      </table></div>
    </div>
  `;
}

// ---- ASCENSOS Y CREACIÓN DE USUARIOS (UN SOLO SELECTOR LIMPIO) ----
async function renderVistaAscensos(container) {
  const equipo = await apiFetch("/usuarios/mi-equipo");
  const esPrincipal = state.user.esPrincipal;
  const opcionesCreacion = esPrincipal ? NIVELES_CARRERA : [NIVELES_CARRERA[0]];

  container.innerHTML = `
    <div class="card">
      <div class="card-header"><div class="card-title">Registrar Nuevo Integrante</div></div>
      <form id="crearUsuarioForm" class="form-grid">
        <div class="field"><label>Nombre Completo</label><input id="uNombre" required placeholder="Ej. Manuel Pérez" /></div>
        <div class="field"><label>Usuario de Acceso</label><input id="uUser" required placeholder="Ej. manuel.perez" /></div>
        <div class="field"><label>Correo Electrónico</label><input id="uCorreo" type="email" required placeholder="manuel@royalprestige.com" /></div>
        <div class="field"><label>Celular</label><input id="uCelular" required placeholder="3001234567" /></div>
        <div class="field"><label>Contraseña</label><input id="uPass" type="password" required value="1234" /></div>
        <div class="field">
          <label>Nivel en la Compañía</label>
          <select id="uNivel">
            ${opcionesCreacion.map(n => `<option value="${n.key}">${n.label}</option>`).join("")}
          </select>
        </div>
        ${renderOsmPickerHtml("uOsm", "Dirección Nativa / Base del Emprendedor")}
        <div class="field full">
          <button type="submit" class="btn-primary">Crear Usuario y Asignar a mi Equipo</button>
        </div>
      </form>
    </div>

    ${esPrincipal ? `
      <div class="card">
        <div class="card-header"><div class="card-title">Panel de Ascensos y Rangos (Distribuidor Principal)</div></div>
        <div class="table-wrap">
          <table>
            <thead><tr><th>Integrante</th><th>Nivel Actual</th><th>Responsable</th><th>Ascender o Cambiar Rango</th></tr></thead>
            <tbody>
              ${equipo.filter(u => !u.esPrincipal).map(u => {
                const currentKey = `${u.rol}|${u.rango}`;
                return `
                  <tr>
                    <td><strong>${u.nombreCompleto}</strong> (${u.username})</td>
                    <td><span class="badge ${u.rol === "DISTRIBUIDOR" ? "badge-gold" : "badge-blue"}">${textoLimpio(u.rango)}</span></td>
                    <td>${u.nombreJefe || "Principal"}</td>
                    <td>
                      <div style="display:flex;gap:8px;align-items:center;">
                        <select id="nivel-${u.idUsuario}" style="padding:7px 10px;border-radius:8px;border:1px solid var(--border);">
                          ${NIVELES_CARRERA.map(n => `<option value="${n.key}" ${n.key === currentKey ? "selected" : ""}>${n.label}</option>`).join("")}
                        </select>
                        <button class="btn-gold" style="padding:7px 14px;font-size:12px;" onclick="guardarAscenso(${u.idUsuario})">Aplicar</button>
                        <button class="btn-outline" style="padding:7px 10px;font-size:12px;" onclick="openCambiarPasswordModal(${u.idUsuario}, '${u.nombreCompleto}')">Clave</button>
                        <button class="btn-danger" style="padding:7px 10px;font-size:12px;" onclick="eliminarIntegrante(${u.idUsuario}, '${u.nombreCompleto}')">Eliminar</button>
                      </div>
                    </td>
                  </tr>
                `;
              }).join("")}
            </tbody>
          </table>
        </div>
      </div>
    ` : ""}
  `;

  initOsmPicker("uOsm");

  document.getElementById("crearUsuarioForm").addEventListener("submit", async (e) => {
    e.preventDefault();
    await asegurarGeocodificacion("uOsm");
    const [rol, rango] = document.getElementById("uNivel").value.split("|");
    try {
      await apiFetch("/usuarios", {
        method: "POST",
        body: JSON.stringify({
          nombreCompleto: document.getElementById("uNombre").value,
          username: document.getElementById("uUser").value,
          correo: document.getElementById("uCorreo").value,
          celular: document.getElementById("uCelular").value,
          password: document.getElementById("uPass").value,
          rol,
          rango,
          direccionBase: document.getElementById("uOsmDir").value,
          nombreBarrio: document.getElementById("uOsmBarrio").value,
          ciudad: document.getElementById("uOsmCiudad").value,
          latitud: Number(document.getElementById("uOsmLat").value),
          longitud: Number(document.getElementById("uOsmLon").value)
        })
      });
      alert("Usuario creado y ubicado en el mapa exitosamente.");
      renderVistaAscensos(container);
    } catch (err) {
      alert(err.message);
    }
  });
}

window.guardarAscenso = async (idUsuario) => {
  const [nuevoRol, nuevoRango] = document.getElementById(`nivel-${idUsuario}`).value.split("|");
  try {
    await apiFetch(`/usuarios/${idUsuario}/ascenso`, {
      method: "PUT",
      body: JSON.stringify({ nuevoRol, nuevoRango })
    });
    alert("Nivel actualizado correctamente.");
    renderVistaAscensos(document.getElementById("mainContainer"));
  } catch (err) {
    alert(err.message);
  }
};

// ---- NUEVA CITA CON MISMO SELECTOR OPENSTREETMAP ----
function openNuevaCitaModal() {
  const hoy = formatDateISO(new Date());
  openModal("Agendar Demostración (Bloque de 4 horas)", `
    <form id="formNuevaCita" class="form-grid">
      <div class="field"><label>Fecha</label><input type="date" id="cFecha" value="${hoy}" required /></div>
      <div class="field"><label>Hora de inicio</label><input type="time" id="cHora" value="14:00" required /></div>
      <div class="field">
        <label>Tipo de Demostración</label>
        <select id="cTipo">
          <option value="PERSONAL">Personal</option>
          <option value="COMPARTIDA">Compartida</option>
          <option value="ENTRENAMIENTO">Entrenamiento</option>
        </select>
      </div>
      <div class="field"><label>Nombre del Prospecto</label><input id="cNombre" required placeholder="Familia González" /></div>
      <div class="field full"><label>Celular del Prospecto</label><input id="cCelular" required placeholder="3101234567" /></div>
      ${renderOsmPickerHtml("cOsm", "Dirección del Prospecto en Mapa")}
      <div class="field full"><label>Observaciones del perfil</label><textarea id="cObs" rows="2"></textarea></div>
      <div id="citaAlert" class="field full hidden"></div>
      <div class="field full">
        <button type="submit" class="btn-primary">
          ${state.user.rol === "DISTRIBUIDOR" ? "Asignar al Experto más Cercano" : "Guardar en mi Calendario"}
        </button>
      </div>
    </form>
  `);

  initOsmPicker("cOsm");

  document.getElementById("formNuevaCita").addEventListener("submit", async (e) => {
    e.preventDefault();
    await asegurarGeocodificacion("cOsm");
    const alertBox = document.getElementById("citaAlert");
    alertBox.classList.add("hidden");
    try {
      const res = await apiFetch("/citas", {
        method: "POST",
        body: JSON.stringify({
          fechaCita: document.getElementById("cFecha").value,
          horaCita: document.getElementById("cHora").value,
          duracionHoras: 4,
          tipoDemostracion: document.getElementById("cTipo").value,
          nombreCliente: document.getElementById("cNombre").value,
          celularCliente: document.getElementById("cCelular").value,
          direccionCliente: document.getElementById("cOsmDir").value,
          nombreBarrioCliente: document.getElementById("cOsmBarrio").value,
          ciudadCliente: document.getElementById("cOsmCiudad").value,
          latitudCliente: Number(document.getElementById("cOsmLat").value),
          longitudCliente: Number(document.getElementById("cOsmLon").value),
          observacionesPerfilCliente: document.getElementById("cObs").value
        })
      });
      closeModal();
      alert(`Cita #${res.numeroOrden} agendada. Experto asignado: ${res.expertoAsignado?.nombreCompleto || "Tú"}`);
      renderActiveView();
    } catch (err) {
      alertBox.className = "field full alert-error";
      alertBox.innerHTML = err.message + (err.data?.horaSugerida
        ? ` <button type="button" class="btn-gold" style="margin-left:8px;padding:4px 10px;font-size:12px;" onclick="document.getElementById('cHora').value='${err.data.horaSugerida}'">Usar ${err.data.horaSugerida}</button>`
        : "");
      alertBox.classList.remove("hidden");
    }
  });
}

// ---- DETALLE DE CITA CON TEXTOS LIMPIOS Y COPIAR UBICACIÓN ----
window.openDetalleCita = (cita) => {
  const esExperto = state.user.rol === "EXPERTO";
  const km = cita.distanciaAsignacionMetros ? (cita.distanciaAsignacionMetros / 1000).toFixed(1) + " km" : "No aplica";
  const lat = cita.datosCliente.latitud || cita.datosCliente.barrio?.latitud;
  const lon = cita.datosCliente.longitud || cita.datosCliente.barrio?.longitud;
  const esDefault = !lat || !lon || (Math.abs(lat - 4.6533) < 0.0001 && Math.abs(lon - (-74.0836)) < 0.0001);
  const osmUrl = esDefault
    ? `https://www.openstreetmap.org/search?query=${encodeURIComponent(cita.datosCliente.direccion + ", " + (cita.datosCliente.barrio?.ciudad || "Bogotá"))}`
    : `https://www.openstreetmap.org/?mlat=${lat}&mlon=${lon}#map=17/${lat}/${lon}`;
  const copyStr = cita.datosCliente.direccion;

  openModal(`Orden #${cita.numeroOrden} — ${cita.datosCliente.nombreCliente}`, `
    <div class="form-stack">
      <div class="alert-info">
        <strong>Estado:</strong> ${textoLimpio(cita.estadoCita)} &nbsp;|&nbsp;
        <strong>Fecha:</strong> ${cita.fechaCita} ${cita.horaCita.slice(0,5)} (${cita.duracionEstimadaHoras} horas)
      </div>
      <p><strong>Tipo:</strong> ${textoLimpio(cita.tipoDemostracion)}</p>
      <p><strong>Dirección:</strong> ${cita.datosCliente.direccion} — ${cita.datosCliente.barrio.nombreBarrio}</p>
      <p><strong>Celular:</strong> ${cita.datosCliente.celular} &nbsp;|&nbsp; <strong>Distancia estimada:</strong> ${km}</p>
      <p><strong>Experto asignado:</strong> ${cita.expertoAsignado?.nombreCompleto || "Pendiente"}</p>
      <p><strong>Observaciones:</strong> ${cita.observacionesPerfilCliente || "Ninguna"}</p>

      <div style="display:flex;gap:8px;flex-wrap:wrap;">
        <button class="btn-outline" onclick='copiarTexto(${JSON.stringify(copyStr)}, this)'>Copiar ubicación</button>
        <a class="btn-outline" style="text-decoration:none;" href="${osmUrl}" target="_blank">Abrir en mapa</a>
      </div>

      <div style="display:flex;gap:10px;flex-wrap:wrap;margin-top:8px;">
        ${esExperto && cita.estadoCita === "ASIGNADA" ? `
          <button class="btn-success" onclick="aceptarCita(${cita.numeroOrden})">Aceptar Demostración</button>
          <button class="btn-danger" onclick="openRechazarCita(${cita.numeroOrden})">Rechazar y Reasignar</button>
        ` : ""}
        ${(cita.estadoCita === "ASIGNADA" || cita.estadoCita === "ACEPTADA") ? `
          <button class="btn-gold" onclick="openCierreCita(${cita.numeroOrden})">Registrar Cierre y Firma</button>
          <button class="btn-outline" onclick="cancelarCita(${cita.numeroOrden})">Anular Cita</button>
        ` : ""}
      </div>
    </div>
  `);
};

window.aceptarCita = async (numeroOrden) => {
  await apiFetch(`/citas/${numeroOrden}/aceptar`, { method: "PUT" });
  closeModal();
  renderActiveView();
};

window.cancelarCita = async (numeroOrden) => {
  if (!confirm("¿Seguro que deseas cancelar esta cita?")) return;
  await apiFetch(`/citas/${numeroOrden}/cancelar`, { method: "PUT" });
  closeModal();
  renderActiveView();
};

window.openRechazarCita = (numeroOrden) => {
  openModal(`Rechazar Orden #${numeroOrden}`, `
    <form id="formRechazo" class="form-stack">
      <p class="muted">Al rechazar, el sistema migrará automáticamente la cita al siguiente experto disponible más cercano.</p>
      <div class="field">
        <label>Motivo</label>
        <select id="rMotivo">
          <option value="UBICACION_LEJANA">Ubicación lejana</option>
          <option value="MOTIVOS_PERSONALES">Motivos personales</option>
          <option value="OTRA">Otro motivo</option>
        </select>
      </div>
      <div class="field"><label>Detalle adicional</label><input id="rDetalle" placeholder="Opcional" /></div>
      <button type="submit" class="btn-danger">Confirmar Rechazo y Reasignar</button>
    </form>
  `);
  document.getElementById("formRechazo").addEventListener("submit", async (e) => {
    e.preventDefault();
    const res = await apiFetch(`/citas/${numeroOrden}/rechazar`, {
      method: "POST",
      body: JSON.stringify({
        motivo: document.getElementById("rMotivo").value,
        detalleOtroMotivo: document.getElementById("rDetalle").value
      })
    });
    closeModal();
    alert(res.expertoAsignado
      ? `Cita migrada automáticamente a: ${res.expertoAsignado.nombreCompleto}`
      : "No hubo más expertos disponibles; pasó a gestión manual del distribuidor.");
    renderActiveView();
  });
};

window.openCierreCita = (numeroOrden) => {
  openModal(`Formato de Cierre — Orden #${numeroOrden}`, `
    <form id="formCierre" class="form-stack">
      <div class="field">
        <label>Código de Resultado</label>
        <select id="ciResultado">
          <option value="COD_72">Código 72</option>
          <option value="COD_47">Código 47</option>
          <option value="NP">No presentó (NP)</option>
          <option value="PC">Por confirmar (PC)</option>
          <option value="PD">Pendiente (PD)</option>
          <option value="CC">Cerrada con compra (CC)</option>
        </select>
      </div>
      <div class="field"><label>Referido obtenido</label><input id="ciReferido" placeholder="Nombre del referido" /></div>
      <div class="field"><label>Auxilio ($)</label><input type="number" id="ciAuxilio" placeholder="0" /></div>
      <label><input type="checkbox" id="ciAbrepuertas" /> ¿Hubo abrepuertas?</label>
      <div class="field">
        <label>Firma del Cliente</label>
        <canvas id="sigCanvas" class="sig-pad" width="580" height="150"></canvas>
        <button type="button" class="btn-outline" style="align-self:flex-end;margin-top:4px;" onclick="limpiarFirma()">Limpiar Firma</button>
      </div>
      <button type="submit" class="btn-primary">Finalizar y Marcar Realizada</button>
    </form>
  `);
  initSignaturePad();
  document.getElementById("formCierre").addEventListener("submit", async (e) => {
    e.preventDefault();
    const canvas = document.getElementById("sigCanvas");
    await apiFetch(`/citas/${numeroOrden}/cierre`, {
      method: "POST",
      body: JSON.stringify({
        codigoResultado: document.getElementById("ciResultado").value,
        abrepuertas: document.getElementById("ciAbrepuertas").checked,
        firmaCliente: true,
        firmaImagenBase64: canvas.toDataURL(),
        auxilio: document.getElementById("ciAuxilio").value ? Number(document.getElementById("ciAuxilio").value) : null,
        referido: document.getElementById("ciReferido").value
      })
    });
    closeModal();
    renderActiveView();
  });
};

function initSignaturePad() {
  const canvas = document.getElementById("sigCanvas");
  const ctx = canvas.getContext("2d");
  let drawing = false;
  ctx.lineWidth = 2.5;
  ctx.strokeStyle = "#0D1B2A";
  canvas.onmousedown = (e) => { drawing = true; ctx.beginPath(); ctx.moveTo(e.offsetX, e.offsetY); };
  canvas.onmousemove = (e) => { if (drawing) { ctx.lineTo(e.offsetX, e.offsetY); ctx.stroke(); } };
  canvas.onmouseup = () => drawing = false;
}
window.limpiarFirma = () => {
  const c = document.getElementById("sigCanvas");
  c.getContext("2d").clearRect(0, 0, c.width, c.height);
};

function openModal(title, html) {
  document.getElementById("modalTitle").textContent = title;
  document.getElementById("modalBody").innerHTML = html;
  document.getElementById("modalOverlay").classList.remove("hidden");
}
function closeModal() {
  document.getElementById("modalOverlay").classList.add("hidden");
}


window.openCambiarPasswordModal = (idUsuario, nombreCompleto) => {
  openModal(`Cambiar contraseña — ${nombreCompleto}`, `
    <form id="formCambiarPass" class="form-stack">
      <p class="muted">Asigna una nueva contraseña para <strong>${nombreCompleto}</strong> (mínimo 4 caracteres).</p>
      <div class="field">
        <label>Nueva contraseña</label>
        <input type="password" id="newPass1" minlength="4" required placeholder="Escribe la nueva contraseña" />
      </div>
      <div class="field">
        <label>Confirmar nueva contraseña</label>
        <input type="password" id="newPass2" minlength="4" required placeholder="Repite la nueva contraseña" />
      </div>
      <div id="passError" class="alert-error hidden"></div>
      <button type="submit" class="btn-primary">Guardar nueva contraseña</button>
    </form>
  `);
  document.getElementById("formCambiarPass").addEventListener("submit", async (e) => {
    e.preventDefault();
    const p1 = document.getElementById("newPass1").value;
    const p2 = document.getElementById("newPass2").value;
    const err = document.getElementById("passError");
    err.classList.add("hidden");
    if (p1 !== p2) {
      err.textContent = "Las contraseñas no coinciden.";
      err.classList.remove("hidden");
      return;
    }
    try {
      await apiFetch(`/usuarios/${idUsuario}/password`, {
        method: "PUT",
        body: JSON.stringify({ nuevaPassword: p1 })
      });
      closeModal();
      alert(`Contraseña de ${nombreCompleto} actualizada correctamente.`);
    } catch (ex) {
      err.textContent = ex.message;
      err.classList.remove("hidden");
    }
  });
};

window.eliminarIntegrante = async (idUsuario, nombreCompleto) => {
  if (!confirm(`¿Seguro que deseas eliminar a ${nombreCompleto} de tu equipo? Sus citas futuras pendientes pasarán a reasignación.`)) {
    return;
  }
  try {
    await apiFetch(`/usuarios/${idUsuario}`, { method: "DELETE" });
    state.expertTabs = state.expertTabs.filter(t => t.idUsuario !== idUsuario);
    alert(`${nombreCompleto} fue eliminado del equipo activo.`);
    renderActiveView();
  } catch (err) {
    alert(err.message);
  }
};
