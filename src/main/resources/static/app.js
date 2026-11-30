'use strict';

/* ==========================================================================
   TutoUD - Interfaz web ligera (R6)
   Habla SOLO con la API REST mediante fetch(); nunca con la base de datos.
   Spring Boot sirve esta carpeta (static/) y la API en el mismo origen,
   por eso las rutas son relativas y no hace falta configurar CORS.
   ========================================================================== */

const API = '';

/* Cuerpos JSON de las operaciones transaccionales (R5).
   Si el backend cambia el nombre de algún campo, se ajusta solo aquí. */
const CUERPO = {
  reservar:   (idEstudiante, idHorario) => ({ idEstudiante, idHorario }),
  reprogramar: (idHorarioNuevo)         => ({ idHorarioNuevo })
};

/* ---------- Utilidades de DOM ---------- */

const $ = (selector, raiz = document) => raiz.querySelector(selector);

/** Crea un elemento. Los textos se insertan como texto (nunca como HTML). */
function el(etiqueta, atributos = {}, ...hijos) {
  const nodo = document.createElement(etiqueta);
  for (const [clave, valor] of Object.entries(atributos)) {
    if (valor === false || valor == null) continue;
    if (clave === 'class') nodo.className = valor;
    else if (clave.startsWith('on')) nodo.addEventListener(clave.slice(2), valor);
    else nodo.setAttribute(clave, valor === true ? '' : valor);
  }
  for (const hijo of hijos.flat()) {
    if (hijo == null || hijo === false) continue;
    nodo.append(hijo);
  }
  return nodo;
}

/* ---------- Normalización de datos ----------
   Las vistas pueden llegar en snake_case (id_horario) o camelCase (idHorario).
   Se llevan ambas a una sola forma: minúsculas y sin guiones bajos (idhorario). */

const normalizar = (fila) => Object.fromEntries(
  Object.entries(fila).map(([k, v]) => [k.toLowerCase().replace(/_/g, ''), v]));

const filas = (respuesta) => (Array.isArray(respuesta) ? respuesta : []).map(normalizar);

/* ---------- Formato de fechas ---------- */

const MESES = ['ene', 'feb', 'mar', 'abr', 'may', 'jun', 'jul', 'ago', 'sep', 'oct', 'nov', 'dic'];

function fmtFecha(texto) {
  if (!texto) return '–';
  const [anio, mes, dia] = String(texto).slice(0, 10).split('-').map(Number);
  return `${dia} ${MESES[mes - 1]} ${anio}`;
}

const fmtHora = (texto) => (texto ? String(texto).slice(0, 5) : '–');

function fmtMarca(texto) {
  const fecha = new Date(texto);
  return Number.isNaN(fecha.getTime())
    ? String(texto ?? '–')
    : fecha.toLocaleString('es-CO', { dateStyle: 'medium', timeStyle: 'short' });
}

/* ---------- Cliente de la API ---------- */

class ApiError extends Error {
  constructor(estado, mensaje, crudo) {
    super(mensaje);
    this.estado = estado;   // código HTTP (0 si no hubo conexión)
    this.mensaje = mensaje; // texto legible para la persona usuaria
    this.crudo = crudo;     // cuerpo JSON tal como lo devolvió la API
  }
}

function mensajeDe(datos, estado) {
  if (datos && typeof datos === 'object') {
    return datos.mensaje ?? datos.message ?? datos.error ?? `La API respondió con el código ${estado}.`;
  }
  return typeof datos === 'string' && datos.trim() ? datos : `La API respondió con el código ${estado}.`;
}

async function api(metodo, ruta, cuerpo) {
  let respuesta;
  try {
    respuesta = await fetch(API + ruta, {
      method: metodo,
      headers: cuerpo !== undefined ? { 'Content-Type': 'application/json' } : {},
      body: cuerpo !== undefined ? JSON.stringify(cuerpo) : undefined
    });
  } catch {
    throw new ApiError(0, 'No se pudo conectar con la API. Verifique que Spring Boot esté en ejecución en http://localhost:8080.', null);
  }

  const texto = await respuesta.text();
  let datos = null;
  if (texto) {
    try { datos = JSON.parse(texto); } catch { datos = texto; }
  }
  if (!respuesta.ok) throw new ApiError(respuesta.status, mensajeDe(datos, respuesta.status), texto);
  return datos;
}

