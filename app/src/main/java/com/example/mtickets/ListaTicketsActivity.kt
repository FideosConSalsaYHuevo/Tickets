package com.example.mtickets

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mtickets.data.AppDatabase
import com.example.mtickets.data.Estado
import com.example.mtickets.data.Prioridad
import com.example.mtickets.data.Rol
import com.example.mtickets.data.TicketRepositorio
import com.example.mtickets.data.TicketVista
import com.example.mtickets.data.model.CatalogoDTO
import com.example.mtickets.data.model.TicketDTO
import com.example.mtickets.data.model.UsuarioResumen
import com.example.mtickets.data.remote.TokenManager
import com.example.mtickets.ui.componentes.BarraSuperior
import com.example.mtickets.ui.componentes.Selector
import com.example.mtickets.ui.componentes.TarjetaTicket
import com.example.mtickets.ui.theme.MTicketsTheme
import java.time.Instant
import java.util.Calendar

class ListaTicketsActivity : ComponentActivity() {

    private var recarga by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val usuarioId = intent.getIntExtra(EXTRA_USUARIO_ID, -1)
        setContent {
            MTicketsTheme {
                PantallaLista(
                    usuarioId = usuarioId,
                    recarga = recarga,
                    onCerrarSesion = {
                        TokenManager.clearSession()
                        finish()
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        recarga++
    }
}

enum class Periodo(val etiqueta: String) {
    HOY("Hoy"),
    SIETE_DIAS("Últimos 7 días"),
    TREINTA_DIAS("Últimos 30 días");

    fun desde(): Long {
        val calendario = Calendar.getInstance()
        calendario.set(Calendar.HOUR_OF_DAY, 0)
        calendario.set(Calendar.MINUTE, 0)
        calendario.set(Calendar.SECOND, 0)
        calendario.set(Calendar.MILLISECOND, 0)
        when (this) {
            HOY -> {}
            SIETE_DIAS -> calendario.add(Calendar.DAY_OF_YEAR, -6)
            TREINTA_DIAS -> calendario.add(Calendar.DAY_OF_YEAR, -29)
        }
        return calendario.timeInMillis
    }
}

private fun parsearRol(rolTexto: String?): Rol {
    return try {
        if (rolTexto.isNullOrBlank()) Rol.SOLICITANTE else Rol.valueOf(rolTexto.uppercase())
    } catch (_: Exception) {
        Rol.SOLICITANTE
    }
}

private fun parsearEstado(estadoTexto: String?): Estado {
    return try {
        if (estadoTexto.isNullOrBlank()) Estado.PENDIENTE else Estado.valueOf(estadoTexto.uppercase())
    } catch (_: Exception) {
        Estado.PENDIENTE
    }
}

private fun parsearPrioridad(prioridadTexto: String?): Prioridad? {
    return try {
        if (prioridadTexto.isNullOrBlank()) null else Prioridad.valueOf(prioridadTexto.uppercase())
    } catch (_: Exception) {
        null
    }
}

private fun parsearFechaMillis(fechaIso: String?): Long? {
    return try {
        if (fechaIso.isNullOrBlank()) null
        else Instant.parse(fechaIso).toEpochMilli()
    } catch (_: Exception) {
        null
    }
}

private fun TicketDTO.aVista(): TicketVista {
    return TicketVista(
        id = id.toInt(),
        codigo = codigo,
        titulo = titulo,
        descripcion = descripcion,
        categoriaId = categoria.id.toInt(),
        categoria = categoria.nombre,
        ubicacionId = ubicacion.id.toInt(),
        ubicacion = ubicacion.nombre,
        detalleUbicacion = detalleUbicacion ?: "",
        solicitanteId = solicitanteId.toInt(),
        solicitante = solicitante,
        cargoSolicitante = cargoSolicitante,
        prioridad = parsearPrioridad(prioridad),
        estado = parsearEstado(estado),
        responsableId = responsableId?.toInt(),
        responsable = responsable,
        materiales = materiales ?: "",
        fechaCreacion = parsearFechaMillis(fechaCreacion) ?: System.currentTimeMillis(),
        fechaAsignacion = parsearFechaMillis(fechaAsignacion),
        fechaSolucion = parsearFechaMillis(fechaSolucion),
        fechaCierre = parsearFechaMillis(fechaCierre)
    )
}

@Composable
fun PantallaLista(usuarioId: Int, recarga: Int, onCerrarSesion: () -> Unit) {
    val context = LocalContext.current
    val repo = remember {
        TicketRepositorio(cacheDao = AppDatabase.getInstance(context).ticketCacheDao())
    }
    val usuarioActual = remember { TokenManager.currentUser }

    var tickets by remember { mutableStateOf<List<TicketVista>>(emptyList()) }
    var cargando by remember { mutableStateOf(true) }

    var categorias by remember { mutableStateOf<List<CatalogoDTO>>(emptyList()) }
    var ubicaciones by remember { mutableStateOf<List<CatalogoDTO>>(emptyList()) }
    var responsables by remember { mutableStateOf<List<UsuarioResumen>>(emptyList()) }

    var filtroEstado by remember { mutableStateOf<Estado?>(null) }
    var filtroPrioridad by remember { mutableStateOf<Prioridad?>(null) }
    var filtroCategoria by remember { mutableStateOf<CatalogoDTO?>(null) }
    var filtroUbicacion by remember { mutableStateOf<CatalogoDTO?>(null) }
    var filtroResponsable by remember { mutableStateOf<UsuarioResumen?>(null) }
    var filtroPeriodo by remember { mutableStateOf<Periodo?>(null) }

    var mostrarFiltros by remember { mutableStateOf(false) }
    var menuAbierto by remember { mutableStateOf(false) }

    val rolUsuario = parsearRol(usuarioActual?.rol)
    val esAdmin = rolUsuario == Rol.ADMINISTRADOR
    val esSolicitante = rolUsuario == Rol.SOLICITANTE

    LaunchedEffect(
        usuarioId,
        recarga,
        filtroEstado,
        filtroPrioridad,
        filtroCategoria,
        filtroUbicacion,
        filtroResponsable,
        filtroPeriodo
    ) {
        cargando = true
        val remotos = repo.listarTickets(
            estado = filtroEstado?.name,
            prioridad = filtroPrioridad?.name,
            categoriaId = filtroCategoria?.id,
            ubicacionId = filtroUbicacion?.id
        )
        val filtrados = remotos.filter { dto ->
            val cumpleResp = filtroResponsable == null || dto.responsableId == filtroResponsable?.id
            val fechaCreacionMs = parsearFechaMillis(dto.fechaCreacion) ?: 0L
            val cumpleFecha = filtroPeriodo == null || fechaCreacionMs >= filtroPeriodo!!.desde()
            cumpleResp && cumpleFecha
        }
        tickets = filtrados.map { it.aVista() }
        cargando = false
    }

    LaunchedEffect(Unit) {
        categorias = repo.listarCategorias()
        ubicaciones = repo.listarUbicaciones()
        responsables = repo.listarResponsables()
    }

    val titulo = when (rolUsuario) {
        Rol.SOLICITANTE -> "Mis solicitudes"
        Rol.ADMINISTRADOR -> "Bandeja de tickets"
        Rol.RESPONSABLE -> "Mis tickets asignados"
    }

    Scaffold(
        topBar = {
            BarraSuperior(
                titulo = titulo,
                acciones = {
                    if (esAdmin) {
                        IconButton(onClick = { mostrarFiltros = !mostrarFiltros }) {
                            Icon(Icons.Default.FilterList, contentDescription = "Filtros")
                        }
                    }
                    Box {
                        IconButton(onClick = { menuAbierto = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Más opciones")
                        }
                        DropdownMenu(
                            expanded = menuAbierto,
                            onDismissRequest = { menuAbierto = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Cerrar sesión") },
                                onClick = {
                                    menuAbierto = false
                                    onCerrarSesion()
                                }
                            )
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            if (esSolicitante) {
                ExtendedFloatingActionButton(
                    onClick = {
                        val intent = Intent(context, CrearTicketActivity::class.java)
                        intent.putExtra(EXTRA_USUARIO_ID, usuarioActual?.id?.toInt() ?: usuarioId)
                        context.startActivity(intent)
                    },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("Nuevo ticket") }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (usuarioActual != null) {
                Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp)) {
                    Text(
                        text = usuarioActual.nombre,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${usuarioActual.cargo} · ${rolUsuario.etiqueta}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            AnimatedVisibility(
                visible = esAdmin && mostrarFiltros,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .heightIn(max = 360.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Selector(
                            etiqueta = "Estado",
                            opciones = Estado.entries,
                            seleccionado = filtroEstado,
                            texto = { it.etiqueta },
                            onSeleccion = { filtroEstado = it },
                            textoVacio = "Todos"
                        )
                        Selector(
                            etiqueta = "Prioridad",
                            opciones = Prioridad.entries,
                            seleccionado = filtroPrioridad,
                            texto = { it.etiqueta },
                            onSeleccion = { filtroPrioridad = it },
                            textoVacio = "Todas"
                        )
                        Selector(
                            etiqueta = "Categoría",
                            opciones = categorias,
                            seleccionado = filtroCategoria,
                            texto = { it.nombre },
                            onSeleccion = { filtroCategoria = it },
                            textoVacio = "Todas"
                        )
                        Selector(
                            etiqueta = "Ubicación",
                            opciones = ubicaciones,
                            seleccionado = filtroUbicacion,
                            texto = { it.nombre },
                            onSeleccion = { filtroUbicacion = it },
                            textoVacio = "Todas"
                        )
                        Selector(
                            etiqueta = "Responsable",
                            opciones = responsables,
                            seleccionado = filtroResponsable,
                            texto = { it.nombre },
                            onSeleccion = { filtroResponsable = it },
                            textoVacio = "Todos"
                        )
                        Selector(
                            etiqueta = "Fecha de creación",
                            opciones = Periodo.entries,
                            seleccionado = filtroPeriodo,
                            texto = { it.etiqueta },
                            onSeleccion = { filtroPeriodo = it },
                            textoVacio = "Todas las fechas"
                        )
                        TextButton(
                            onClick = {
                                filtroEstado = null
                                filtroPrioridad = null
                                filtroCategoria = null
                                filtroUbicacion = null
                                filtroResponsable = null
                                filtroPeriodo = null
                            }
                        ) {
                            Text("Limpiar filtros")
                        }
                    }
                }
            }

            Crossfade(targetState = cargando, label = "CargaLista") { estaCargando ->
                if (estaCargando) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        val pendientesOffline = tickets.count { it.codigo == "OFFLINE-TMP" }
                        AnimatedVisibility(
                            visible = pendientesOffline > 0,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                                )
                            ) {
                                Text(
                                    text = "Modo sin conexión: tienes $pendientesOffline ticket(s) guardado(s) temporalmente en el dispositivo. Se enviarán automáticamente al recuperar internet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        Text(
                            text = "${tickets.size} ticket(s)",
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(start = 16.dp, top = 8.dp)
                        )

                        if (tickets.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = when (rolUsuario) {
                                        Rol.SOLICITANTE -> "Aún no has creado tickets. Usa el botón \"Nuevo ticket\"."
                                        Rol.RESPONSABLE -> "No tienes tickets asignados por ahora."
                                        else -> "No hay tickets que coincidan con los filtros."
                                    },
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(tickets, key = { it.id }) { ticket ->
                                    Box(modifier = Modifier.animateItem()) {
                                        TarjetaTicket(ticket = ticket) {
                                            val intent = Intent(context, DetalleTicketActivity::class.java)
                                            intent.putExtra(EXTRA_TICKET_ID, ticket.id)
                                            intent.putExtra(EXTRA_USUARIO_ID, usuarioActual?.id?.toInt() ?: usuarioId)
                                            context.startActivity(intent)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}