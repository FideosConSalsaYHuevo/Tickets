package com.example.mtickets

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.mtickets.data.DatosPrueba
import com.example.mtickets.data.TicketRepositorio
import com.example.mtickets.ui.componentes.BarraSuperior
import com.example.mtickets.ui.theme.MTicketsTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MTicketsTheme {
                PantallaLogin()
            }
        }
    }
}

@Composable
fun PantallaLogin() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repositorio = remember { TicketRepositorio() }

    var correo by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var mensajeExito by remember { mutableStateOf("") }
    var cargando by remember { mutableStateOf(false) }

    var mostrarRecuperar by remember { mutableStateOf(false) }
    var mostrarRegistro by remember { mutableStateOf(false) }
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        visible = true
    }

    Scaffold(
        topBar = { BarraSuperior("Tickets") }
    ) { innerPadding ->
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(animationSpec = tween(450)) + slideInVertically(
                initialOffsetY = { it / 10 },
                animationSpec = tween(450)
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.padding(bottom = 4.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        shadowElevation = 4.dp,
                        modifier = Modifier.size(60.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_launcher_foreground),
                                contentDescription = "Logo mTickets",
                                modifier = Modifier.size(56.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Solicitudes de mantención",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Escuela Escritora Marcela Paz",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                OutlinedTextField(
                    value = correo,
                    onValueChange = {
                        correo = it
                        error = ""
                        mensajeExito = ""
                    },
                    label = { Text("Correo electrónico") },
                    leadingIcon = {
                        Icon(Icons.Default.Email, contentDescription = null)
                    },
                    singleLine = true,
                    enabled = !cargando,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        error = ""
                        mensajeExito = ""
                    },
                    label = { Text("Contraseña") },
                    leadingIcon = {
                        Icon(Icons.Default.Lock, contentDescription = null)
                    },
                    singleLine = true,
                    enabled = !cargando,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )

                AnimatedVisibility(
                    visible = error.isNotEmpty(),
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Text(text = error, color = MaterialTheme.colorScheme.error)
                }

                AnimatedVisibility(
                    visible = mensajeExito.isNotEmpty(),
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Text(text = mensajeExito, color = MaterialTheme.colorScheme.primary)
                }

                Button(
                    onClick = {
                        scope.launch {
                            cargando = true
                            error = ""
                            mensajeExito = ""
                            val resultado = repositorio.login(correo.trim(), password)
                            cargando = false
                            resultado.onSuccess { loginResponse ->
                                val intent = Intent(context, ListaTicketsActivity::class.java)
                                intent.putExtra(EXTRA_USUARIO_ID, loginResponse.usuario.id.toInt())
                                context.startActivity(intent)
                                password = ""
                            }.onFailure { e ->
                                error = e.message ?: "Error al iniciar sesión"
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(),
                    enabled = !cargando && validarLogin(correo, password)
                ) {
                    if (cargando) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Conectando...")
                        }
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Login,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Ingresar")
                    }
                }

                OutlinedButton(
                    onClick = { mostrarRegistro = true },
                    enabled = !cargando,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.PersonAdd,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Crear cuenta nueva")
                }

                TextButton(
                    onClick = { mostrarRecuperar = true },
                    enabled = !cargando,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Icon(
                        imageVector = Icons.Default.LockReset,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("¿Olvidaste tu contraseña?")
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Usuarios de prueba (contraseña ${DatosPrueba.PASSWORD})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        DatosPrueba.usuariosDemo.forEach { demo ->
                            TextButton(
                                enabled = !cargando,
                                onClick = {
                                    correo = demo.correo
                                    password = demo.password
                                    error = ""
                                    mensajeExito = ""
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("${demo.rol.etiqueta}: ${demo.nombre} (${demo.correo})")
                            }
                        }
                    }
                }
            }
        }
    }

    if (mostrarRegistro) {
        DialogoRegistroUsuario(
            repositorio = repositorio,
            onDismiss = { mostrarRegistro = false },
            onRegistroExitoso = { loginResponse ->
                mostrarRegistro = false
                correo = loginResponse.usuario.correo
                password = ""
                error = ""
                val intent = Intent(context, ListaTicketsActivity::class.java)
                intent.putExtra(EXTRA_USUARIO_ID, loginResponse.usuario.id.toInt())
                context.startActivity(intent)
            }
        )
    }

    if (mostrarRecuperar) {
        DialogoRecuperarPassword(
            correoInicial = correo,
            repositorio = repositorio,
            onDismiss = { mostrarRecuperar = false },
            onPasswordActualizada = { correoActualizado ->
                correo = correoActualizado
                password = ""
                error = ""
                mensajeExito = "Contraseña actualizada. Ya puedes iniciar sesión."
                mostrarRecuperar = false
            }
        )
    }
}

@Composable
private fun DialogoRegistroUsuario(
    repositorio: TicketRepositorio,
    onDismiss: () -> Unit,
    onRegistroExitoso: (com.example.mtickets.data.model.LoginResponse) -> Unit
) {
    val scope = rememberCoroutineScope()
    var nombre by rememberSaveable { mutableStateOf("") }
    var cargo by rememberSaveable { mutableStateOf("") }
    var correoReg by rememberSaveable { mutableStateOf("") }
    var passwordReg by rememberSaveable { mutableStateOf("") }
    var procesando by remember { mutableStateOf(false) }
    var errorDialogo by remember { mutableStateOf("") }

    val formularioValido = nombre.trim().length >= 3 &&
            cargo.trim().length >= 2 &&
            correoReg.contains("@") &&
            passwordReg.length >= 6

    AlertDialog(
        onDismissRequest = { if (!procesando) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Default.PersonAdd,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("Crear cuenta de solicitante") },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .animateContentSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Regístrate con tus datos institucionales para reportar y hacer seguimiento a solicitudes de mantención.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = nombre,
                    onValueChange = { nombre = it; errorDialogo = "" },
                    label = { Text("Nombre completo") },
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                    singleLine = true,
                    enabled = !procesando,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = cargo,
                    onValueChange = { cargo = it; errorDialogo = "" },
                    label = { Text("Cargo (ej. Docente, Inspector)") },
                    leadingIcon = { Icon(Icons.Default.Work, contentDescription = null) },
                    singleLine = true,
                    enabled = !procesando,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = correoReg,
                    onValueChange = { correoReg = it; errorDialogo = "" },
                    label = { Text("Correo institucional") },
                    leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                    singleLine = true,
                    enabled = !procesando,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = passwordReg,
                    onValueChange = { passwordReg = it; errorDialogo = "" },
                    label = { Text("Contraseña (mín. 6 caracteres)") },
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                    singleLine = true,
                    enabled = !procesando,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )

                AnimatedVisibility(
                    visible = errorDialogo.isNotEmpty(),
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Text(
                        text = errorDialogo,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !procesando && formularioValido,
                onClick = {
                    scope.launch {
                        procesando = true
                        errorDialogo = ""
                        val res = repositorio.registrarUsuario(
                            nombre = nombre.trim(),
                            cargo = cargo.trim(),
                            correo = correoReg.trim(),
                            password = passwordReg
                        )
                        procesando = false
                        res.onSuccess { loginResponse ->
                            onRegistroExitoso(loginResponse)
                        }.onFailure { e ->
                            errorDialogo = e.message ?: "No se pudo registrar la cuenta"
                        }
                    }
                }
            ) {
                Text(if (procesando) "Creando..." else "Registrarme")
            }
        },
        dismissButton = {
            TextButton(
                enabled = !procesando,
                onClick = onDismiss
            ) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
private fun DialogoRecuperarPassword(
    correoInicial: String,
    repositorio: TicketRepositorio,
    onDismiss: () -> Unit,
    onPasswordActualizada: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var correoRec by rememberSaveable { mutableStateOf(correoInicial) }
    var codigo by rememberSaveable { mutableStateOf("") }
    var nuevaPassword by rememberSaveable { mutableStateOf("") }
    var pasoConfirmacion by rememberSaveable { mutableStateOf(false) }
    var codigoGeneradoInfo by rememberSaveable { mutableStateOf("") }
    var procesando by remember { mutableStateOf(false) }
    var errorDialogo by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { if (!procesando) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Default.LockReset,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(if (pasoConfirmacion) "Restablecer contraseña" else "Recuperar contraseña")
        },
        text = {
            Column(
                modifier = Modifier.animateContentSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AnimatedContent(
                    targetState = pasoConfirmacion,
                    transitionSpec = {
                        (slideInHorizontally { it / 3 } + fadeIn()) togetherWith
                                (slideOutHorizontally { -it / 3 } + fadeOut())
                    },
                    label = "PasoRecuperacion"
                ) { enConfirmacion ->
                    if (!enConfirmacion) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Ingresa el correo asociado a tu cuenta para generar un código de verificación.",
                                style = MaterialTheme.typography.bodySmall
                            )
                            OutlinedTextField(
                                value = correoRec,
                                onValueChange = { correoRec = it; errorDialogo = "" },
                                label = { Text("Correo electrónico") },
                                leadingIcon = {
                                    Icon(Icons.Default.Email, contentDescription = null)
                                },
                                singleLine = true,
                                enabled = !procesando,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (codigoGeneradoInfo.isNotEmpty()) {
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                                    )
                                ) {
                                    Text(
                                        text = "Código generado: $codigoGeneradoInfo (válido por 10 min)",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = codigo,
                                onValueChange = { codigo = it; errorDialogo = "" },
                                label = { Text("Código de 6 dígitos") },
                                singleLine = true,
                                enabled = !procesando,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = nuevaPassword,
                                onValueChange = { nuevaPassword = it; errorDialogo = "" },
                                label = { Text("Nueva contraseña (mín. 6 caracteres)") },
                                leadingIcon = {
                                    Icon(Icons.Default.Lock, contentDescription = null)
                                },
                                singleLine = true,
                                enabled = !procesando,
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = errorDialogo.isNotEmpty(),
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Text(
                        text = errorDialogo,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            if (!pasoConfirmacion) {
                TextButton(
                    enabled = !procesando && correoRec.contains("@"),
                    onClick = {
                        scope.launch {
                            procesando = true
                            errorDialogo = ""
                            val res = repositorio.solicitarRecuperacion(correoRec.trim())
                            procesando = false
                            res.onSuccess { data ->
                                codigoGeneradoInfo = data.codigoDemo
                                pasoConfirmacion = true
                            }.onFailure { e ->
                                errorDialogo = e.message ?: "Error al solicitar recuperación"
                            }
                        }
                    }
                ) {
                    Text(if (procesando) "Generando..." else "Enviar código")
                }
            } else {
                TextButton(
                    enabled = !procesando && codigo.trim().length == 6 && nuevaPassword.length >= 6,
                    onClick = {
                        scope.launch {
                            procesando = true
                            errorDialogo = ""
                            val res = repositorio.restablecerPassword(
                                correo = correoRec.trim(),
                                codigo = codigo.trim(),
                                nuevaPassword = nuevaPassword
                            )
                            procesando = false
                            res.onSuccess {
                                onPasswordActualizada(correoRec.trim())
                            }.onFailure { e ->
                                errorDialogo = e.message ?: "No se pudo cambiar la contraseña"
                            }
                        }
                    }
                ) {
                    Text(if (procesando) "Guardando..." else "Cambiar contraseña")
                }
            }
        },
        dismissButton = {
            TextButton(
                enabled = !procesando,
                onClick = onDismiss
            ) {
                Text("Cancelar")
            }
        }
    )
}

fun validarLogin(correo: String, password: String): Boolean {
    return correo.isNotBlank() &&
            correo.contains("@") &&
            password.isNotBlank() &&
            password.length >= 6
}