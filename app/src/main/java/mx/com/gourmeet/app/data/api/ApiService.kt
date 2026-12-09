package mx.com.gourmeet.app.data.api
import  mx.com.gourmeet.app.data.models.*
import retrofit2.http.Body
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query
interface ApiService {
    @POST("usuario/RegistroUsuario.php")
    suspend fun registrarUsuario(
        @Body request: UsuarioRegistro
    ): AuthResponse
    @POST("usuario/login_usuario.php")
    suspend fun loginUsuario(
        @Body request: Login
    ): AuthResponse
    @POST("usuario/verificar_usuario.php")
    suspend fun verificarUsuario(
        @Body request: VerificarUsuario
    ): VerificarUsuarioResponse
    @POST("usuario/RegistroUsuarioGoogle.php")
    suspend fun registroGoogle(
        @Body request: RegistroGoogle
    ): AuthResponse
    @POST("usuario/login_google.php")
    suspend fun loginUsuarioGoogle(
        @Body request: LoginGoogle
    ): AuthResponse
    @GET("ingredientes/api_autocomplete_ingredientes.php")
    suspend fun autocompleteIngredientes(
        @Query("busqueda") busqueda: String
    ): BuscarIngredientesResponse
    @GET("recetas/api_autocomplete_recetas.php")
    suspend fun autocompleteRecetas(
        @Query("busqueda") busqueda: String
    ): BuscarRecetasResponse
    @POST("ingredientes/api_filtros_recetas.php")
    suspend fun getFiltrosRecetas(
        @Body request: FiltrosRecetasRequest
    ): FiltrosRecetasResponse
    @POST("recetas/api_filtros_recetas_nombre.php")
    suspend fun getFiltrosRecetasNombre(
        @Body request: FiltrosRecetasNombreRequest
    ): FiltrosRecetasResponse
    @POST("recetas/api_detalle_receta.php")
    suspend fun getDetalleReceta(
        @Body request: DetalleRecetaRequest
    ): DetalleRecetaResponse
    @POST("recetas/api_recetas_inicio.php")
    suspend fun getRecetasInicio(
        @Body request: RecetasInicioRequest
    ): FiltrosRecetasResponse
    @POST("recetas/comentar_calificar_receta_api.php")
    suspend fun comentarCalificarReceta(
        @Body request: ComentarCalificarRequest
    ): ComentarCalificarResponse
    @POST("recetas/obtener_mi_comentario_api.php")
    suspend fun obtenerMiComentario(
        @Body request: ObtenerMiComentarioRequest
    ): ObtenerMiComentarioResponse
    @POST("recetas/marcar_receta_terminada_api.php")
    suspend fun marcarRecetaTerminada(
        @Body request: MarcarRecetaTerminadaRequest
    ): MarcarRecetaTerminadaResponse
    @POST("recetas/verificar_receta_terminada_api.php")
    suspend fun verificarRecetaTerminada(
        @Body request: VerificarRecetaTerminadaRequest
    ): VerificarRecetaTerminadaResponse
    @POST("comentarios/listar_comentarios.php")
    suspend fun listarComentarios(
        @Body request: ListarComentariosRequest
    ): ListarComentariosResponse
    @POST("comentarios/reaccionar_comentario.php")
    suspend fun reaccionarComentario(
        @Body request: ReaccionComentarioRequest
    ): ReaccionComentarioResponse
    @POST("comentarios/responder_comentario.php")
    suspend fun responderComentario(
        @Body request: RespuestaComentarioRequest
    ): RespuestaComentarioResponse
    @POST("comentarios/eliminar_comentario.php")
    suspend fun eliminarComentario(
        @Body request: EliminarComentarioRequest
    ): EliminarComentarioResponse
    @POST("comentarios/reaccionar_comentario_respuesta.php")
    suspend fun reaccionarRespuesta(
        @Body request: ReaccionRespuestaRequest
    ): ReaccionRespuestaResponse
    @POST("recetas/reportar_receta_api.php")
    suspend fun reportarReceta(
        @Body request: ReportarRecetaRequest
    ): ReportarRecetaResponse
    @POST("colecciones/listar_mis_colecciones.php")
    suspend fun listarMisColecciones(
        @Body request: ListarColeccionesRequest
    ): ListarColeccionesResponse
    @POST("colecciones/listar_colecciones_con_recetas.php")
    suspend fun listarColeccionesConRecetas(
        @Body request: ListarColeccionesRecetasRequest
    ): ListarColeccionesRecetasResponse
    @POST("colecciones/crear_coleccion.php")
    suspend fun crearColeccion(
        @Body request: CrearColeccionRequest
    ): CrearColeccionResponse
    @POST("colecciones/buscar_contenido_coleccion.php")
    suspend fun buscarContenidoColeccion(
        @Body request: BuscarContenidoColeccionRequest
    ): BuscarContenidoColeccionResponse
    @POST("ingredientes/buscar_recetas_por_ingredientes.php")
    suspend fun buscarRecetasPorIngredientes(
        @Body request: BuscarRecetasPorIngredientesRequest
    ): BuscarRecetasPorIngredientesResponse
    @POST("colecciones/eliminar_coleccion.php")
    suspend fun eliminarColeccion(
        @Body request: EliminarColeccionRequest
    ): EliminarColeccionResponse
    @POST("colecciones/actualizar_coleccion.php")
    suspend fun actualizarColeccion(
        @Body request: ActualizarColeccionRequest
    ): ActualizarColeccionResponse
    @POST("colecciones/gestionar_favorito.php")
    suspend fun gestionarFavorito(
        @Body request: GestionarFavoritoRequest
    ): GestionarFavoritoResponse
    @POST("colecciones/verificar_favorito.php")
    suspend fun verificarFavorito(
        @Body request: VerificarFavoritoRequest
    ): VerificarFavoritoResponse
    @POST("colecciones/gestionar_receta_coleccion.php")
    suspend fun gestionarRecetaColeccion(
        @Body request: GestionarRecetaColeccionRequest
    ): GestionarRecetaColeccionResponse
    @POST("recetas_realizadas/listar_recetas_realizadas.php")
    suspend fun listarRecetasRealizadas(
        @Body request: RecetasRealizadasRequest
    ): RecetasRealizadasResponse
    @GET("proveedores/precios.php")
    suspend fun preciosProveedor(@Query("ID_PROVEEDOR") id: Int): PreciosProveedorResponse