const aApiError = (e) => (e instanceof ApiError ? e : new ApiError(0, e?.message ?? 'Error inesperado.', null));

/* ---------- Aviso global ---------- */

const TITULOS_HTTP = {
  400: 'Datos inválidos',
  404: 'No encontrado',
  409: 'La operación no cumple las reglas del sistema',
  500: 'Error interno del servidor'
};

let temporizadorAviso = null;

function mostrarAviso({ tipo, titulo, mensaje, json }) {
  const aviso = $('#aviso');
  clearTimeout(temporizadorAviso);

  aviso.className = tipo === 'ok' ? 'aviso aviso-ok' : 'aviso';
  aviso.setAttribute('role', tipo === 'ok' ? 'status' : 'alert');
  $('#aviso-titulo').textContent = titulo;
  $('#aviso-mensaje').textContent = mensaje;

  const caja = $('#aviso-json-caja');
  if (json) {
    // Se muestra el JSON exacto de la API; si es válido, con sangría para leerlo mejor.
    let texto = typeof json === 'string' ? json : JSON.stringify(json);
    try { texto = JSON.stringify(JSON.parse(texto), null, 2); } catch { /* se deja tal cual */ }
    $('#aviso-json').textContent = texto;
    caja.hidden = false;
  } else {
    caja.hidden = true;
  }

  aviso.hidden = false;
  if (tipo === 'ok') temporizadorAviso = setTimeout(ocultarAviso, 9000);
}

function ocultarAviso() {
  clearTimeout(temporizadorAviso);
  $('#aviso').hidden = true;
}

function mostrarError(error) {
  const e = aApiError(error);
  const titulo = e.estado
    ? `Error ${e.estado}: ${TITULOS_HTTP[e.estado] ?? 'La API rechazó la solicitud'}`
    : 'Sin conexión con la API';
  mostrarAviso({ tipo: 'error', titulo, mensaje: e.mensaje, json: e.crudo });
}

function mostrarOk(mensaje, respuesta) {
  mostrarAviso({ tipo: 'ok', titulo: 'Listo', mensaje, json: respuesta });
}

function mostrarFaltante(mensaje) {
  mostrarAviso({ tipo: 'error', titulo: 'Faltan datos', mensaje });
}

const mensajeOk = (respuesta, porDefecto) =>
  (respuesta && typeof respuesta === 'object' && respuesta.mensaje) || porDefecto;

/* ---------- Estado de la página ---------- */

const datos = {
  materias: [], estudiantes: [], tutores: [], horarios: [], horariosFiltrados: [],
  demanda: [], reservas: [], recursos: [],
  tutoresDisponibles: false,
  fallos: new Set()
};

async function cargar(clave, ruta) {
  try {
    datos[clave] = filas(await api('GET', ruta));
    datos.fallos.delete(clave);
  } catch (e) {
    datos[clave] = [];
    datos.fallos.add(clave);
    throw e;
  }
}

/** Ejecuta varias cargas en paralelo y avisa una sola vez si alguna falla. */
async function cargarVarios(...tareas) {
  const resultados = await Promise.allSettled(tareas);
  const fallo = resultados.find((r) => r.status === 'rejected');
  if (fallo) mostrarError(fallo.reason);
}

const rutaHorarios = () => {
  const materia = $('#filtro-materia').value;
  return '/api/vistas/horarios-detallados' + (materia ? `?materia=${encodeURIComponent(materia)}` : '');
};

async function cargarTodo() {
  // Los tutores solo sirven para mostrar nombres de autores: si no están, no es un error.
  const tutores = cargar('tutores', '/api/tutores')
    .then(() => { datos.tutoresDisponibles = true; })
    .catch(() => { datos.tutoresDisponibles = false; });

  await cargarVarios(
    cargar('materias', '/api/materias'),
    cargar('estudiantes', '/api/vistas/estudiantes-publico'),
    cargar('horarios', '/api/vistas/horarios-detallados'),
    cargar('horariosFiltrados', rutaHorarios()),
    cargar('demanda', '/api/vistas/demanda-materias'),
    cargar('reservas', '/api/reservas'),
    cargar('recursos', '/api/recursos')
  );
  await tutores;
  renderTodo();
}

