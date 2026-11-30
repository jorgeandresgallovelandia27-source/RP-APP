const API = "/api";
let state = {
  token: localStorage.getItem("rp_token"),
  user: JSON.parse(localStorage.getItem("rp_user") || "null"),
  barrios: [],
  equipo: [],
  expertTabs: [], // Pestañas de horarios de expertos abiertas por el distribuidor
  activeView: "agenda",
  weekOffset: 0
};

const RANGOS_EXPERTO = ["EXPERTO_INICIAL", "EXPERTO_SENIOR"];
const RANGOS_DISTRIBUIDOR = [
  "DISTRIBUIDOR_JUNIOR", "DISTRIBUIDOR_NIVEL_3", "DISTRIBUIDOR_NIVEL_2",
  "DISTRIBUIDOR_NIVEL_1", "BLUE_NETWORK", "ROYAL_NETWORK",
  "PREMIER_NETWORK_LEADER_DT", "MASTER_NETWORK_LEADER", "ELITE_NETWORK_LEADER"
];

// ---- UTILIDADES HTTP ----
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

function formatDateISO(d) {
  return d.toISOString().split("T")[0];
}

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

// ---- INICIALIZACIÓN Y LOGIN ----
document.addEventListener("DOMContentLoaded", () => {
  document.getElementById("loginForm").addEventListener("submit", handleLogin);
  document.getElementById("btnLogout").addEventListener("click", logout);
  document.getElementById("modalClose").addEventListener("click", closeModal);
  document.getElementById("btnNuevaCitaGlobal").addEventListener("click", openNuevaCitaModal);

  if (state.token && state.user) {
    initApp();
  }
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
  document.getElementById("userRolBadge").textContent = state.user.rol + (state.user.esPrincipal ? " PRINCIPAL" : "");
  document.getElementById("userRangoBadge").textContent = state.user.rango;
  document.getElementById("sidebarDist").textContent = state.user.nombreDistribucion;

  state.barrios = await apiFetch("/barrios");
  renderSidebar();

  if (state.user.rol === "DISTRIBUIDOR") {
    state.activeView = "equipo";
  } else {
    state.activeView = "agenda";
  }
  renderActiveView();
}

function renderSidebar() {
  const nav = document.getElementById("sidebarNav");
  const isDist = state.user.rol === "DISTRIBUIDOR";
  const items = isDist
    ? [
        { id: "equipo", label: "👥 Mis Expertos y Horarios" },
        { id: "rechazos", label: "🔄 Rechazos y Reasignación" },
        { id: "ascensos", label: state.user.esPrincipal ? "⭐ Ascensos y Rangos" : "➕ Registrar Experto" }
      ]
    : [
        { id: "agenda", label: "📅 Mi Calendario (4h)" }
      ];

  nav.innerHTML = items.map(it => `
    <button class="nav-item ${state.activeView === it.id ? "active" : ""}" onclick="switchView('${it.id}')">
      ${it.label}
    </button>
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
    document.getElementById("viewSubtitle").textContent = "Trazabilidad de citas migradas por proximidad OpenStreetMap";
    await renderVistaRechazos(container);
  } else if (state.activeView === "ascensos") {
    document.getElementById("viewTitle").textContent = state.user.esPrincipal ? "Gestión de Equipo, Rangos y Ascensos" : "Registrar Nuevo Experto";
    document.getElementById("viewSubtitle").textContent = state.user.esPrincipal
      ? "Como Distribuidor Principal puedes ascender expertos a distribuidores y modificar rangos"
      : "Los expertos que registres quedarán asignados a tu nombre";
    await renderVistaAscensos(container);
  }
}

// ---- VISTA CALENDARIO (EXPERTO O PESTAÑA) ----
async function renderCalendarioExperto(container, idExperto, nombreExperto, esPropio) {
  const days = getWeekDates(state.weekOffset);
  const inicio = formatDateISO(days[0]);
  const fin = formatDateISO(days[6]);
  const endpoint = esPropio ? `/citas/agenda?inicio=${inicio}&fin=${fin}` : `/citas/experto/${idExperto}/agenda?inicio=${inicio}&fin=${fin}`;
  const citas = await apiFetch(endpoint);

  const nombresDias = ["Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom"];
  const total = citas.length;
  const aceptadas = citas.filter(c => c.estadoCita === "ACEPTADA").length;
  const realizadas = citas.filter(c => c.estadoCita === "REALIZADA").length;

  let tabsHtml = "";
  if (!esPropio && state.expertTabs.length > 0) {
    tabsHtml = `
      <div class="tabs-bar">
        <div class="tab-chip" onclick="switchView('equipo')">← Volver a la lista</div>
        ${state.expertTabs.map(t => `
          <div class="tab-chip ${t.idUsuario === idExperto ? "active" : ""}" onclick="abrirTabExperto(${t.idUsuario}, '${t.nombreCompleto}')">
            <span>📅 ${t.nombreCompleto}</span>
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
      <div class="kpi-card"><div class="kpi-label">Citas de la semana</div><div class="kpi-value">${total}</div></div>
      <div class="kpi-card"><div class="kpi-label">Aceptadas</div><div class="kpi-value">${aceptadas}</div></div>
      <div class="kpi-card"><div class="kpi-label">Realizadas</div><div class="kpi-value">${realizadas}</div></div>
    </div>
    <div class="card">
      <div class="calendar-toolbar">
        <div>
          <button class="btn-outline" onclick="cambiarSemana(-1, ${idExperto}, '${nombreExperto}', ${esPropio})">◀ Semana anterior</button>
          <button class="btn-outline" onclick="cambiarSemana(0, ${idExperto}, '${nombreExperto}', ${esPropio})">Hoy</button>
          <button class="btn-outline" onclick="cambiarSemana(1, ${idExperto}, '${nombreExperto}', ${esPropio})">Semana siguiente ▶</button>
        </div>
        <span class="muted"><strong>${inicio}</strong> al <strong>${fin}</strong> (Bloques de 4h)</span>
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
                    <div style="margin-top:5px;"><span class="badge badge-blue">${c.estadoCita}</span></div>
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

// ---- VISTA DISTRIBUIDOR: LISTA DE EXPERTOS Y PESTAÑAS DE HORARIOS ----
async function renderVistaEquipo(container) {
  state.equipo = await apiFetch("/usuarios/mi-equipo");
  const expertos = state.equipo.filter(u => u.rol === "EXPERTO");

  container.innerHTML = `
    ${state.expertTabs.length > 0 ? `
      <div class="tabs-bar">
        <div class="tab-chip active">📋 Lista de Expertos</div>
        ${state.expertTabs.map(t => `
          <div class="tab-chip" onclick="abrirTabExperto(${t.idUsuario}, '${t.nombreCompleto}')">
            <span>📅 ${t.nombreCompleto}</span>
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
        <div class="card-title">Directorio de Expertos (Haz clic para abrir su horario)</div>
        <button class="btn-outline" onclick="switchView('ascensos')">+ Nuevo Experto</button>
      </div>
      <div class="table-wrap">
        <table>
          <thead>
            <tr>
              <th>Nombre</th>
              <th>Usuario</th>
              <th>Código</th>
              <th>Rango</th>
              <th>Barrio Base</th>
              <th>Distribuidor Jefe</th>
              <th>Acción</th>
            </tr>
          </thead>
          <tbody>
            ${expertos.map(e => `
              <tr>
                <td><strong>${e.nombreCompleto}</strong></td>
                <td>${e.username}</td>
                <td>${e.codigoUsuario}</td>
                <td><span class="badge badge-gold">${e.rango}</span></td>
                <td>${e.barrioBase ? e.barrioBase.nombreBarrio : "-"}</td>
                <td>${e.nombreJefe || "Principal"}</td>
                <td>
                  <button class="btn-primary" style="padding:6px 12px;font-size:12px;"
                    onclick="abrirTabExperto(${e.idUsuario}, '${e.nombreCompleto}')">
                    Ver Horario
                  </button>
                </td>
              </tr>
            `).join("")}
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

// ---- VISTA RECHAZOS Y REASIGNACIÓN ----
async function renderVistaRechazos(container) {
  const [pendientes, historial] = await Promise.all([
    apiFetch("/citas/rechazadas"),
    apiFetch("/citas/rechazos-historial")
  ]);

  container.innerHTML = `
    <div class="card">
      <div class="card-header"><div class="card-title">Citas Pendientes de Reasignación Manual (${pendientes.length})</div></div>
      ${pendientes.length === 0 ? `<p class="muted">Todas las citas rechazadas han sido reasignadas automáticamente por proximidad.</p>` : `
        <div class="table-wrap">
          <table>
            <thead><tr><th>Orden</th><th>Cliente</th><th>Barrio</th><th>Fecha / Hora</th></tr></thead>
            <tbody>
              ${pendientes.map(c => `<tr><td>#${c.numeroOrden}</td><td>${c.datosCliente.nombreCliente}</td><td>${c.datosCliente.barrio.nombreBarrio}</td><td>${c.fechaCita} ${c.horaCita}</td></tr>`).join("")}
            </tbody>
          </table>
        </div>
      `}
    </div>
    <div class="card">
      <div class="card-header"><div class="card-title">Historial de Rechazos</div></div>
      <div class="table-wrap">
        <table>
          <thead><tr><th>Orden</th><th>Experto que rechazó</th><th>Motivo</th><th>Detalle</th><th>Fecha/Hora</th></tr></thead>
          <tbody>
            ${historial.length === 0 ? `<tr><td colspan="5" class="muted">Sin rechazos registrados.</td></tr>` :
              historial.map(r => `
                <tr>
                  <td>#${r.ordenCita.numeroOrden}</td>
                  <td>${r.experto.nombreCompleto}</td>
                  <td><span class="badge badge-warn">${r.motivo}</span></td>
                  <td>${r.detalleOtroMotivo || "-"}</td>
                  <td>${r.fechaHoraRechazo.replace("T", " ").slice(0,16)}</td>
                </tr>
              `).join("")}
          </tbody>
        </table>
      </div>
    </div>
  `;
}

// ---- VISTA ASCENSOS Y CREACIÓN DE USUARIOS ----
async function renderVistaAscensos(container) {
  const equipo = await apiFetch("/usuarios/mi-equipo");
  const esPrincipal = state.user.esPrincipal;

  container.innerHTML = `
    <div class="card">
      <div class="card-header"><div class="card-title">Registrar Nuevo Integrante</div></div>
      <form id="crearUsuarioForm" class="form-grid">
        <div class="field"><label>Nombre Completo</label><input id="uNombre" required placeholder="Ej. Manuel Pérez" /></div>
        <div class="field"><label>Usuario (Login)</label><input id="uUser" required placeholder="Ej. manuel.perez" /></div>
        <div class="field"><label>Correo</label><input id="uCorreo" type="email" required placeholder="manuel@royalprestige.com" /></div>
        <div class="field"><label>Celular</label><input id="uCelular" required placeholder="3001234567" /></div>
        <div class="field"><label>Contraseña</label><input id="uPass" type="password" required value="1234" /></div>
        <div class="field">
          <label>Barrio Base (para OpenStreetMap)</label>
          <select id="uBarrio">
            ${state.barrios.map(b => `<option value="${b.idBarrio}">${b.nombreBarrio} (${b.localidadOZona})</option>`).join("")}
          </select>
        </div>
        <div class="field">
          <label>Rol Inicial</label>
          <select id="uRol" ${!esPrincipal ? "disabled" : ""}>
            <option value="EXPERTO">EXPERTO</option>
            ${esPrincipal ? `<option value="DISTRIBUIDOR">DISTRIBUIDOR</option>` : ""}
          </select>
        </div>
        <div class="field">
          <label>Rango</label>
          <select id="uRango">
            ${[...RANGOS_EXPERTO, ...(esPrincipal ? RANGOS_DISTRIBUIDOR : [])].map(r => `<option value="${r}">${r}</option>`).join("")}
          </select>
        </div>
        <div class="field full">
          <button type="submit" class="btn-primary">Crear Usuario y Asignar a mi Equipo</button>
        </div>
      </form>
    </div>

    ${esPrincipal ? `
      <div class="card">
        <div class="card-header"><div class="card-title">Panel de Ascensos y Rangos (Solo Distribuidor Principal)</div></div>
        <div class="table-wrap">
          <table>
            <thead><tr><th>Nombre</th><th>Rol Actual</th><th>Rango Actual</th><th>Jefe</th><th>Modificar Rol / Rango</th></tr></thead>
            <tbody>
              ${equipo.filter(u => !u.esPrincipal).map(u => `
                <tr>
                  <td><strong>${u.nombreCompleto}</strong> (${u.username})</td>
                  <td><span class="badge ${u.rol === "DISTRIBUIDOR" ? "badge-gold" : "badge-blue"}">${u.rol}</span></td>
                  <td>${u.rango}</td>
                  <td>${u.nombreJefe || "Principal"}</td>
                  <td>
                    <div style="display:flex;gap:6px;align-items:center;">
                      <select id="rol-${u.idUsuario}" style="padding:5px;border-radius:6px;">
                        <option value="EXPERTO" ${u.rol === "EXPERTO" ? "selected" : ""}>EXPERTO</option>
                        <option value="DISTRIBUIDOR" ${u.rol === "DISTRIBUIDOR" ? "selected" : ""}>DISTRIBUIDOR</option>
                      </select>
                      <select id="rango-${u.idUsuario}" style="padding:5px;border-radius:6px;">
                        ${[...RANGOS_EXPERTO, ...RANGOS_DISTRIBUIDOR].map(r => `<option value="${r}" ${u.rango === r ? "selected" : ""}>${r}</option>`).join("")}
                      </select>
                      <button class="btn-gold" style="padding:6px 10px;font-size:12px;" onclick="guardarAscenso(${u.idUsuario})">Aplicar</button>
                    </div>
                  </td>
                </tr>
              `).join("")}
            </tbody>
          </table>
        </div>
      </div>
    ` : ""}
  `;

  document.getElementById("crearUsuarioForm").addEventListener("submit", async (e) => {
    e.preventDefault();
    try {
      await apiFetch("/usuarios", {
        method: "POST",
        body: JSON.stringify({
          nombreCompleto: document.getElementById("uNombre").value,
          username: document.getElementById("uUser").value,
          correo: document.getElementById("uCorreo").value,
          celular: document.getElementById("uCelular").value,
          password: document.getElementById("uPass").value,
          idBarrioBase: Number(document.getElementById("uBarrio").value),
          rol: document.getElementById("uRol").value,
          rango: document.getElementById("uRango").value
        })
      });
      alert("Usuario creado y asignado a tu equipo exitosamente.");
      renderVistaAscensos(container);
    } catch (err) {
      alert(err.message);
    }
  });
}

window.guardarAscenso = async (idUsuario) => {
  try {
    await apiFetch(`/usuarios/${idUsuario}/ascenso`, {
      method: "PUT",
      body: JSON.stringify({
        nuevoRol: document.getElementById(`rol-${idUsuario}`).value,
        nuevoRango: document.getElementById(`rango-${idUsuario}`).value
      })
    });
    alert("Rol y rango actualizados en la base de datos.");
    renderVistaAscensos(document.getElementById("mainContainer"));
  } catch (err) {
    alert(err.message);
  }
};

// ---- MODAL NUEVA CITA (BLOQUE 4H + OPENSTREETMAP) ----
function openNuevaCitaModal() {
  const hoy = formatDateISO(new Date());
  openModal("Agendar Demostración (Bloque 4 horas)", `
    <form id="formNuevaCita" class="form-grid">
      <div class="field"><label>Fecha</label><input type="date" id="cFecha" value="${hoy}" required /></div>
      <div class="field"><label>Hora inicio (4h)</label><input type="time" id="cHora" value="14:00" required /></div>
      <div class="field">
        <label>Tipo Demostración</label>
        <select id="cTipo">
          <option value="PERSONAL">PERSONAL</option>
          <option value="COMPARTIDA">COMPARTIDA</option>
          <option value="ENTRENAMIENTO">ENTRENAMIENTO</option>
        </select>
      </div>
      <div class="field">
        <label>Barrio (OpenStreetMap)</label>
        <select id="cBarrio">
          ${state.barrios.map(b => `<option value="${b.idBarrio}">${b.nombreBarrio} - ${b.localidadOZona}</option>`).join("")}
        </select>
      </div>
      <div class="field"><label>Nombre Prospecto</label><input id="cNombre" required placeholder="Familia González" /></div>
      <div class="field"><label>Celular Prospecto</label><input id="cCelular" required placeholder="3101234567" /></div>
      <div class="field full"><label>Dirección Exacta</label><input id="cDir" required placeholder="Calle 127 # 15-30" /></div>
      <div class="field full"><label>Observaciones del perfil</label><textarea id="cObs" rows="2"></textarea></div>
      <div id="citaAlert" class="field full hidden"></div>
      <div class="field full"><div id="mapPreview"></div></div>
      <div class="field full">
        <button type="submit" class="btn-primary">
          ${state.user.rol === "DISTRIBUIDOR" ? "Asignar al Experto más Cercano (OpenStreetMap)" : "Guardar en mi Calendario"}
        </button>
      </div>
    </form>
  `);

  setTimeout(() => initMapPreview(), 150);

  document.getElementById("cBarrio").addEventListener("change", () => initMapPreview());
  document.getElementById("formNuevaCita").addEventListener("submit", async (e) => {
    e.preventDefault();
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
          idBarrioCliente: Number(document.getElementById("cBarrio").value),
          nombreCliente: document.getElementById("cNombre").value,
          celularCliente: document.getElementById("cCelular").value,
          direccionCliente: document.getElementById("cDir").value,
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

let leafletMap = null;
function initMapPreview() {
  const selId = Number(document.getElementById("cBarrio")?.value);
  const b = state.barrios.find(x => x.idBarrio === selId) || state.barrios[0];
  if (!b || typeof L === "undefined") return;
  const el = document.getElementById("mapPreview");
  if (!el) return;
  if (leafletMap) { leafletMap.remove(); leafletMap = null; }
  leafletMap = L.map("mapPreview").setView([b.latitud, b.longitud], 14);
  L.tileLayer("https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png", {
    attribution: "&copy; OpenStreetMap"
  }).addTo(leafletMap);
  L.marker([b.latitud, b.longitud]).addTo(leafletMap).bindPopup(b.nombreBarrio).openPopup();
}

// ---- DETALLE DE CITA: ACEPTAR / RECHAZAR / CIERRE CON FIRMA ----
window.openDetalleCita = (cita) => {
  const esExperto = state.user.rol === "EXPERTO";
  const km = cita.distanciaAsignacionMetros ? (cita.distanciaAsignacionMetros / 1000).toFixed(1) + " km" : "N/A";
  openModal(`Orden #${cita.numeroOrden} — ${cita.datosCliente.nombreCliente}`, `
    <div class="form-stack">
      <div class="alert-info">
        <strong>Estado:</strong> ${cita.estadoCita} &nbsp;|&nbsp;
        <strong>Fecha:</strong> ${cita.fechaCita} ${cita.horaCita.slice(0,5)} (${cita.duracionEstimadaHoras}h)
      </div>
      <p><strong>Dirección:</strong> ${cita.datosCliente.direccion} — ${cita.datosCliente.barrio.nombreBarrio}</p>
      <p><strong>Celular:</strong> ${cita.datosCliente.celular} &nbsp;|&nbsp; <strong>Distancia estimada:</strong> ${km}</p>
      <p><strong>Experto asignado:</strong> ${cita.expertoAsignado?.nombreCompleto || "Pendiente"}</p>
      <p><strong>Observaciones:</strong> ${cita.observacionesPerfilCliente || "Ninguna"}</p>

      <div style="display:flex;gap:10px;flex-wrap:wrap;margin-top:10px;">
        ${esExperto && cita.estadoCita === "ASIGNADA" ? `
          <button class="btn-success" onclick="aceptarCita(${cita.numeroOrden})">✔ Aceptar Demostración</button>
          <button class="btn-danger" onclick="openRechazarCita(${cita.numeroOrden})">✖ Rechazar (Migrar al siguiente)</button>
        ` : ""}
        ${(cita.estadoCita === "ASIGNADA" || cita.estadoCita === "ACEPTADA") ? `
          <button class="btn-gold" onclick="openCierreCita(${cita.numeroOrden})">✍ Registrar Cierre y Firma</button>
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
      <p class="muted">Al rechazar, el sistema migrará automáticamente la cita al siguiente experto disponible más cercano según OpenStreetMap.</p>
      <div class="field">
        <label>Motivo</label>
        <select id="rMotivo">
          <option value="UBICACION_LEJANA">Ubicación lejana</option>
          <option value="MOTIVOS_PERSONALES">Motivos personales</option>
          <option value="OTRA">Otra</option>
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
          <option value="COD_72">COD_72</option><option value="COD_47">COD_47</option>
          <option value="NP">NP</option><option value="PC">PC</option>
          <option value="PD">PD</option><option value="CC">CC</option>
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
      <button type="submit" class="btn-primary">Finalizar y Marcar REALIZADA</button>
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
