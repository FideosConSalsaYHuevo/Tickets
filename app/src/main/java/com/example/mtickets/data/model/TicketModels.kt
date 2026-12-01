package com.example.mtickets.data.model

data class CatalogoDTO(
    val id: Long,
    val nombre: String
)

data class CatalogoRequest(
    val nombre: String
)

data class TicketDTO(
    val id: Long,
    val codigo: String,
    val titulo: String,
    val descripcion: String,
    val categoria: CatalogoDTO,
    val ubicacion: CatalogoDTO,
    val detalleUbicacion: String?,
    val solicitanteId: Long,
    val solicitante: String,
    val cargoSolicitante: String,
    val prioridad: String?,
    val estado: String,
    val responsableId: Long?,
    val responsable: String?,
    val materiales: String?,
    val fechaCreacion: String,
    val fechaAsignacion: String?,
    val fechaSolucion: String?,
    val fechaCierre: String?
)

data class CrearTicketRequest(
    val titulo: String,
    val descripcion: String,
    val categoriaId: Long,
    val ubicacionId: Long,
    val detalleUbicacion: String?
)

data class GestionRequest(
    val categoriaId: Long,
    val prioridad: String?,
    val responsableId: Long?,
    val estado: String
)

data class MotivoRequest(val motivo: String)
data class TextoRequest(val texto: String)
data class AccionesRequest(val acciones: String)

data class ComentarioDTO(
    val id: Long,
    val autorId: Long,
    val autor: String,
    val rol: String,
    val texto: String,
    val fecha: String
)

data class HistorialDTO(
    val estado: String,
    val usuario: String,
    val fecha: String
)

data class EvidenciaDTO(
    val id: Long,
    val tipo: String,
    val nombreArchivo: String,
    val fecha: String,
    val url: String
)

data class TicketDetalleDTO(
    val ticket: TicketDTO,
    val comentarios: List<ComentarioDTO>,
    val historial: List<HistorialDTO>,
    val evidencias: List<EvidenciaDTO>
)