    @POST("proveedores/reportar.php")
    suspend fun reportarProveedor(@Body datos: ReportarProveedorRequest): ReportarProveedorResponse

    @GET("proveedores/listar_proveedores.php")
    suspend fun listarProveedores(): ProveedoresResponse
    @GET("proveedores/detalle_proveedor.php")
    suspend fun obtenerDetalleProveedor(
        @Query("ID_PROVEEDOR") idProveedor: Int
    ): DetalleProveedorResponse
    @GET("proveedores/listar_recetas_proveedor.php")
    suspend fun listarRecetasProveedor(
        @Query("idProveedor") idProveedor: Int
    ): RecetasProveedorResponse
    @POST("colecciones/agregar_proveedor_coleccion.php")
    suspend fun crearProveedorColeccion(
        @Body datos: CrearColeccionProveedor
    ): CrearColeccionProveedorResponse
    @POST("colecciones/listar_colecciones_proveedores.php")
    suspend fun listarColeccionesProveedores(
        @Body datos: ConsultarColeccionesProveedor
    ): ListarColeccionesProveedoresResponse
    @POST("usuario/cambiar_nombre_usuario.php")
    suspend fun cambiarNombreUsuario(
        @Body datos: CambiarNombreRequest
    ): CambiarNombreResponse
    @POST("reportes/crear_reporte_problema.php")
    suspend fun crearReporteProblema(
        @Body request: ReporteProblemaRequest
    ): ReporteProblemaResponse
    @POST("alacena/crear_alacena.php")
    suspend fun crearAlacena(
        @Body request: CrearAlacenaRequest
    ): AlacenaResponse
    @POST("alacena/listar_alacenas.php")
    suspend fun listarAlacenas(
        @Body request: ListarAlacenasRequest
    ): ListaAlacenasResponse
    @POST("alacena/editar_alacena.php")
    suspend fun editarAlacena(
        @Body request: EditarAlacenaRequest
    ): AlacenaResponse
    @POST("alacena/eliminar_alacena.php")
    suspend fun eliminarAlacena(
        @Body request: EliminarAlacenaRequest
    ): AlacenaResponse
    @POST("alacena/guardar_ingrediente_alacena.php")
    suspend fun guardarIngredienteAlacena(
        @Body request: GuardarIngredienteAlacenaRequest
    ): GuardarIngredienteAlacenaResponse
    @POST("alacena/listar_ingredientes_alacena.php")
    suspend fun listarIngredientesAlacena(
        @Body request: ListarIngredientesAlacenaRequest
    ): ListarIngredientesAlacenaResponse
    @GET("ingredientes/obtener_clasificacion_ingrediente.php")
    suspend fun buscarIngredientesClasificacion(
        @Query("nombre") nombre: String
    ): IngredienteClasificacionResponse
    @FormUrlEncoded
    @POST("alacena/actualizar_estados.php")
    suspend fun actualizarEstadosAlacena(
        @Field("ALC_ID") alcId: Int
    ): ActualizarEstadosAlacenaResponse
    @POST("alacena/editar_ingrediente.php")
    suspend fun editarIngredienteAlacena(
        @Body request: GuardarIngredienteAlacenaRequest
    ): GuardarIngredienteAlacenaResponse
    @POST("alacena/eliminar_ingrediente.php")
    suspend fun eliminarIngredienteAlacena(
        @Body request: EliminarIngredienteAlacenaRequest
    ): GuardarIngredienteAlacenaResponse