/** Recarga lo que cambia después de reservar, reprogramar o cancelar. */
async function refrescar() {
  await cargarVarios(
    cargar('horarios', '/api/vistas/horarios-detallados'),
    cargar('horariosFiltrados', rutaHorarios()),
    cargar('demanda', '/api/vistas/demanda-materias'),
    cargar('reservas', '/api/reservas')
  );
  renderTodo();
}

/* ---------- Búsquedas por id ---------- */

const buscar = (lista, campoId, id) => lista.find((x) => Number(x[campoId]) === Number(id));

const nombreMateria = (id) => buscar(datos.materias, 'idmateria', id)?.nommateria ?? `Materia #${id}`;
const nombreEstudiante = (id) => buscar(datos.estudiantes, 'idestudiante', id)?.nombre ?? `Estudiante #${id}`;
const nombreTutor = (id) => buscar(datos.tutores, 'idtutor', id)?.nombre;

function etiquetaHorario(h) {
  return `${h.nombremateria}, ${fmtFecha(h.fecha)}, ${fmtHora(h.horainicio)}–${fmtHora(h.horafin)}, `
    + `${h.nombretutor}, cupo ${h.cupomax}`;
}

function etiquetaReserva(r) {
  const h = buscar(datos.horarios, 'idhorario', r.idhorario);
  const donde = h ? `${h.nombremateria}, ${fmtFecha(h.fecha)}` : `horario #${r.idhorario}`;
  return `#${r.idreserva}, ${nombreEstudiante(r.idestudiante)}, ${donde}`;
}

/* ---------- Render ---------- */

const vacioDe = (clave, texto) =>
  datos.fallos.has(clave) ? 'No se pudieron cargar los datos desde la API.' : texto;

function tabla(columnas, lista, textoVacio) {
  if (!lista.length) return el('p', { class: 'vacio' }, textoVacio);
  return el('table', {},
    el('thead', {}, el('tr', {},
      columnas.map((c) => el('th', { scope: 'col', class: c.clase }, c.titulo)))),
    el('tbody', {},
      lista.map((fila) => el('tr', {},
        columnas.map((c) => el('td', { class: c.clase }, c.celda(fila)))))));
}

function llenarSelect(select, opciones, textoInicial) {
  const anterior = select.value;
  select.replaceChildren(
    el('option', { value: '' }, textoInicial),
    ...opciones.map((o) => el('option', { value: String(o.valor) }, o.texto)));
  if (opciones.some((o) => String(o.valor) === anterior)) select.value = anterior;
}

function renderAgenda() {
  // Filtro de materias (conserva la selección actual)
  llenarSelect($('#filtro-materia'),
    datos.materias.map((m) => ({ valor: m.nommateria, texto: m.nommateria })),
    'Todas las materias');

  $('#tabla-horarios').replaceChildren(tabla([
    { titulo: 'Fecha',   clase: 'nowrap', celda: (h) => fmtFecha(h.fecha) },
    { titulo: 'Hora',    clase: 'nowrap', celda: (h) => `${fmtHora(h.horainicio)}–${fmtHora(h.horafin)}` },
    { titulo: 'Materia', celda: (h) => h.nombremateria },
    { titulo: 'Tutor',   celda: (h) => h.nombretutor },
    { titulo: 'Cupo',    clase: 'num', celda: (h) => h.cupomax }
  ], datos.horariosFiltrados, vacioDe('horariosFiltrados', 'No hay horarios para esta materia.')));

  const maximo = Math.max(1, ...datos.demanda.map((d) => Number(d.totalreservas) || 0));
  $('#tabla-demanda').replaceChildren(tabla([
    { titulo: 'Materia', celda: (d) => d.materia },
    {
      titulo: 'Reservas',
      celda: (d) => el('div', { class: 'demanda' },
        el('span', { class: 'demanda-pista' },
          el('span', { class: 'demanda-barra', style: `width:${(Number(d.totalreservas) / maximo) * 100}%` })),
        el('span', { class: 'demanda-total' }, d.totalreservas))
    }
  ], datos.demanda, vacioDe('demanda', 'Todavía no hay reservas registradas.')));
}

function urlSegura(url) {
  return /^https?:\/\//i.test(url) ? url : `https://${url}`;
}

function autorDe(r) {
  if (r.idtutor != null) return `Tutor: ${nombreTutor(r.idtutor) ?? `#${r.idtutor}`}`;
  if (r.idadmin != null) return `Administrador #${r.idadmin}`;
  return el('span', { class: 'sin-autor' }, 'Sin autor');
}

