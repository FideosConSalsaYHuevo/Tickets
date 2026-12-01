package com.example.mtickets

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mtickets.data.ComentarioVista
import com.example.mtickets.data.Estado
import com.example.mtickets.data.HistorialVista
import com.example.mtickets.data.Prioridad
import com.example.mtickets.data.Rol
import com.example.mtickets.data.TicketRepositorio
import com.example.mtickets.data.model.CatalogoDTO
import com.example.mtickets.data.model.ComentarioDTO
import com.example.mtickets.data.model.HistorialDTO
import com.example.mtickets.data.model.TicketDTO
import com.example.mtickets.data.model.TicketDetalleDTO
import com.example.mtickets.data.model.UsuarioResumen
import com.example.mtickets.data.remote.TokenManager
import com.example.mtickets.ui.componentes.BarraSuperior
import com.example.mtickets.ui.componentes.EstadoChip
import com.example.mtickets.ui.componentes.FilaDato
import com.example.mtickets.ui.componentes.SeccionCard
import com.example.mtickets.ui.componentes.Selector
import com.example.mtickets.ui.componentes.SelectorFotos
import com.example.mtickets.ui.componentes.formatearFecha
import com.example.mtickets.ui.theme.MTicketsTheme
import kotlinx.coroutines.launch
import java.time.Instant

class DetalleTicketActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val ticketId = intent.getIntExtra(EXTRA_TICKET_ID, -1)
        val usuarioId = intent.getIntExtra(EXTRA_USUARIO_ID, -1)
        setContent {
            MTicketsTheme {
                PantallaDetalle(
                    ticketId = ticketId,
                    usuarioId = usuarioId,
                    onVolver = { finish() }
                )
            }
        }
    }
}

private fun parseInstantMillis(iso: String?): Long? {
    if (iso.isNullOrBlank()) return null
    return runCatching { Instant.parse(iso).toEpochMilli() }.getOrNull()
}

private fun ComentarioDTO.aVista(): ComentarioVista {
    val rolEnum = runCatching { Rol.valueOf(rol) }.getOrDefault(Rol.SOLICITANTE)
    val fechaMillis = parseInstantMillis(fecha) ?: System.currentTimeMillis()
    return ComentarioVista(
        id = id.toInt(),
        autor = autor,
        rol = rolEnum,
        texto = texto,
        fecha = fechaMillis
    )
}

private fun HistorialDTO.aVista(): HistorialVista {
    val estadoEnum = runCatching { Estado.valueOf(estado) }.getOrDefault(Estado.PENDIENTE)
    val fechaMillis = parseInstantMillis(fecha) ?: System.currentTimeMillis()
    return HistorialVista(
        estado = estadoEnum,
        usuario = usuario,
        fecha = fechaMillis
    )
}