    @POST("usuario/enviar_codigo_verificacion.php")
    suspend fun enviarCodigoVerificacion(
        @Body request: EnviarCodigoVerificacionRequest
    ): EnviarCodigoVerificacionResponse
    @POST("usuario/verificar_codigo_correo.php")
    suspend fun verificarCodigoCorreo(
        @Body request: VerificarCodigoCorreoRequest
    ): VerificarCodigoCorreoResponse
    @GET("hogar/obtener_hogar_usuario.php")
    suspend fun obtenerHogarUsuario(
        @Query("cli_id") cliId: Int
    ): HogarResponse
    @GET("hogar/buscar_usuarios.php")
    suspend fun buscarUsuariosHogar(
        @Query("busqueda") busqueda: String,@Query("cli_id") cliId: Int
    ): BuscarUsuariosResponse
    @FormUrlEncoded
    @POST("hogar/invitar_usuario.php")
    suspend fun invitarUsuarioHogar(
        @Field("hog_id") hogId: Int,
        @Field("cli_id_propietario") cliIdPropietario: Int,
        @Field("cli_id_invitado") cliIdInvitado: Int
    ): InvitarUsuarioResponse
    @POST("hogar/crear_hogar.php")
    suspend fun crearHogar(
        @Body request: CrearHogarRequest
    ): CrearHogarResponse


    @POST("hogar/agregar_usuario_hogar.php")
    suspend fun agregarUsuarioHogar(
        @Body request: AgregarUsuarioHogarRequest
    ): AgregarUsuarioHogarResponse


    @POST("hogar/crear_alacena_hogar.php")
    suspend fun crearAlacenaHogar(
        @Body request: CrearAlacenaHogarRequest
    ): CrearAlacenaHogarResponse

    @POST("hogar/agregar_miembros_sin_cuenta.php")
    suspend fun agregarMiembrosSinCuenta(
        @Body request: CrearMiembrosHogarRequest
    ): CrearMiembrosHogarResponse

    @POST("hogar/listar_miembros_hogar.php")
    suspend fun listarMiembrosHogar(
        @Body request: ListarMiembrosHogarRequest
    ): MiembroHogarResponse

    @POST("hogar/eliminar_miembro_hogar.php")
    suspend fun eliminarMiembroHogar(
        @Body request: EliminarMiembroHogarRequest
    ): EliminarMiembroHogarResponse
    @GET("hogar/obtener_alacena_hogar.php")
    suspend fun obtenerAlacenaHogar(
        @Query("HOG_ID") hogId: Int
    ): ObtenerAlacenaHogarResponse