function renderRecursos() {
  $('#tabla-recursos').replaceChildren(tabla([
    {
      titulo: 'Archivo',
      celda: (r) => el('a', { href: urlSegura(r.urldrive), target: '_blank', rel: 'noopener noreferrer', title: r.urldrive }, r.nomarchivo)
    },
    { titulo: 'Materia', celda: (r) => nombreMateria(r.idmateria) },
    { titulo: 'Autor',   celda: autorDe },
    {
      titulo: 'Acciones', clase: 'acciones',
      celda: (r) => [
        el('button', { type: 'button', class: 'boton boton-mini', onclick: () => abrirRecurso(r) }, 'Editar'),
        el('button', { type: 'button', class: 'boton boton-mini boton-peligro', onclick: () => eliminarRecurso(r) }, 'Eliminar')
      ]
    }
  ], datos.recursos, vacioDe('recursos', 'Aún no hay recursos. Use «Nuevo recurso» para agregar el primero.')));
}

function renderReservas() {
  const horarios = datos.horarios.map((h) => ({ valor: h.idhorario, texto: etiquetaHorario(h) }));

  llenarSelect($('#reservar-estudiante'),
    datos.estudiantes.map((e) => ({ valor: e.idestudiante, texto: e.nombre })), 'Seleccione un estudiante');
  llenarSelect($('#reservar-horario'), horarios, 'Seleccione un horario');
  llenarSelect($('#reprogramar-reserva'),
    datos.reservas.map((r) => ({ valor: r.idreserva, texto: etiquetaReserva(r) })), 'Seleccione una reserva');
  llenarSelect($('#reprogramar-horario'), horarios, 'Seleccione el nuevo horario');
  llenarSelect($('#cancelar-horario'), horarios, 'Seleccione un horario');

  $('#tabla-reservas').replaceChildren(tabla([
    { titulo: 'N.º', clase: 'num', celda: (r) => r.idreserva },
    { titulo: 'Estudiante', celda: (r) => nombreEstudiante(r.idestudiante) },
    {
      titulo: 'Horario',
      celda: (r) => {
        const h = buscar(datos.horarios, 'idhorario', r.idhorario);
        return h ? `${h.nombremateria}, ${fmtFecha(h.fecha)}, ${fmtHora(h.horainicio)}–${fmtHora(h.horafin)}` : `Horario #${r.idhorario}`;
      }
    },
    { titulo: 'Reservada el', clase: 'nowrap', celda: (r) => fmtMarca(r.fechatransaccion) }
  ], datos.reservas, vacioDe('reservas', 'No hay reservas registradas.')));
}

function renderTodo() {
  renderAgenda();
  renderRecursos();
  renderReservas();
}

/* ---------- Navegación entre secciones ---------- */

const SECCIONES = ['agenda', 'recursos', 'reservas'];

function mostrarSeccion() {
  const pedida = location.hash.slice(1);
  const activa = SECCIONES.includes(pedida) ? pedida : 'agenda';
  document.querySelectorAll('.seccion').forEach((s) => { s.hidden = s.id !== activa; });
  document.querySelectorAll('.pestanas a').forEach((a) => {
    if (a.dataset.seccion === activa) a.setAttribute('aria-current', 'page');
    else a.removeAttribute('aria-current');
  });
}

/* ---------- Diálogo de confirmación ---------- */

function confirmar(titulo, texto, textoBoton) {
  const dialogo = $('#dlg-confirmar');
  $('#confirmar-titulo').textContent = titulo;
  $('#confirmar-texto').textContent = texto;
  $('#confirmar-aceptar').textContent = textoBoton;
  return new Promise((resolver) => {
    dialogo.returnValue = 'no';
    dialogo.addEventListener('close', () => resolver(dialogo.returnValue === 'si'), { once: true });
    dialogo.showModal();
  });
}

/* ---------- CRUD visual de recursos ---------- */

let recursoEnEdicion = null; // null = creando uno nuevo

function autorSeleccionado() {
  return document.querySelector('input[name="rec-autor"]:checked').value;
}

function actualizarCamposAutor() {
  const tipo = autorSeleccionado();
  $('#rec-autor-tutor').hidden = tipo !== 'tutor';
  $('#rec-autor-admin').hidden = tipo !== 'admin';
}

