package com.example.mtickets

import com.example.mtickets.data.Estado
import com.example.mtickets.data.Prioridad
import com.example.mtickets.data.TicketCacheDAO
import com.example.mtickets.data.TicketCacheEntity
import com.example.mtickets.data.TicketRepositorio
import com.example.mtickets.data.remote.ExternalApiService
import com.example.mtickets.data.remote.TicketsApiService
import com.example.mtickets.data.remote.TokenManager
import com.example.mtickets.data.remote.UsuariosApiService
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class TicketRepositorioTest {

    private lateinit var server: MockWebServer
    private lateinit var retrofit: Retrofit
    private lateinit var repo: TicketRepositorio

    @Before
    fun setUp() {
        TokenManager.clearSession()
        server = MockWebServer()
        server.start()

        retrofit = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .client(OkHttpClient())
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        repo = TicketRepositorio(
            ticketsApi = retrofit.create(TicketsApiService::class.java),
            usuariosApi = retrofit.create(UsuariosApiService::class.java),
            externalApi = retrofit.create(ExternalApiService::class.java)
        )
    }

    @After
    fun tearDown() {
        TokenManager.clearSession()
        server.shutdown()
    }

    @Test
    fun validarLogin_datosValidosEInvalidos() {
        assertTrue(validarLogin("ti@mpaz.test", "123456"))
        assertFalse(validarLogin("correo_sin_arroba", "123456"))
        assertFalse(validarLogin("ti@mpaz.test", "123"))
        assertFalse(validarLogin("", ""))
    }

    @Test
    fun validarTicket_camposRequeridos() {
        assertTrue(validarTicket("Falla de red", "No hay conexión en sala 4", 1, 2))
        assertFalse(validarTicket("Red", "No hay conexión en sala 4", 1, 2))
        assertFalse(validarTicket("Falla de red", "Corta", 1, 2))
        assertFalse(validarTicket("Falla de red", "Descripción válida larga", null, 2))
        assertFalse(validarTicket("Falla de red", "Descripción válida larga", 1, null))
    }

    @Test
    fun login_exitosoGuardaSesion() = runTest {
        val json = """
            {
              "token": "jwt-token-prueba-123",
              "tipo": "Bearer",
              "usuario": {
                "id": 1,
                "nombre": "Admin TI",
                "cargo": "Soporte",
                "correo": "ti@mpaz.test",
                "rol": "ADMINISTRADOR",
                "activo": true
              }
            }
        """.trimIndent()
        server.enqueue(MockResponse().setResponseCode(200).setBody(json))

        val resultado = repo.login("ti@mpaz.test", "123456")

        assertTrue(resultado.isSuccess)
        assertEquals("jwt-token-prueba-123", TokenManager.token)
        assertEquals("Admin TI", TokenManager.currentUser?.nombre)
    }

    @Test
    fun login_credencialesInvalidas() = runTest {
        server.enqueue(MockResponse().setResponseCode(401))

        val resultado = repo.login("ti@mpaz.test", "incorrecta")

        assertTrue(resultado.isFailure)
        assertNull(TokenManager.token)
    }

    @Test
    fun recuperacionPassword_flujoExitosoYErrores() = runTest {
        // 1. Solicitar código exitosamente
        server.enqueue(
            MockResponse().setResponseCode(200)
                .setBody("""{"mensaje":"Código generado","codigoDemo":"482910"}""")
        )
        val solicitudOk = repo.solicitarRecuperacion("ti@mpaz.test")
        assertTrue(solicitudOk.isSuccess)
        assertEquals("482910", solicitudOk.getOrNull()?.codigoDemo)

        // 2. Solicitar código con correo inexistente (404)
        server.enqueue(MockResponse().setResponseCode(404))
        val solicitud404 = repo.solicitarRecuperacion("noexiste@mpaz.test")
        assertTrue(solicitud404.isFailure)
        assertEquals("No existe una cuenta activa con ese correo", solicitud404.exceptionOrNull()?.message)

        // 3. Restablecer contraseña exitosamente (204)
        server.enqueue(MockResponse().setResponseCode(204))
        val resetOk = repo.restablecerPassword("ti@mpaz.test", "482910", "nueva123")
        assertTrue(resetOk.isSuccess)

        // 4. Restablecer contraseña con código inválido o expirado (400)
        server.enqueue(MockResponse().setResponseCode(400))
        val reset400 = repo.restablecerPassword("ti@mpaz.test", "000000", "nueva123")
        assertTrue(reset400.isFailure)
        assertEquals("Código incorrecto o expirado", reset400.exceptionOrNull()?.message)
    }

    @Test
    fun crearTicket_exitoso() = runTest {
        val json = """
            {
              "id": 15,
              "codigo": "MP-0015",
              "titulo": "Proyector dañado",
              "descripcion": "No enciende en sala 2",
              "categoria": {"id": 1, "nombre": "Electricidad"},
              "ubicacion": {"id": 3, "nombre": "Sala 2"},
              "detalleUbicacion": "Techo",
              "solicitanteId": 2,
              "solicitante": "Andrea",
              "cargoSolicitante": "Docente",
              "prioridad": null,
              "estado": "PENDIENTE",
              "responsableId": null,
              "responsable": null,
              "materiales": null,
              "fechaCreacion": "2026-12-01T03:00:00Z",
              "fechaAsignacion": null,
              "fechaSolucion": null,
              "fechaCierre": null
            }
        """.trimIndent()
        server.enqueue(MockResponse().setResponseCode(201).setBody(json))

        val resultado = repo.crearTicket("Proyector dañado", "No enciende en sala 2", 1L, 3L, "Techo")

        assertTrue(resultado.isSuccess)
        assertEquals("MP-0015", resultado.getOrNull()?.codigo)
    }

    @Test
    fun modoOfflineYSincronizacion_cacheLocal() = runTest {
        val fakeDao = FakeTicketCacheDAO()
        val repoOffline = TicketRepositorio(
            ticketsApi = retrofit.create(TicketsApiService::class.java),
            usuariosApi = retrofit.create(UsuariosApiService::class.java),
            externalApi = retrofit.create(ExternalApiService::class.java),
            cacheDao = fakeDao
        )

        // Simulamos un servidor caído para forzar fallo de red
        val serverCaido = MockWebServer()
        serverCaido.start()
        val urlCaida = serverCaido.url("/")
        serverCaido.shutdown()

        val retrofitSinRed = Retrofit.Builder()
            .baseUrl(urlCaida)
            .client(OkHttpClient())
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        val repoSinRed = TicketRepositorio(
            ticketsApi = retrofitSinRed.create(TicketsApiService::class.java),
            usuariosApi = retrofitSinRed.create(UsuariosApiService::class.java),
            externalApi = retrofitSinRed.create(ExternalApiService::class.java),
            cacheDao = fakeDao
        )

        // 1. Crear ticket offline lo guarda en Room con estado PENDIENTE_SYNC
        val creadoOffline = repoSinRed.crearTicket(
            titulo = "Enchufe suelto",
            descripcion = "Enchufe de pared sin tapa en sala 5",
            categoriaId = 1L,
            ubicacionId = 2L,
            detalleUbicacion = "Pared norte",
            categoriaNombre = "Electricidad",
            ubicacionNombre = "Sala 5"
        )
        assertTrue(creadoOffline.isSuccess)
        assertEquals("PENDIENTE_SYNC", creadoOffline.getOrNull()?.estado)
        assertEquals(1, fakeDao.listarPendientesSincronizar().size)

        // 2. Listar tickets offline devuelve el ticket cacheado
        val listaOffline = repoSinRed.listarTickets()
        assertEquals(1, listaOffline.size)
        assertEquals("Enchufe suelto", listaOffline[0].titulo)

        // 3. Al volver la conexión, sincronizarPendientes sube el ticket y limpia la cola
        val ticketSincronizadoJson = """
            {
              "id": 30, "codigo": "MP-0030", "titulo": "Enchufe suelto",
              "descripcion": "Enchufe de pared sin tapa en sala 5",
              "categoria": {"id": 1, "nombre": "Electricidad"},
              "ubicacion": {"id": 2, "nombre": "Sala 5"},
              "detalleUbicacion": "Pared norte", "solicitanteId": 1, "solicitante": "Docente",
              "cargoSolicitante": "Profesor", "prioridad": null, "estado": "PENDIENTE",
              "responsableId": null, "responsable": null, "materiales": null,
              "fechaCreacion": "2026-12-14T02:00:00Z",
              "fechaAsignacion": null, "fechaSolucion": null, "fechaCierre": null
            }
        """.trimIndent()
        server.enqueue(MockResponse().setResponseCode(201).setBody(ticketSincronizadoJson))
        server.enqueue(MockResponse().setResponseCode(200).setBody("[$ticketSincronizadoJson]"))

        val listaOnline = repoOffline.listarTickets()
        assertEquals(0, fakeDao.listarPendientesSincronizar().size)
        assertEquals(1, listaOnline.size)
        assertEquals("MP-0030", listaOnline[0].codigo)
    }

    @Test
    fun listarTicketsYCatalogos_mapeoCorrecto() = runTest {
        server.enqueue(MockResponse().setResponseCode(200).setBody("""[{"id":1,"nombre":"Redes"}]"""))
        val categorias = repo.listarCategorias()
        assertEquals(1, categorias.size)
        assertEquals("Redes", categorias[0].nombre)

        server.enqueue(MockResponse().setResponseCode(200).setBody("""[{"id":2,"nombre":"Sala 1"}]"""))
        val ubicaciones = repo.listarUbicaciones()
        assertEquals(1, ubicaciones.size)

        server.enqueue(MockResponse().setResponseCode(200).setBody("""[{"id":4,"nombre":"Carlos","cargo":"Técnico"}]"""))
        val responsables = repo.listarResponsables()
        assertEquals(1, responsables.size)

        val ticketJson = """
            [{
              "id": 10,
              "codigo": "MP-0010",
              "titulo": "Switch sin luz",
              "descripcion": "Rack principal apagado",
              "categoria": {"id": 1, "nombre": "Redes"},
              "ubicacion": {"id": 1, "nombre": "Laboratorio"},
              "detalleUbicacion": null,
              "solicitanteId": 2,
              "solicitante": "Luis",
              "cargoSolicitante": "Inspector",
              "prioridad": "ALTA",
              "estado": "ASIGNADO",
              "responsableId": 4,
              "responsable": "Carlos",
              "materiales": null,
              "fechaCreacion": "2026-12-01T03:00:00Z",
              "fechaAsignacion": null,
              "fechaSolucion": null,
              "fechaCierre": null
            }]
        """.trimIndent()
        server.enqueue(MockResponse().setResponseCode(200).setBody(ticketJson))
        val lista = repo.listarTickets()
        assertEquals(1, lista.size)
        assertEquals("MP-0010", lista[0].codigo)
        assertEquals(Estado.ASIGNADO, Estado.valueOf(lista[0].estado))
        assertEquals(Prioridad.ALTA, Prioridad.valueOf(lista[0].prioridad!!))

        val detalleJson = """
            {
              "ticket": ${ticketJson.trim().removePrefix("[").removeSuffix("]")},
              "comentarios": [],
              "historial": []
            }
        """.trimIndent()
        server.enqueue(MockResponse().setResponseCode(200).setBody(detalleJson))
        val detalle = repo.obtenerDetalle(10L)
        assertEquals("MP-0010", detalle?.ticket?.codigo)
    }

    @Test
    fun flujoCompleto_estadosComentariosYEliminacion() = runTest {
        val okTicket = """
            {
              "id": 10, "codigo": "MP-0010", "titulo": "T", "descripcion": "Desc",
              "categoria": {"id": 1, "nombre": "C"}, "ubicacion": {"id": 1, "nombre": "U"},
              "detalleUbicacion": null, "solicitanteId": 1, "solicitante": "S", "cargoSolicitante": "C",
              "prioridad": "MEDIA", "estado": "EN_PROCESO", "responsableId": 2, "responsable": "R",
              "materiales": null, "fechaCreacion": "2026-12-01T03:00:00Z",
              "fechaAsignacion": null, "fechaSolucion": null, "fechaCierre": null
            }
        """.trimIndent()

        server.enqueue(MockResponse().setResponseCode(200).setBody(okTicket))
        assertNull(repo.guardarGestion(10L, 1L, "MEDIA", 2L, "ASIGNADO"))

        server.enqueue(MockResponse().setResponseCode(200).setBody(okTicket))
        assertTrue(repo.iniciarTicket(10L))

        server.enqueue(MockResponse().setResponseCode(200).setBody(okTicket))
        assertTrue(repo.solicitarMateriales(10L, "Cable UTP"))

        server.enqueue(MockResponse().setResponseCode(200).setBody(okTicket))
        assertTrue(repo.marcarSolucionado(10L, "Cable reemplazado"))

        server.enqueue(MockResponse().setResponseCode(200).setBody(okTicket))
        assertTrue(repo.confirmarSolucion(10L))

        server.enqueue(MockResponse().setResponseCode(201).setBody("""{"id":1,"autorId":1,"autor":"Admin","rol":"ADMINISTRADOR","texto":"OK","fecha":"2026-12-01T03:00:00Z"}"""))
        assertTrue(repo.agregarComentario(10L, "OK"))

        server.enqueue(MockResponse().setResponseCode(204))
        assertTrue(repo.eliminarTicket(10L))

        server.enqueue(MockResponse().setResponseCode(200).setBody("""[{"userId":1,"id":1,"title":"Aviso","body":"Mantenimiento"}]"""))
        val posts = repo.obtenerPostsExternos()
        assertEquals(1, posts.size)
        assertEquals("Aviso", posts[0].title)
    }

    @Test
    fun manejoErroresHTTP_yCancelarTicket() = runTest {
        assertNull(TokenManager.token)
        TokenManager.saveSession(
            "abc",
            com.example.mtickets.data.model.UsuarioDTO(1L, "Test", "Cargo", "a@b.cl", "ADMINISTRADOR", true)
        )
        assertEquals("abc", TokenManager.token)
        TokenManager.clearSession()
        assertNull(TokenManager.token)

        server.enqueue(MockResponse().setResponseCode(500))
        assertTrue(repo.listarResponsables().isEmpty())

        server.enqueue(MockResponse().setResponseCode(500))
        assertTrue(repo.listarCategorias().isEmpty())

        server.enqueue(MockResponse().setResponseCode(500))
        assertTrue(repo.listarUbicaciones().isEmpty())

        server.enqueue(MockResponse().setResponseCode(500))
        assertTrue(repo.listarTickets().isEmpty())

        server.enqueue(MockResponse().setResponseCode(404))
        assertNull(repo.obtenerDetalle(99L))

        server.enqueue(MockResponse().setResponseCode(400))
        assertTrue(repo.crearTicket("Titulo", "Descripcion larga", 1L, 1L, null).isFailure)

        server.enqueue(MockResponse().setResponseCode(400))
        assertEquals("Error al actualizar gestión (400)", repo.guardarGestion(10L, 1L, null, null, "ASIGNADO"))

        server.enqueue(MockResponse().setResponseCode(400))
        assertFalse(repo.iniciarTicket(10L))

        server.enqueue(MockResponse().setResponseCode(400))
        assertFalse(repo.solicitarMateriales(10L, "Cable"))

        server.enqueue(MockResponse().setResponseCode(400))
        assertFalse(repo.marcarSolucionado(10L, "Listo"))

        server.enqueue(MockResponse().setResponseCode(400))
        assertFalse(repo.confirmarSolucion(10L))

        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"id":10,"codigo":"MP-0010","titulo":"T","descripcion":"D","categoria":{"id":1,"nombre":"C"},"ubicacion":{"id":1,"nombre":"U"},"detalleUbicacion":null,"solicitanteId":1,"solicitante":"S","cargoSolicitante":"C","prioridad":null,"estado":"CANCELADO","responsableId":null,"responsable":null,"materiales":null,"fechaCreacion":"2026-12-01T03:00:00Z","fechaAsignacion":null,"fechaSolucion":null,"fechaCierre":null}"""))
        assertTrue(repo.cancelarTicket(10L, "Duplicado"))

        server.enqueue(MockResponse().setResponseCode(400))
        assertFalse(repo.cancelarTicket(10L, "Duplicado"))

        server.enqueue(MockResponse().setResponseCode(400))
        assertFalse(repo.eliminarTicket(10L))

        server.enqueue(MockResponse().setResponseCode(400))
        assertFalse(repo.agregarComentario(10L, "Hola"))

        server.enqueue(MockResponse().setResponseCode(500))
        assertTrue(repo.obtenerPostsExternos().isEmpty())
    }

    private class FakeTicketCacheDAO : TicketCacheDAO {
        private val items = mutableListOf<TicketCacheEntity>()
        private var nextId = 1

        override suspend fun guardarTodos(tickets: List<TicketCacheEntity>) {
            tickets.forEach { insertar(it) }
        }

        override suspend fun insertar(ticket: TicketCacheEntity): Long {
            val conId = if (ticket.localId == 0) ticket.copy(localId = nextId++) else ticket
            items.removeAll { it.localId == conId.localId }
            items.add(conId)
            return conId.localId.toLong()
        }

        override suspend fun listarTodos(): List<TicketCacheEntity> =
            items.sortedByDescending { it.localId }

        override suspend fun listarPendientesSincronizar(): List<TicketCacheEntity> =
            items.filter { it.pendienteSincronizar }

        override suspend fun limpiarSincronizados() {
            items.removeAll { !it.pendienteSincronizar }
        }

        override suspend fun eliminarPorLocalId(localId: Int) {
            items.removeAll { it.localId == localId }
        }
    }
}