    @POST("alacena/listar_ingredientes_alacena.php")
    suspend fun listarIngredientesAlacenaHogar(
        @Body request: ObtenerIngredientesAlacenaRequest
    ): IngredientesAlacenaResponse
    @POST("hogar/agregar_miembro_hogar.php")
    suspend fun agregarMiembroHogar(
        @Body request: AgregarMiembroHogarRequest
    ): AgregarMiembroHogarResponse

    @POST("notificaciones/notificaciones_usuarios.php")
    suspend fun listarNotificacionesUsuario(
        @Body request: NotificacionesUsuariosRequest
    ): NotificacionesUsuariosResponse

    @POST("notificaciones/marcar_notificacion_leida.php")
    suspend fun marcarNotificacionLeida(
        @Body request: MarcarNotificacionLeidaRequest
    ): MarcarNotificacionLeidaResponse

    @POST("notificaciones/aceptar_invitacion_hogar.php")
    suspend fun aceptarInvitacionHogar(
        @Body request: AceptarInvitacionHogarRequest
    ): AceptarInvitacionHogarResponse

    @POST("notificaciones/rechazar_invitacion_hogar.php")
    suspend fun rechazarInvitacionHogar(
        @Body request: RechazarInvitacionHogarRequest
    ): RechazarInvitacionHogarResponse
    @POST("planeador/obtener_o_crear_planeador.php")
    suspend fun obtenerOCrearPlaneador(
        @Body request: PlaneadorRequest
    ): PlaneadorResponse
    @POST("planeador/guardar_receta_planeador.php")
    suspend fun guardarRecetaPlaneador(
        @Body request: GuardarRecetaPlaneadorRequest
    ): GuardarRecetaPlaneadorResponse

    @POST("planeador/actualizar_hora_espacio.php")
    suspend fun actualizarHoraEspacio(
        @Body request: ActualizarHoraEspacioRequest
    ): ActualizarHoraEspacioResponse
    @POST("planeador/guardar_colacion.php")
    suspend fun guardarColacion(
        @Body request: GuardarColacionRequest
    ): GuardarColacionResponse
    @POST("planeador/eliminar_receta_espacio.php")
    suspend fun eliminarRecetaEspacio(
        @Body request: EliminarRecetaEspacioRequest
    ): EliminarRecetaEspacioResponse
    @POST("planeador/eliminar_ingrediente_espacio.php")
    suspend fun eliminarIngredienteEspacio(
        @Body request: EliminarIngredienteEspacioRequest
    ): EliminarIngredienteEspacioResponse
    @POST("planeador/actualizar_estado_dia.php")
    suspend fun actualizarEstadoDia(
        @Body request: ActualizarEstadoDiaRequest
    ): ActualizarEstadoDiaResponse
    @POST("hogar/buscar_integrantes_hogar.php")
    suspend fun buscarIntegrantesHogar(
        @Body request: BuscarIntegrantesHogarRequest
    ): BuscarIntegrantesHogarResponse
    @POST("planeador/asignar_cocinero.php")
    suspend fun asignarCocinero(
        @Body request: AsignarCocineroRequest
    ): AsignarCocineroResponse

    // =============================================
// LISTA DE COMPRAS
// =============================================

    @POST("listadecompras/obtener_o_crear_lista.php")
    suspend fun obtenerOCrearLista(
        @Body request: ListaCompraRequest
    ): ListaCompraResponse

    @POST("listadecompras/sincronizar_lista_compras.php")
    suspend fun sincronizarListaCompras(
        @Body request: ListaCompraRequest
    ): SincronizarListaResponse

    @POST("listadecompras/listar_ingredientes_lista.php")
    suspend fun listarIngredientesLista(
        @Body request: ListaCompraRequest
    ): ListarIngredientesListaResponse

    @POST("listadecompras/actualizar_estado_compra.php")
    suspend fun actualizarEstadoCompra(
        @Body request: ActualizarEstadoCompraRequest
    ): ActualizarEstadoCompraResponse

    @POST("listadecompras/eliminar_ingrediente_lista.php")
    suspend fun eliminarIngredienteLista(
        @Body request: EliminarIngredienteListaRequest
    ): EliminarIngredienteListaResponse

}