function abrirRecurso(recurso) {
  recursoEnEdicion = recurso ?? null;
  $('#dlg-recurso-titulo').textContent = recurso ? 'Editar recurso' : 'Nuevo recurso';
  $('#rec-error').hidden = true;

  $('#rec-nombre').value = recurso?.nomarchivo ?? '';
  $('#rec-url').value = recurso?.urldrive ?? '';
  llenarSelect($('#rec-materia'),
    datos.materias.map((m) => ({ valor: m.idmateria, texto: m.nommateria })), 'Seleccione una materia');
  $('#rec-materia').value = recurso ? String(recurso.idmateria) : '';

  // Tutor: lista desplegable si la API de tutores responde; si no, campo numérico.
  llenarSelect($('#rec-tutor-select'),
    datos.tutores.map((t) => ({ valor: t.idtutor, texto: t.nombre })), 'Seleccione un tutor');
  $('#rec-tutor-select').hidden = !datos.tutoresDisponibles;
  $('#rec-tutor-numero').hidden = datos.tutoresDisponibles;
  $('#rec-tutor-select').value = recurso?.idtutor != null ? String(recurso.idtutor) : '';
  $('#rec-tutor-numero').value = recurso?.idtutor ?? '';
  $('#rec-admin').value = recurso?.idadmin ?? '';

  const tipo = recurso?.idtutor != null ? 'tutor' : recurso?.idadmin != null ? 'admin' : 'ninguno';
  document.querySelector(`input[name="rec-autor"][value="${tipo}"]`).checked = true;
  actualizarCamposAutor();

  $('#dlg-recurso').showModal();
  $('#rec-nombre').focus();
}

/** Arma el cuerpo JSON del formulario; devuelve { error } si falta algo. */
function leerFormularioRecurso() {
  const nombre = $('#rec-nombre').value.trim();
  const url = $('#rec-url').value.trim();
  const idMateria = Number($('#rec-materia').value);
  if (!nombre) return { error: 'Escriba el nombre del archivo.' };
  if (!url) return { error: 'Escriba el enlace de Drive.' };
  if (!idMateria) return { error: 'Seleccione la materia del recurso.' };

  const cuerpo = { nomArchivo: nombre, urlDrive: url, idMateria, idTutor: null, idAdmin: null };
  const tipo = autorSeleccionado();
  if (tipo === 'tutor') {
    const id = Number(datos.tutoresDisponibles ? $('#rec-tutor-select').value : $('#rec-tutor-numero').value);
    if (!id) return { error: 'Indique el tutor autor del recurso.' };
    cuerpo.idTutor = id;
  } else if (tipo === 'admin') {
    const id = Number($('#rec-admin').value);
    if (!id) return { error: 'Indique el id del administrador autor del recurso.' };
    cuerpo.idAdmin = id;
  }
  return { cuerpo };
}

async function guardarRecurso(evento) {
  evento.preventDefault();
  const errorCampo = $('#rec-error');
  errorCampo.hidden = true;

  const { cuerpo, error } = leerFormularioRecurso();
  if (error) {
    errorCampo.textContent = error;
    errorCampo.hidden = false;
    return;
  }

  const boton = $('#rec-guardar');
  boton.disabled = true;
  ocultarAviso();
  try {
    const editando = recursoEnEdicion !== null;
    const respuesta = editando
      ? await api('PUT', `/api/recursos/${recursoEnEdicion.idrecurso}`, cuerpo)
      : await api('POST', '/api/recursos', cuerpo);
    $('#dlg-recurso').close();
    mostrarOk(editando ? 'Recurso actualizado.' : 'Recurso creado.', respuesta);
    await cargarVarios(cargar('recursos', '/api/recursos'));
    renderRecursos();
  } catch (e) {
    // El diálogo tapa el aviso global, así que el mensaje exacto de la API también se muestra aquí.
    errorCampo.textContent = aApiError(e).mensaje;
    errorCampo.hidden = false;
    mostrarError(e);
  } finally {
    boton.disabled = false;
  }
}