@Composable
fun PantallaDetalle(ticketId: Int, usuarioId: Int, onVolver: () -> Unit) {
    val scope = rememberCoroutineScope()
    val repo = remember { TicketRepositorio() }

    val usuario = TokenManager.currentUser
    val rolUsuario = usuario?.rol?.let { runCatching { Rol.valueOf(it) }.getOrNull() }

    var recarga by remember { mutableIntStateOf(0) }
    var detalle by remember { mutableStateOf<TicketDetalleDTO?>(null) }
    var categorias by remember { mutableStateOf<List<CatalogoDTO>>(emptyList()) }
    var responsables by remember { mutableStateOf<List<UsuarioResumen>>(emptyList()) }
    var cargado by remember { mutableStateOf(false) }

    LaunchedEffect(recarga) {
        cargado = false
        detalle = repo.obtenerDetalle(ticketId.toLong())
        cargado = true
    }

    LaunchedEffect(Unit) {
        categorias = repo.listarCategorias()
        responsables = repo.listarResponsables()
    }

    val t = detalle?.ticket
    val estadoActual = t?.estado?.let { runCatching { Estado.valueOf(it) }.getOrDefault(Estado.PENDIENTE) } ?: Estado.PENDIENTE

    Scaffold(
        topBar = { BarraSuperior(titulo = t?.codigo ?: "Ticket", onVolver = onVolver) }
    ) { innerPadding ->
        if (t == null || usuario == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                if (cargado) Text("No se encontró el ticket") else CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ResumenTicketRemoto(t, estadoActual)

                when (rolUsuario) {
                    Rol.ADMINISTRADOR -> PanelAdministradorRemoto(
                        ticket = t,
                        estadoActual = estadoActual,
                        categorias = categorias,
                        responsables = responsables,
                        repo = repo,
                        onActualizado = { recarga++ },
                        onEliminado = onVolver
                    )

                    Rol.RESPONSABLE -> PanelResponsableRemoto(
                        ticket = t,
                        estadoActual = estadoActual,
                        repo = repo,
                        onActualizado = { recarga++ }
                    )

                    else -> {}
                }

                SeccionHistorial(detalle?.historial?.map { it.aVista() } ?: emptyList())

                val cerrado = estadoActual == Estado.CERRADO || estadoActual == Estado.CANCELADO
                SeccionComentarios(
                    comentarios = detalle?.comentarios?.map { it.aVista() } ?: emptyList(),
                    habilitado = !cerrado,
                    onEnviar = { texto ->
                        scope.launch {
                            repo.agregarComentario(t.id, texto)
                            recarga++
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun ResumenTicketRemoto(t: TicketDTO, estadoEnum: Estado) {
    val prioridadEnum = t.prioridad?.let { runCatching { Prioridad.valueOf(it) }.getOrNull() }
    SeccionCard(titulo = t.titulo) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = t.codigo,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            EstadoChip(estadoEnum)
        }
        HorizontalDivider()

        val ubicacion = if (!t.detalleUbicacion.isNullOrBlank()) "${t.ubicacion.nombre} (${t.detalleUbicacion})" else t.ubicacion.nombre
        FilaDato("Categoría", t.categoria.nombre)
        FilaDato("Ubicación", ubicacion)
        FilaDato("Prioridad", prioridadEnum?.etiqueta ?: "Sin definir")
        FilaDato("Solicitante", "${t.solicitante} · ${t.cargoSolicitante}")
        FilaDato("Responsable", t.responsable ?: "Sin asignar")
        parseInstantMillis(t.fechaCreacion)?.let { FilaDato("Creado", formatearFecha(it)) }
        parseInstantMillis(t.fechaAsignacion)?.let { FilaDato("Asignado", formatearFecha(it)) }
        parseInstantMillis(t.fechaSolucion)?.let { FilaDato("Solucionado", formatearFecha(it)) }
        parseInstantMillis(t.fechaCierre)?.let { FilaDato("Cerrado", formatearFecha(it)) }
        if (!t.materiales.isNullOrBlank()) FilaDato("Requiere", t.materiales)

        HorizontalDivider()
        Text(text = "Descripción", style = MaterialTheme.typography.labelLarge)
        Text(text = t.descripcion)
    }
}

@Composable
fun SeccionHistorial(historial: List<HistorialVista>) {
    SeccionCard(titulo = "Historial de estados") {
        if (historial.isEmpty()) {
            Text("Sin movimientos")
        }
        historial.forEach { h ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                EstadoChip(h.estado)
                Column(horizontalAlignment = Alignment.End) {
                    Text(text = h.usuario, style = MaterialTheme.typography.bodySmall)
                    Text(
                        text = formatearFecha(h.fecha),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun SeccionComentarios(
    comentarios: List<ComentarioVista>,
    habilitado: Boolean,
    onEnviar: (String) -> Unit
) {
    var texto by rememberSaveable { mutableStateOf("") }

    SeccionCard(titulo = "Comentarios") {
        if (comentarios.isEmpty()) {
            Text("Aún no hay comentarios")
        }
        comentarios.forEach { c ->
            Column {
                Text(
                    text = "${c.autor} (${c.rol.etiqueta}) · ${formatearFecha(c.fecha)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(text = c.texto)
            }
        }

        HorizontalDivider()

        if (habilitado) {
            OutlinedTextField(
                value = texto,
                onValueChange = { texto = it },
                label = { Text("Escribe un comentario") },
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    onEnviar(texto.trim())
                    texto = ""
                },
                enabled = texto.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Enviar comentario")
            }
        } else {
            Text(
                text = "El ticket está cerrado o cancelado: ya no admite comentarios.",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
fun PanelAdministradorRemoto(
    ticket: TicketDTO,
    estadoActual: Estado,
    categorias: List<CatalogoDTO>,
    responsables: List<UsuarioResumen>,
    repo: TicketRepositorio,
    onActualizado: () -> Unit,
    onEliminado: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var categoria by remember(ticket, categorias) { mutableStateOf(categorias.find { it.id == ticket.categoria.id }) }
    var prioridad by remember(ticket) { mutableStateOf(ticket.prioridad?.let { runCatching { Prioridad.valueOf(it) }.getOrNull() }) }
    var responsable by remember(ticket, responsables) { mutableStateOf(responsables.find { it.id == ticket.responsableId }) }
    var estado by remember(ticket) { mutableStateOf(estadoActual) }
    var confirmarEliminar by remember { mutableStateOf(false) }

    val bloqueado = estadoActual == Estado.CERRADO || estadoActual == Estado.CANCELADO

    SeccionCard(titulo = "Gestión del ticket (administrador)") {
        if (bloqueado) {
            Text("Este ticket está ${estadoActual.etiqueta.lowercase()} y ya no admite cambios.")
        } else {
            Selector(
                etiqueta = "Categoría (confirmar)",
                opciones = categorias,
                seleccionado = categoria,
                texto = { it.nombre },
                onSeleccion = { categoria = it }
            )
            Selector(
                etiqueta = "Prioridad",
                opciones = Prioridad.entries,
                seleccionado = prioridad,
                texto = { it.etiqueta },
                onSeleccion = { prioridad = it },
                textoVacio = "Sin definir"
            )
            Selector(
                etiqueta = "Responsable (asignar o reasignar)",
                opciones = responsables,
                seleccionado = responsable,
                texto = { "${it.nombre} · ${it.cargo}" },
                onSeleccion = { responsable = it },
                textoVacio = "Sin asignar"
            )
            Selector(
                etiqueta = "Estado",
                opciones = Estado.entries,
                seleccionado = estado,
                texto = { it.etiqueta },
                onSeleccion = { if (it != null) estado = it }
            )

            Button(
                onClick = {
                    scope.launch {
                        val error = repo.guardarGestion(
                            ticketId = ticket.id,
                            categoriaId = categoria?.id ?: ticket.categoria.id,
                            prioridad = prioridad?.name,
                            responsableId = responsable?.id,
                            estadoDeseado = estado.name
                        )
                        Toast.makeText(context, error ?: "Cambios guardados", Toast.LENGTH_LONG).show()
                        if (error == null) onActualizado()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Guardar cambios")
            }

            if (estadoActual == Estado.SOLUCIONADO) {
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val ok = repo.confirmarSolucion(ticket.id)
                            Toast.makeText(context, if (ok) "Ticket cerrado" else "No se pudo cerrar", Toast.LENGTH_LONG).show()
                            if (ok) onActualizado()
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Confirmar solución y cerrar ticket")
                }
            }
        }

        OutlinedButton(
            onClick = { confirmarEliminar = true },
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Eliminar ticket")
        }
    }

    if (confirmarEliminar) {
        AlertDialog(
            onDismissRequest = { confirmarEliminar = false },
            title = { Text("Eliminar ticket") },
            text = { Text("¿Seguro que deseas eliminar permanentemente el ticket ${ticket.codigo}?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmarEliminar = false
                        scope.launch {
                            if (repo.eliminarTicket(ticket.id)) {
                                Toast.makeText(context, "Ticket eliminado", Toast.LENGTH_SHORT).show()
                                onEliminado()
                            } else {
                                Toast.makeText(context, "No se pudo eliminar el ticket", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                ) { Text("Eliminar", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmarEliminar = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
fun PanelResponsableRemoto(
    ticket: TicketDTO,
    estadoActual: Estado,
    repo: TicketRepositorio,
    onActualizado: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var materiales by rememberSaveable { mutableStateOf("") }
    var acciones by rememberSaveable { mutableStateOf("") }
    var fotos by rememberSaveable { mutableStateOf(listOf<String>()) }

    SeccionCard(titulo = "Trabajo del responsable") {
        when (estadoActual) {
            Estado.ASIGNADO -> {
                Text("Cuando comiences a trabajar en este problema, cambia el estado a \"En proceso\".")
                Button(
                    onClick = {
                        scope.launch {
                            if (repo.iniciarTicket(ticket.id)) {
                                onActualizado()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Iniciar trabajo (En proceso)")
                }
            }

            Estado.EN_PROCESO -> {
                OutlinedTextField(
                    value = materiales,
                    onValueChange = { materiales = it },
                    label = { Text("Materiales o información que necesitas") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            if (repo.solicitarMateriales(ticket.id, materiales.trim())) {
                                materiales = ""
                                Toast.makeText(context, "Solicitud registrada", Toast.LENGTH_SHORT).show()
                                onActualizado()
                            }
                        }
                    },
                    enabled = materiales.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Informar que necesito materiales")
                }

                HorizontalDivider()

                Text("Evidencia de la reparación (opcional)", style = MaterialTheme.typography.titleSmall)
                SelectorFotos(rutas = fotos, onCambio = { fotos = it })

                OutlinedTextField(
                    value = acciones,
                    onValueChange = { acciones = it },
                    label = { Text("Acciones realizadas") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        scope.launch {
                            if (repo.marcarSolucionado(ticket.id, acciones.trim())) {
                                acciones = ""
                                fotos = emptyList()
                                Toast.makeText(context, "Ticket marcado como solucionado", Toast.LENGTH_SHORT).show()
                                onActualizado()
                            }
                        }
                    },
                    enabled = acciones.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Marcar como solucionado")
                }
            }

            Estado.SOLUCIONADO -> {
                Text("Marcaste este ticket como solucionado. Queda pendiente la revisión y el cierre por parte del administrador.")
            }

            else -> {
                Text("Este ticket está ${estadoActual.etiqueta.lowercase()}.")
            }
        }
    }
}