async function eliminarRecurso(recurso) {
  const acepta = await confirmar(
    'Eliminar recurso',
    `Se eliminará «${recurso.nomarchivo}». Esta acción no se puede deshacer.`,
    'Eliminar recurso');
  if (!acepta) return;

  ocultarAviso();
  try {
    await api('DELETE', `/api/recursos/${recurso.idrecurso}`);
    mostrarOk('Recurso eliminado.');
    await cargarVarios(cargar('recursos', '/api/recursos'));
    renderRecursos();
  } catch (e) {
    mostrarError(e);
  }
}

/* ---------- Publicar horario (R5) ---------- */

let pedidoMaterias = 0; // descarta respuestas viejas si la persona cambia de tutor rápido

const idTutorHorario = () =>
  Number(datos.tutoresDisponibles ? $('#hor-tutor-select').value : $('#hor-tutor-numero').value);

function abrirHorario() {
  $('#hor-error').hidden = true;
  $('#hor-ayuda').hidden = true;

  llenarSelect($('#hor-tutor-select'),
    datos.tutores.map((t) => ({ valor: t.idtutor, texto: t.nombre })), 'Seleccione un tutor');
  $('#hor-tutor-select').hidden = !datos.tutoresDisponibles;
  $('#hor-tutor-numero').hidden = datos.tutoresDisponibles;
  $('#hor-tutor-select').value = '';
  $('#hor-tutor-numero').value = '';

  $('#hor-fecha').value = '';
  $('#hor-inicio').value = '';
  $('#hor-fin').value = '';
  $('#hor-cupo').value = '5';

  llenarSelect($('#hor-materia'),
    datos.materias.map((m) => ({ valor: m.idmateria, texto: m.nommateria })), 'Seleccione una materia');
  $('#dlg-horario').showModal();
}

/** Al elegir tutor, ofrece solo las materias en las que está habilitado (tutor_materia). */
async function cargarMateriasDelTutor() {
  const pedido = ++pedidoMaterias;
  const ayuda = $('#hor-ayuda');
  const select = $('#hor-materia');
  const todas = datos.materias.map((m) => ({ valor: m.idmateria, texto: m.nommateria }));
  ayuda.hidden = true;

  const id = idTutorHorario();
  if (!id) return llenarSelect(select, todas, 'Seleccione una materia');

  try {
    const habilitadas = filas(await api('GET', `/api/tutores/${id}/materias`));
    if (pedido !== pedidoMaterias) return;
    llenarSelect(select,
      habilitadas.map((m) => ({ valor: m.idmateria, texto: m.nommateria })), 'Seleccione una materia');
    if (!habilitadas.length) {
      ayuda.textContent = 'Este tutor todavía no está habilitado para ninguna materia.';
      ayuda.hidden = false;
    }
  } catch {
    // Si no se puede consultar, se muestran todas y la API validará la habilitación al publicar.
    if (pedido === pedidoMaterias) llenarSelect(select, todas, 'Seleccione una materia');
  }
}

const conSegundos = (hora) => (hora.length === 5 ? `${hora}:00` : hora);

async function publicarHorario(evento) {
  evento.preventDefault();
  const errorCampo = $('#hor-error');
  errorCampo.hidden = true;

  const idTutor = idTutorHorario();
  const idMateria = Number($('#hor-materia').value);
  const fecha = $('#hor-fecha').value;
  const inicio = $('#hor-inicio').value;
  const fin = $('#hor-fin').value;
  const cupoMax = Number($('#hor-cupo').value);

  const falta = !idTutor ? 'Seleccione el tutor.'
    : !idMateria ? 'Seleccione la materia.'
    : !fecha ? 'Indique la fecha.'
    : !inicio || !fin ? 'Indique la hora de inicio y la hora de fin.'
    : !(cupoMax > 0) ? 'El cupo máximo debe ser mayor a 0.'
    : null;
  if (falta) {
    errorCampo.textContent = falta;
    errorCampo.hidden = false;
    return;
  }

  const boton = $('#hor-guardar');
  boton.disabled = true;
  ocultarAviso();
  try {
    const respuesta = await api('POST', '/api/operaciones/horarios/publicar', {
      idTutor, idMateria, fecha, horaInicio: conSegundos(inicio), horaFin: conSegundos(fin), cupoMax
    });
    $('#dlg-horario').close();
    mostrarOk(mensajeOk(respuesta, 'Horario publicado.'), respuesta);
    await refrescar();
  } catch (e) {
    // El diálogo tapa el aviso global: el mensaje exacto de la API también se muestra dentro.
    errorCampo.textContent = aApiError(e).mensaje;
    errorCampo.hidden = false;
    mostrarError(e);
  } finally {
    boton.disabled = false;
  }
}

/* ---------- Casos de uso transaccionales (R5) ---------- */

/** Deshabilita el botón de envío mientras la API responde y deja el error en el aviso. */
async function ejecutar(formulario, tarea) {
  const boton = $('button[type="submit"]', formulario);
  boton.disabled = true;
  ocultarAviso();
  try {
    await tarea();
  } catch (e) {
    mostrarError(e);
  } finally {
    boton.disabled = false;
  }
}

function agendarReserva(evento) {
  evento.preventDefault();
  const idEstudiante = Number($('#reservar-estudiante').value);
  const idHorario = Number($('#reservar-horario').value);
  if (!idEstudiante || !idHorario) return mostrarFaltante('Seleccione un estudiante y un horario para agendar la reserva.');

  return ejecutar(evento.target, async () => {
    const respuesta = await api('POST', '/api/operaciones/reservar', CUERPO.reservar(idEstudiante, idHorario));
    mostrarOk(mensajeOk(respuesta, 'Reserva agendada.'), respuesta);
    await refrescar();
  });
}

function reprogramarReserva(evento) {
  evento.preventDefault();
  const idReserva = Number($('#reprogramar-reserva').value);
  const idHorarioNuevo = Number($('#reprogramar-horario').value);
  if (!idReserva || !idHorarioNuevo) return mostrarFaltante('Seleccione la reserva y el nuevo horario.');

  return ejecutar(evento.target, async () => {
    const respuesta = await api('PUT', `/api/operaciones/reservas/${idReserva}/reprogramar`, CUERPO.reprogramar(idHorarioNuevo));
    mostrarOk(mensajeOk(respuesta, 'Reserva reprogramada.'), respuesta);
    await refrescar();
  });
}

async function cancelarHorario(evento) {
  evento.preventDefault();
  const formulario = evento.target;
  const idHorario = Number($('#cancelar-horario').value);
  if (!idHorario) return mostrarFaltante('Seleccione el horario que desea cancelar.');

  const horario = buscar(datos.horarios, 'idhorario', idHorario);
  const acepta = await confirmar(
    'Cancelar horario',
    `Se cancelará «${horario ? etiquetaHorario(horario) : `horario #${idHorario}`}» junto con todas sus reservas.`,
    'Cancelar horario');
  if (!acepta) return;

  return ejecutar(formulario, async () => {
    const respuesta = await api('DELETE', `/api/operaciones/horarios/${idHorario}/cancelar`);
    mostrarOk(mensajeOk(respuesta, 'Horario cancelado junto con sus reservas.'), respuesta);
    await refrescar();
  });
}

/* ---------- Arranque ---------- */

function iniciar() {
  window.addEventListener('hashchange', mostrarSeccion);
  mostrarSeccion();

  $('#aviso-cerrar').addEventListener('click', ocultarAviso);

  $('#filtro-materia').addEventListener('change', async () => {
    await cargarVarios(cargar('horariosFiltrados', rutaHorarios()));
    renderAgenda();
  });

  $('#btn-nuevo-horario').addEventListener('click', abrirHorario);
  $('#hor-cancelar').addEventListener('click', () => $('#dlg-horario').close());
  $('#form-horario').addEventListener('submit', publicarHorario);
  $('#hor-tutor-select').addEventListener('change', cargarMateriasDelTutor);
  $('#hor-tutor-numero').addEventListener('change', cargarMateriasDelTutor);

  $('#btn-nuevo-recurso').addEventListener('click', () => abrirRecurso(null));
  $('#rec-cancelar').addEventListener('click', () => $('#dlg-recurso').close());
  $('#form-recurso').addEventListener('submit', guardarRecurso);
  document.querySelectorAll('input[name="rec-autor"]').forEach((r) => r.addEventListener('change', actualizarCamposAutor));

  $('#form-reservar').addEventListener('submit', agendarReserva);
  $('#form-reprogramar').addEventListener('submit', reprogramarReserva);
  $('#form-cancelar').addEventListener('submit', cancelarHorario);

  document.querySelectorAll('.tabla-caja').forEach((caja) => {
    caja.replaceChildren(el('p', { class: 'vacio' }, 'Cargando…'));
  });
  cargarTodo();
}

iniciar();