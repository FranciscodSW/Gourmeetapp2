# GourMeet Android · Cierre técnico y funcional

**21 de diciembre de 2026 · francisco · LISTO CON OBSERVACIONES**

## Resumen ejecutivo

Candidato para revisión en GitHub. Compilaron debug, las pruebas de Android y release. Pasaron 24 pruebas unitarias y siete instrumentadas por dispositivo. La tableta virtual y el teléfono conservaron sus sesiones independientes en HTTPS y rechazaron el acceso cruzado a la bandeja. Falta completar la regresión con escrituras coordinadas entre Android y WEB. Este dictamen no habilita publicación en Google Play.

## Validación final previa a GitHub · 21 de diciembre de 2026

**LISTO CON OBSERVACIONES.** Sin bloqueo de compilación o de selección de fuentes. Antes de compartir el repositorio, confirmar con el administrador las restricciones de las claves de cliente. Se mantienen los pendientes funcionales de la matriz para la siguiente etapa.

- Se clonó localmente francisco desde HEAD sin enlaces físicos. Sobre la copia limpia se trasladaron únicamente las 85 rutas de la lista. El contenido leído coincidió en las 85 antes de actualizar este informe. El índice original quedó intacto. Tanto el árbol original como la copia pasaron git diff --check.
- En la copia se ejecutó `gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest :app:assembleRelease --no-build-cache`. Resultado BUILD SUCCESSFUL en 1 min 23 s, 130 tareas ejecutadas. Los siete XML de JUnit suman 24 casos, ninguno omitido ni fallido. Se compiló el APK de instrumentación. Las ejecuciones en dispositivos descritas más adelante corresponden a la etapa previa.
- Se incluyeron `app/src/release/AndroidManifest.xml` y `app/src/release/java/mx/com/gourmeet/app/GourMeetProduccion.kt`. El manifiesto empaquetado selecciona GourMeetProduccion. AAPT2 confirmó HTTPS de producción, tráfico claro prohibido y el mismo booleano falso para el servicio AvisosFcm y la inicialización automática de mensajería.
- Se revisaron las 2 343 entradas del APK y se buscaron marcadores de desarrollo en DEX, recursos, XML, JSON, propiedades y bibliotecas nativas. No se detectaron el certificado de desarrollo, la dirección del emulador, las rutas locales de API, cuentas de ejemplo ni recursos de demostración. Dos referencias genéricas a 127.0.0.1 se localizaron mediante dexdump en AndroidX ConstraintLayout (Utils) y Guava (InetAddresses). No forman parte de la configuración HTTPS de GourMeet.
- SHA-256 del APK release sin firmar verificado en esta copia: `8B40AC7E2C158DD91B2CB9B73946023225CF890DC87532E07A63B572FC91F15D`.
- El certificado debug contiene un único bloque PEM CERTIFICATE, sin clave privada. El barrido dirigido de las 85 rutas identificó la misma clave de Maps en manifiesto y strings y la referencia de cliente de Facebook. No se detectaron nuevas credenciales privadas en los patrones revisados. Las direcciones ficticias detectadas están en androidTest. El archivo google-services.json procede de HEAD y queda fuera del cambio.
- **Control externo pendiente.** El repositorio no demuestra las restricciones activas en Google Cloud, Firebase o Meta. Verificar la restricción Android por paquete y huella de firma autorizada, limitar las API de cada clave a las necesarias y comprobar los identificadores de aplicación y hashes admitidos por Meta. No se consultaron consolas privadas ni se cambiaron claves, OAuth, firma o permisos.

## Estado de la rama

- HEAD y origin/francisco en `15f0421`, sin divergencia de commits. Índice vacío. Se proponen 44 modificaciones y 41 altas, incluido el reporte. Cero eliminaciones. El diff de archivos ya versionados suma 2 153 inserciones y 2 245 eliminaciones.
- El historial ya contiene la modernización de navegación, perfil e interfaz adaptativa (`15f0421`, 14 dic), seguridad (`4c6180e`, 4 dic), modo oscuro nativo (`718de91`, 1 dic), ajustes de proveedores (`3e35ec4`, 12 nov), acceso al planeador (`9ddbd28`, 7 nov) y compras/PDF (`cbf9b1b`, 2 oct). El historial explica el punto de partida. No se atribuyen todos esos cambios al próximo commit.

La etiqueta «base» indica archivos de contexto sin cambios. Las evidencias por módulo incluyen pruebas anteriores. La matriz de cierre identifica las ejecutadas en esta intervención.

## Correcciones de cierre

- La regla global `release/` ocultaba el manifiesto y el inicializador de producción. Se exceptuó `app/src/release/` en .gitignore. Ambos archivos se incluyen expresamente. Se siguen excluyendo las salidas de compilación.
- GourMeetLocal elige el host según el dispositivo. ApiClient limita las excepciones a debug. Se acotó la confianza del certificado público a ambos hosts locales y se amplió EntornoLocalTest para comprobar el destino y el rechazo entre cuentas.
- Se retiraron trazas de perfil, ubicación, consultas, voz y cargas completas de Login, Menu_principal_free, MiHogarActivity, DetalleRecetaFragment y SesionUsuario. Se conservaron autenticación, firma, versiones, Google Sign-In y configuración de Firebase.
- El punto del perfil y la cifra inferior comparten el estado de no leídas. Los tintes de Hogar, el cursor y los colores del buscador ya estaban en el árbol de trabajo. La fila de miembros reserva espacio para eliminar. Falta comprobar nombres extremos y fuentes ampliadas.

## Avances funcionales y técnicos

### 1. Interfaz e identidad visual

Se reutilizan las tarjetas y la tipografía de GourMeet, el azul #177AFF y colores semánticos para texto, superficies, foco y estados. Se ajustaron las superficies de avisos y la visibilidad de iconos de Hogar.

**Archivos** · [Menu_principal_free.kt](app/src/main/java/mx/com/gourmeet/app/Menu_principal_free.kt), [activity_menu_principal_free.xml](app/src/main/res/layout/activity_menu_principal_free.xml), [item_nueva_notifica.xml](app/src/main/res/layout/item_nueva_notifica.xml), [item_receta_new.xml](app/src/main/res/layout/item_receta_new.xml), [bg_contador_perfil.xml](app/src/main/res/drawable/bg_contador_perfil.xml), [bg_tarjeta_aviso.xml](app/src/main/res/drawable/bg_tarjeta_aviso.xml), [cursor_hogar.xml](app/src/main/res/drawable/cursor_hogar.xml), [punto_aviso.xml](app/src/main/res/drawable/punto_aviso.xml), [base/colors.xml](app/src/main/res/values/colors.xml), [base/colors.xml](app/src/main/res/values-night/colors.xml)

**Evidencia** · Capturas en teléfono de inicio, menú, buscador de integrantes y hogar.

**Pendiente** · Revisar recortes, contraste y nombres largos con fuente ampliada y TalkBack.

### 2. Teléfonos y tabletas

Registro utiliza dimensiones por ancho. El detalle comparte contenido y tiene una cabecera alternativa para ventanas amplias. Las variantes por ancho disponible y ancho mínimo tienen efectos distintos al redimensionar. Bienvenida y navegación adaptativa tienen trabajo previo ya versionado.

**Archivos** · [activity_mapa.xml](app/src/main/res/layout/activity_mapa.xml), [activity_registro.xml](app/src/main/res/layout/activity_registro.xml), [dialog_avatar.xml](app/src/main/res/layout/dialog_avatar.xml), [dialog_registro_exitoso.xml](app/src/main/res/layout/dialog_registro_exitoso.xml), [fragment_detalle_receta.xml](app/src/main/res/layout/fragment_detalle_receta.xml), [layout-sw600dp/detalle_receta_contenido.xml](app/src/main/res/layout-sw600dp/detalle_receta_contenido.xml), [layout-w600dp/detalle_receta_superior.xml](app/src/main/res/layout-w600dp/detalle_receta_superior.xml), [layout/detalle_receta_contenido.xml](app/src/main/res/layout/detalle_receta_contenido.xml), [layout/detalle_receta_superior.xml](app/src/main/res/layout/detalle_receta_superior.xml), [values-sw600dp/detalle_receta.xml](app/src/main/res/values-sw600dp/detalle_receta.xml), [values-w600dp/registro.xml](app/src/main/res/values-w600dp/registro.xml), [values-w840dp/detalle_receta.xml](app/src/main/res/values-w840dp/detalle_receta.xml), [detalle_receta.xml](app/src/main/res/values/detalle_receta.xml), [registro.xml](app/src/main/res/values/registro.xml)

**Evidencia** · Hubo pruebas de vistas en Pixel Tablet y teléfono. La última ejecución comprobó sesiones autenticadas en ambos dispositivos.

**Pendiente** · Validar pantalla dividida, rotaciones, teclado, recortes y ventanas de 600 y 840 dp. No se probó una tableta física.

### 3. Modo claro y oscuro

La base de temas y colores diurnos y nocturnos pertenece al historial. Las vistas modificadas consumen los recursos gm_* y no introducen selector de apariencia.

**Archivos** · [base/colors.xml](app/src/main/res/values/colors.xml), [base/colors.xml](app/src/main/res/values-night/colors.xml), [base/themes.xml](app/src/main/res/values/themes.xml), [base/themes.xml](app/src/main/res/values-night/themes.xml), [activity_menu_principal_free.xml](app/src/main/res/layout/activity_menu_principal_free.xml), [item_agregar_hogar.xml](app/src/main/res/layout/item_agregar_hogar.xml), [item_nueva_notifica.xml](app/src/main/res/layout/item_nueva_notifica.xml), [strings.xml](app/src/main/res/values/strings.xml)

**Evidencia** · Prueba de vistas con ambos temas y capturas de Hogar en el teléfono.

**Pendiente** · Completar la matriz por pantalla y comprobar contraste de controles deshabilitados, diálogos y barras del sistema.

### 4. Navegación, perfil y salida

Se mantienen los cinco accesos flotantes y el perfil adaptativo. Se añadió confirmación de salida en Inicio mediante finishAffinity, sin borrar la sesión. El menú ofrece acceso a Notificaciones.

**Archivos** · [Menu_principal_free.kt](app/src/main/java/mx/com/gourmeet/app/Menu_principal_free.kt), [activity_menu_principal_free.xml](app/src/main/res/layout/activity_menu_principal_free.xml), [strings.xml](app/src/main/res/values/strings.xml), [AvatarUsuario.kt](app/src/main/java/mx/com/gourmeet/app/AvatarUsuario.kt)

**Evidencia** · Apertura de perfil, regreso desde detalle, Alacena, Planeador y Proveedores en teléfono.

**Pendiente** · Repetir Atrás en diálogos y selector, cancelar y confirmar salida con navegación por gestos y tres botones.

### 5. Registro tradicional, ubicación e ingreso

Se distinguen errores de comunicación, rechazo y alta incompleta. La confirmación exige success e identificador válido. Se reutiliza el login tradicional, se ajusta el mapa y se adapta la pantalla de agradecimiento.

**Archivos** · [Login.kt](app/src/main/java/mx/com/gourmeet/app/Login.kt), [MapaSeleccionActivity.kt](app/src/main/java/mx/com/gourmeet/app/MapaSeleccionActivity.kt), [Registro.kt](app/src/main/java/mx/com/gourmeet/app/Registro.kt), [UsuarioRegistro.kt](app/src/main/java/mx/com/gourmeet/app/data/models/UsuarioRegistro.kt), [activity_mapa.xml](app/src/main/res/layout/activity_mapa.xml), [activity_registro.xml](app/src/main/res/layout/activity_registro.xml), [dialog_avatar.xml](app/src/main/res/layout/dialog_avatar.xml), [dialog_registro_exitoso.xml](app/src/main/res/layout/dialog_registro_exitoso.xml), [RegistroTradicional.kt](app/src/main/java/mx/com/gourmeet/app/RegistroTradicional.kt), [values-w600dp/registro.xml](app/src/main/res/values-w600dp/registro.xml), [registro.xml](app/src/main/res/values/registro.xml), [RegistroTradicionalTest.kt](app/src/test/java/mx/com/gourmeet/app/RegistroTradicionalTest.kt)

**Evidencia** · Seis pruebas unitarias de registro. Acceso real con cuentas ficticias existentes.

**Pendiente** · Realizar un alta completa con código, avatar, edad, mapa y recuperación ante interrupción. El acceso con cuentas existentes no demuestra un alta nueva.

### 6. Avatares y perfil

La resolución de imágenes se centraliza en AvatarUsuario y se reutiliza en perfil, comentarios, respuestas y miembros. Admite alternativa predeterminada.

**Archivos** · [ComentarioAdapter.kt](app/src/main/java/mx/com/gourmeet/app/ComentarioAdapter.kt), [Login.kt](app/src/main/java/mx/com/gourmeet/app/Login.kt), [Menu_principal_free.kt](app/src/main/java/mx/com/gourmeet/app/Menu_principal_free.kt), [MiembrosHogarAdapter.kt](app/src/main/java/mx/com/gourmeet/app/MiembrosHogarAdapter.kt), [NotificacionesAdapter.kt](app/src/main/java/mx/com/gourmeet/app/NotificacionesAdapter.kt), [Registro.kt](app/src/main/java/mx/com/gourmeet/app/Registro.kt), [RespuestaAdapter.kt](app/src/main/java/mx/com/gourmeet/app/RespuestaAdapter.kt), [UsuariosBusquedaAdapter.kt](app/src/main/java/mx/com/gourmeet/app/UsuariosBusquedaAdapter.kt), [AvatarUsuario.kt](app/src/main/java/mx/com/gourmeet/app/AvatarUsuario.kt), [AvatarUsuarioTest.kt](app/src/test/java/mx/com/gourmeet/app/AvatarUsuarioTest.kt), [SesionUsuario.kt](app/src/main/java/mx/com/gourmeet/app/SesionUsuario.kt)

**Evidencia** · Dos pruebas unitarias de avatar y comprobación de identidad de perfil al cambiar de cuenta.

**Pendiente** · Comprobar fotografía remota no disponible, avatar nuevo después de registro y persistencia en tableta.

### 7. Sesión móvil y seguridad

Retrofit comparte OkHttp y CookieJar. Se valida origen HTTPS, dominio, ruta, Secure, HttpOnly, caducidad y cuenta. La cookie se cifra con Android Keystore y AES-GCM en noBackupFilesDir con el origen como dato autenticado. Las respuestas 401 de recursos protegidos retiran la sesión. Se distinguen 403 y 409. El perfil local no acredita la identidad del servidor.

**Archivos** · [ApiClient.kt](app/src/main/java/mx/com/gourmeet/app/data/api/ApiClient.kt), [ApiService.kt](app/src/main/java/mx/com/gourmeet/app/data/api/ApiService.kt), [AndroidManifest.xml](app/src/debug/AndroidManifest.xml), [GourMeetLocal.kt](app/src/debug/java/mx/com/gourmeet/app/GourMeetLocal.kt), [network_security_config.xml](app/src/debug/res/xml/network_security_config.xml), [SesionMovil.kt](app/src/main/java/mx/com/gourmeet/app/data/api/SesionMovil.kt), [RespuestaSalida.kt](app/src/main/java/mx/com/gourmeet/app/data/models/RespuestaSalida.kt), [release/AndroidManifest.xml](app/src/release/AndroidManifest.xml), [release/GourMeetProduccion.kt](app/src/release/java/mx/com/gourmeet/app/GourMeetProduccion.kt), [SesionUsuario.kt](app/src/main/java/mx/com/gourmeet/app/SesionUsuario.kt)

**Evidencia** · Se observó 401 anónimo. B inició sesión, reabrió la app, cerró sesión, cambió a C y volvió a B en el entorno de 3001.

**Pendiente** · Probar rotación de cookie, cierre sin red, vencimiento concurrente y aislamiento de cachés. Confirmar que producción implementa el contrato móvil antes de distribuir.

### 8. Buscador y secciones dinámicas

Inicio comparte adaptadores de recetas y distingue secciones sin resultados de secciones contraídas. Las vacías no reservan el encabezado. Se mantienen las consultas por nombre e ingredientes.

**Archivos** · [AdapterResultados.kt](app/src/main/java/mx/com/gourmeet/app/AdapterResultados.kt), [CoincidenciaAdapter.kt](app/src/main/java/mx/com/gourmeet/app/CoincidenciaAdapter.kt), [Menu_principal_free.kt](app/src/main/java/mx/com/gourmeet/app/Menu_principal_free.kt), [ApiService.kt](app/src/main/java/mx/com/gourmeet/app/data/api/ApiService.kt), [activity_menu_principal_free.xml](app/src/main/res/layout/activity_menu_principal_free.xml), [item_receta_new.xml](app/src/main/res/layout/item_receta_new.xml), [EntornoLocalTest.kt](app/src/androidTest/java/mx/com/gourmeet/app/EntornoLocalTest.kt), [SeccionesInicioTest.kt](app/src/androidTest/java/mx/com/gourmeet/app/SeccionesInicioTest.kt)

**Evidencia** · Se consultaron recetas e ingredientes por HTTPS y se abrió el detalle. SeccionesInicioTest pasó en ambos dispositivos.

**Pendiente** · Probar carga lenta, errores, secciones vacías y recuperación de posiciones después de rotar.

### 9. Filtros y categorías

El panel horizontal encima del buscador sustituye la fila superior. La categoría y el modo Recetas/Ingredientes se mantienen separados.

**Archivos** · [Menu_principal_free.kt](app/src/main/java/mx/com/gourmeet/app/Menu_principal_free.kt), [activity_menu_principal_free.xml](app/src/main/res/layout/activity_menu_principal_free.xml), [strings.xml](app/src/main/res/values/strings.xml)

**Evidencia** · Se abrió y cerró el selector en teléfono.

**Pendiente** · Recorrer todas las categorías, restablecer Todas, alternar modos y validar resultados y filtros avanzados.

### 10. Detalle y Completa tu comida

Se normalizan acentos y mayúsculas, se filtran conectores y se priorizan coincidencias por nombre. Se excluyen la receta actual y duplicados. Máximo de diez resultados con hasta tres términos de búsqueda. No se añadió el relleno aleatorio cancelado.

**Archivos** · [DetalleRecetaFragment.kt](app/src/main/java/mx/com/gourmeet/app/DetalleRecetaFragment.kt), [ApiService.kt](app/src/main/java/mx/com/gourmeet/app/data/api/ApiService.kt), [fragment_detalle_receta.xml](app/src/main/res/layout/fragment_detalle_receta.xml), [RecetasRelacionadasLocalTest.kt](app/src/androidTest/java/mx/com/gourmeet/app/RecetasRelacionadasLocalTest.kt), [RecetasRelacionadas.kt](app/src/main/java/mx/com/gourmeet/app/RecetasRelacionadas.kt), [layout-sw600dp/detalle_receta_contenido.xml](app/src/main/res/layout-sw600dp/detalle_receta_contenido.xml), [layout-w600dp/detalle_receta_superior.xml](app/src/main/res/layout-w600dp/detalle_receta_superior.xml), [layout/detalle_receta_contenido.xml](app/src/main/res/layout/detalle_receta_contenido.xml), [layout/detalle_receta_superior.xml](app/src/main/res/layout/detalle_receta_superior.xml), [values-sw600dp/detalle_receta.xml](app/src/main/res/values-sw600dp/detalle_receta.xml), [values-w840dp/detalle_receta.xml](app/src/main/res/values-w840dp/detalle_receta.xml), [detalle_receta.xml](app/src/main/res/values/detalle_receta.xml), [RecetasRelacionadasTest.kt](app/src/test/java/mx/com/gourmeet/app/RecetasRelacionadasTest.kt)

**Evidencia** · Cuatro pruebas unitarias, prueba instrumentada de catálogo y apertura del detalle en teléfono.

**Pendiente** · Validar encadenamiento entre detalles, errores, preparación, voz, TTS, favoritos, comentarios, compartir y planeador en ambas orientaciones.

### 11. Cocina con tu alacena

Selecciona una alacena autorizada, compara conjuntos de ING_ID, excluye coincidencias nulas y deduplica por REC_ID. Ordena por cobertura y calcula el porcentaje entero. El 100 % refleja presencia de ingredientes, no cantidades.

**Archivos** · [AdapterResultados.kt](app/src/main/java/mx/com/gourmeet/app/AdapterResultados.kt), [CoincidenciaAdapter.kt](app/src/main/java/mx/com/gourmeet/app/CoincidenciaAdapter.kt), [Menu_principal_free.kt](app/src/main/java/mx/com/gourmeet/app/Menu_principal_free.kt), [ApiService.kt](app/src/main/java/mx/com/gourmeet/app/data/api/ApiService.kt), [activity_menu_principal_free.xml](app/src/main/res/layout/activity_menu_principal_free.xml), [CocinaAlacenaLocalTest.kt](app/src/androidTest/java/mx/com/gourmeet/app/CocinaAlacenaLocalTest.kt), [CocinaAlacena.kt](app/src/main/java/mx/com/gourmeet/app/CocinaAlacena.kt), [CocinaAlacenaTest.kt](app/src/test/java/mx/com/gourmeet/app/CocinaAlacenaTest.kt)

**Evidencia** · Cuatro pruebas unitarias. CocinaAlacenaLocalTest combina consultas reales con ingredientes de prueba en memoria para ejercitar el carrusel.

**Pendiente** · Comprobar actualización tras altas, bajas, cambio de hogar y cambio de cuenta sin recargar al contraer.

### 12. Administración de hogares e integrantes

Se reutilizan el buscador y la selección de personas. Se corrigieron colores de calendario, despensa, lupa, texto, pista y cursor. Se reservó espacio entre nombres largos y la acción de retirar.

**Archivos** · [MiHogarActivity.kt](app/src/main/java/mx/com/gourmeet/app/MiHogarActivity.kt), [MiembrosHogarAdapter.kt](app/src/main/java/mx/com/gourmeet/app/MiembrosHogarAdapter.kt), [UsuariosBusquedaAdapter.kt](app/src/main/java/mx/com/gourmeet/app/UsuariosBusquedaAdapter.kt), [ApiService.kt](app/src/main/java/mx/com/gourmeet/app/data/api/ApiService.kt), [AgregarMiembroHogarResponse.kt](app/src/main/java/mx/com/gourmeet/app/data/models/AgregarMiembroHogarResponse.kt), [MiembroHogarResponse.kt](app/src/main/java/mx/com/gourmeet/app/data/models/MiembroHogarResponse.kt), [activity_mi_hogar.xml](app/src/main/res/layout/activity_mi_hogar.xml), [dialog_buscar_nuevos_usuarios.xml](app/src/main/res/layout/dialog_buscar_nuevos_usuarios.xml), [item_agregar_hogar.xml](app/src/main/res/layout/item_agregar_hogar.xml), [item_estado_de_invitacion.xml](app/src/main/res/layout/item_estado_de_invitacion.xml), [cursor_hogar.xml](app/src/main/res/drawable/cursor_hogar.xml)

**Evidencia** · Consulta del hogar, integrantes y búsqueda de la cuenta D desde B. Capturas de las vistas en ambos temas.

**Pendiente** · Probar alta de hogar, miembros sin cuenta, nombres largos y controles de propietario, administrador y miembro.

### 13. Invitaciones y respuestas

El cliente consulta el estado del servidor y condiciona las acciones a PUEDE_RESPONDER. La respuesta exige confirmación y se actualiza la bandeja. Leer no resuelve una invitación.

**Archivos** · [Menu_principal_free.kt](app/src/main/java/mx/com/gourmeet/app/Menu_principal_free.kt), [MiHogarActivity.kt](app/src/main/java/mx/com/gourmeet/app/MiHogarActivity.kt), [NotificacionVisual.kt](app/src/main/java/mx/com/gourmeet/app/NotificacionVisual.kt), [NotificacionesAdapter.kt](app/src/main/java/mx/com/gourmeet/app/NotificacionesAdapter.kt), [ApiService.kt](app/src/main/java/mx/com/gourmeet/app/data/api/ApiService.kt), [AgregarMiembroHogarResponse.kt](app/src/main/java/mx/com/gourmeet/app/data/models/AgregarMiembroHogarResponse.kt), [MiembroHogarResponse.kt](app/src/main/java/mx/com/gourmeet/app/data/models/MiembroHogarResponse.kt), [NotificacionesUsuariosResponse.kt](app/src/main/java/mx/com/gourmeet/app/data/models/NotificacionesUsuariosResponse.kt), [item_nueva_notifica.xml](app/src/main/res/layout/item_nueva_notifica.xml), [HogaresHttpsTest.kt](app/src/androidTest/java/mx/com/gourmeet/app/HogaresHttpsTest.kt)

**Evidencia** · Se observó una invitación pendiente, se marcó como leída y se canceló la confirmación de rechazo.

**Pendiente** · Validar envío, doble pulsación, conflicto 409, aceptación, rechazo, cambios de miembros y respuesta al remitente con dos cuentas aisladas. HogaresHttpsTest puede escribir y no se ejecutó en este cierre.

### 14. Notificaciones internas

Se vaciaron los recursos de demostración. La bandeja autenticada usa Todas, Actividad y Sistema, con invitaciones y respuestas en Sistema. Hay estados de carga, error y vacío, avatar, fecha y estado de respuesta.

**Archivos** · [notificaciones_demo.json](app/src/debug/res/raw/notificaciones_demo.json), [notificaciones_demo.xml](app/src/debug/res/values/notificaciones_demo.xml), [Menu_principal_free.kt](app/src/main/java/mx/com/gourmeet/app/Menu_principal_free.kt), [NotificacionVisual.kt](app/src/main/java/mx/com/gourmeet/app/NotificacionVisual.kt), [NotificacionesAdapter.kt](app/src/main/java/mx/com/gourmeet/app/NotificacionesAdapter.kt), [ApiService.kt](app/src/main/java/mx/com/gourmeet/app/data/api/ApiService.kt), [NotificacionesUsuariosRequest.kt](app/src/main/java/mx/com/gourmeet/app/data/models/NotificacionesUsuariosRequest.kt), [NotificacionesUsuariosResponse.kt](app/src/main/java/mx/com/gourmeet/app/data/models/NotificacionesUsuariosResponse.kt), [dialog_mostrar_notificaciones_usuario.xml](app/src/main/res/layout/dialog_mostrar_notificaciones_usuario.xml), [item_nueva_notifica.xml](app/src/main/res/layout/item_nueva_notifica.xml), [notificaciones_demo.xml](app/src/main/res/values/notificaciones_demo.xml), [strings.xml](app/src/main/res/values/strings.xml), [NotificacionVisualTest.kt](app/src/test/java/mx/com/gourmeet/app/NotificacionVisualTest.kt)

**Evidencia** · Dos pruebas unitarias de presentación. Consulta y vista real de Sistema en teléfono.

**Pendiente** · Validar recuperación de red y posibles cambios de paginación. El cliente comprueba que el total suministrado coincida con las filas recibidas.

### 15. Indicadores rojos

El contador del perfil y el punto de 9 dp junto al título comparten los NOT_ID distintos sin leer. Se ocultan a cero y se limita el número a 99+. El refresco de 90 segundos se detiene al pausar la pantalla.

**Archivos** · [Menu_principal_free.kt](app/src/main/java/mx/com/gourmeet/app/Menu_principal_free.kt), [activity_menu_principal_free.xml](app/src/main/res/layout/activity_menu_principal_free.xml), [IndicadoresHogarTest.kt](app/src/androidTest/java/mx/com/gourmeet/app/IndicadoresHogarTest.kt), [AvisosFcm.kt](app/src/main/java/mx/com/gourmeet/app/AvisosFcm.kt), [bg_contador_perfil.xml](app/src/main/res/drawable/bg_contador_perfil.xml), [punto_aviso.xml](app/src/main/res/drawable/punto_aviso.xml), [ContadorAvisosTest.kt](app/src/test/java/mx/com/gourmeet/app/ContadorAvisosTest.kt)

**Evidencia** · Cinco pruebas unitarias del contador, vistas instrumentadas con datos simulados y desaparición real del contador al leer un aviso.

**Pendiente** · Probar múltiples avisos, 99+ reales, caducidad y actualizaciones concurrentes entre Android y WEB.

### 16. Alacena, Planeador y Lista de compras

Se usa la sesión común en las rutas protegidas y se maneja su vencimiento. Se conservan los módulos existentes y el flujo de navegación. No hay una reimplementación de sus adaptadores internos ni de PDF en este cambio.

**Archivos** · [Menu_principal_free.kt](app/src/main/java/mx/com/gourmeet/app/Menu_principal_free.kt), [ApiClient.kt](app/src/main/java/mx/com/gourmeet/app/data/api/ApiClient.kt), [ApiService.kt](app/src/main/java/mx/com/gourmeet/app/data/api/ApiService.kt), [CocinaAlacenaLocalTest.kt](app/src/androidTest/java/mx/com/gourmeet/app/CocinaAlacenaLocalTest.kt), [CocinaAlacena.kt](app/src/main/java/mx/com/gourmeet/app/CocinaAlacena.kt)

**Evidencia** · Se consultaron alacenas y se abrieron Planeador y Lista de compras en el teléfono.

**Pendiente** · Validar edición personal y compartida, colaciones, fechas, asignación de cocineros, compras, aislamiento por hogar y permisos con WEB.

### 17. Proveedores

Se conservan las tarjetas reutilizadas, el panel de proveedores y la sección horizontal de Inicio. El acceso forma parte de la barra flotante.

**Archivos** · [Menu_principal_free.kt](app/src/main/java/mx/com/gourmeet/app/Menu_principal_free.kt), [activity_menu_principal_free.xml](app/src/main/res/layout/activity_menu_principal_free.xml)

**Evidencia** · Apertura del panel en el teléfono y captura.

**Pendiente** · Validar distancia, detalle, desplazamiento horizontal, filtros, mapa y colecciones.

### 18. Firebase Cloud Messaging

Se conserva el servicio, el canal Sistema, el manejo de token y vínculo, el aviso genérico y la navegación a Sistema. La bandera gm_push_habilitado está en false. Desactiva el servicio y la inicialización automática. La ruta desactivada intenta retirar un vínculo anterior sin registrar tokens nuevos.

**Archivos** · [build.gradle.kts](app/build.gradle.kts), [AndroidManifest.xml](app/src/main/AndroidManifest.xml), [Menu_principal_free.kt](app/src/main/java/mx/com/gourmeet/app/Menu_principal_free.kt), [ApiClient.kt](app/src/main/java/mx/com/gourmeet/app/data/api/ApiClient.kt), [ApiService.kt](app/src/main/java/mx/com/gourmeet/app/data/api/ApiService.kt), [AvisosFcm.kt](app/src/main/java/mx/com/gourmeet/app/AvisosFcm.kt), [SesionMovil.kt](app/src/main/java/mx/com/gourmeet/app/data/api/SesionMovil.kt), [RespuestaFcm.kt](app/src/main/java/mx/com/gourmeet/app/data/models/RespuestaFcm.kt), [configuracion_push.xml](app/src/main/res/values/configuracion_push.xml)

**Evidencia** · Se observó permiso concedido y canal en ambos dispositivos en la etapa de preparación. Se comprobó false en el APK release. El entorno actual usa exclusivamente 3001 para las API locales.

**Pendiente** · No hay validación integral de tokens, asociación, validate_only, entrega, deduplicación o cambio de cuenta push. No activar el despachador. Mantener la prueba FCM fuera de este cierre.


## Matriz de validación

| Prueba | Resultado | Alcance |
|---|---|---|
| Gradle | Aprobada | assembleDebug, assembleRelease, testDebugUnitTest y assembleDebugAndroidTest. Release sin firma de distribución. |
| JVM | Aprobada | 24 casos en siete suites, incluido el ejemplo. Cero errores, fallos y omisiones. |
| Instalación y ejecución | Aprobada | Mismo APK y APK de pruebas instalados con -r. Siete casos por dispositivo en la ejecución final, sin sumar repeticiones. |
| HTTPS y sesión | Aprobada | Anónimo 401. Acceso manual con A en Pixel Tablet y B en teléfono desde bienvenida. No se detectó una sesión anterior utilizable al entrar. Sesiones válidas tras reinicio de la aplicación. Consulta cruzada de avisos rechazada con 403 en ambos sentidos. |
| Consultas reales | Aprobadas en el alcance probado | Catálogo de recetas e ingredientes, relacionadas, bandeja, hogar y alacenas. La consulta de integrantes depende de disponer de hogar. No acredita permisos de escritura. |
| Componentes | Aprobadas con datos controlados | ExampleInstrumentedTest, SeccionesInicioTest, IndicadoresHogarTest, RecetasRelacionadasLocalTest, CocinaAlacenaLocalTest y dos casos de EntornoLocalTest. El carrusel de alacena usa también ingredientes en memoria. Los estados de indicadores instrumentados son simulados. |
| Interfaz real | Parcial | Capturas de ambos equipos en claro y oscuro. Se observó cifra en A y ausencia en B. Se restauró el modo claro. Sin validación exhaustiva de rotaciones, nombres largos o accesibilidad. |
| Registro, filtros, proveedores, detalle y cierre de sesión | Parcial | Se mantienen las evidencias anteriores por módulo. Quedan el alta real completa, todas las categorías, acciones de detalle y repetir el ciclo completo de salida y cambio de usuario en ambos equipos. |
| Hogares y avisos | Pendiente integral | HogaresHttpsTest fija el hogar 31 y puede escribir. No se ejecutó contra recursos de titularidad sin confirmar. Preparar hogar ficticio y destinatarios disponibles para envío, duplicados, lectura, aceptación, rechazo, respuesta, personas sin cuenta y roles. |
| Edición y sincronización | Pendiente | Verificar alacena personal y compartida, cambios de ingredientes, planeador, cocineros, colaciones y compras en ambas direcciones con WEB. El 403 de bandeja no prueba aislamiento de todos los recursos. |
| Git | Aprobada | git diff --check sin errores en archivos rastreados. El listado de altas se revisa aparte. |
| Push | Desactivado | Sin envío ni prueba de entrega. Las consultas internas funcionaron sin FCM. |

No se observaron fallos en las suites ejecutadas al cierre. No se crearon usuarios, hogares ni invitaciones durante esta revisión. No se modificaron PHP ni el esquema de datos.

### Evidencias locales

Las capturas permanecen en app/build, fuera del commit. Pueden contener información de las cuentas de pruebas. Hay copias en Descargas de los equipos. Conservarlas de forma privada antes de limpiar los artefactos.

| Dispositivo | Inicio | Perfil | Bandeja | Modo oscuro |
|---|---|---|---|---|
| Pixel Tablet virtual A | [inicio](app/build/gm-cierre-inicio-tableta.png) | [perfil](app/build/gm-cierre-perfil-tableta.png) | [avisos](app/build/gm-cierre-avisos-tableta.png) | [oscuro](app/build/gm-cierre-oscuro-tableta.png) |
| Teléfono físico B | [inicio](app/build/gm-cierre-inicio-telefono.png) | [perfil](app/build/gm-cierre-perfil-telefono.png) | [avisos](app/build/gm-cierre-avisos-telefono.png) | [oscuro](app/build/gm-cierre-oscuro-telefono.png) |

## Entorno y seguridad

- Emulador emulator-5554, cuenta A (32), `https://10.0.2.2:3001/api/`. Teléfono físico, cuenta B (33), `https://127.0.0.1:3001/api/` por ADB reverse. El certificado local contiene ambas IP en SAN, vigente del 18 de diciembre de 2026 al 18 de marzo de 2027. TLS validado sin omitir hostname. No se necesita 8443.
- WEB identifica la base gourmeet en MariaDB 3306. El equipo WEB informó 106 archivos PHP validados y 17 rutas privadas protegidas. Android comprobó las API por HTTPS. No se repitió la auditoría PHP ni se inspeccionó directamente MariaDB.

1. **Destino.** ApiClient conserva `https://www.gourmeet.com.mx/api/`. GourMeetProduccion inicializa el cliente sin URL alternativa. AAPT2 confirmó esa URL en recursos, la clase de producción en el manifiesto empaquetado, `usesCleartextTraffic=false`, `cleartextTrafficPermitted=false` y `gm_push_habilitado=false`. No se encontraron referencias a los hosts de desarrollo ni al certificado local en el listado de recursos release revisado. El análisis de cadenas no demuestra el comportamiento del servidor de producción.
2. **Credenciales.** El barrido dirigido de fuentes y del parche no localizó claves privadas PEM ni nuevas contraseñas o tokens de sesión literales. Hay claves de cliente de Maps en el manifiesto y strings, identificadores de Facebook y un token de cliente de Facebook preexistentes. No se reproducen sus valores. Verificar restricciones por aplicación, huella y API, y externalizar los valores que la política del equipo no permita publicar. No considerar un token de cliente equivalente a una clave privada de servidor.
3. **Firebase.** `app/google-services.json` ya está versionado y no se cambió. Validar que su presencia en el repositorio sea intencional. No agregar JSON de cuenta de servicio, credenciales ADC, contraseñas de cuentas locales, cookies, vínculos o tokens de dispositivo. No se auditó todo el historial ni se certifica la ausencia absoluta de secretos.

4. El certificado público PEM propuesto en src/debug resulta necesario para resolver @raw/gourmeet_local. Confirmar su distribución interna y programar renovación. Nunca incluir la clave privada. Las cuentas de instrumentación pertenecen a androidTest. La lista de demostración y los dos XML vaciados se incluyen para retirar datos anteriores.
5. El listado de release revisado no mostró artefactos de pruebas, APK anidados ni certificados privados. Limitar el acceso a las claves públicas de cliente por paquete, huella y servicio. Repetir inspección de DEX, registros y recursos del candidato firmado antes de publicar.

## Dependencias con GourMeet WEB

| Área | Contrato que debe conservarse | Qué falta acordar o validar |
|---|---|---|
| Acceso | `usuario/login_usuario.php`, `usuario/logout.php`, `usuario/RegistroUsuario.php`, cookie GourMeetMovil Secure y HttpOnly | Alta y recuperación, regeneración, caducidad, autorización por sesión y códigos HTTP |
| Hogar | `hogar/obtener_hogar_usuario.php`, `buscar_usuarios.php`, `invitar_usuario.php`, `agregar_miembro_hogar.php`, `listar_miembros_hogar.php` | Duplicados, roles, miembros sin cuenta e integridad de la membresía |
| Bandeja | `notificaciones/notificaciones_usuarios.php`, `marcar_notificacion_leida.php`, `aceptar_invitacion_hogar.php`, `rechazar_invitacion_hogar.php` | Identificadores únicos, titular, lectura, PUEDE_RESPONDER, total completo y actualización cruzada |
| Catálogo | Autocompletado de recetas e ingredientes, recetas de inicio, filtros y proveedores | Cobertura de rutas locales y disponibilidad de imágenes. WEB advierte que algunas URLs de imágenes aún apuntan al sitio público |
| Recursos | Rutas de alacena, planeador y listadecompras protegidas por sesión y autorización de recursos | Validar recursos ajenos, hogar activo, asignador y cocinero, fechas y consistencia de compras |
| Push aplazado | `notificaciones/dispositivo_fcm.php`, registro, renovación, desvinculación y mensajes con NOT_ID y vínculo | Acordar entorno y tablas. Verificar ambos registros y obtener OK de validate_only antes de cualquier envío. No mezclar identificadores de las dos bases |


## Selección exacta y comandos PowerShell

Ejecutar desde la raíz con el JDK de Android Studio. Las primeras 44 rutas son cambios rastreados y las siguientes 41 son altas. Revisar nuevamente si cambia el árbol. El comando de simulación conserva el índice vacío.

```powershell
git status --short --branch --untracked-files=all
git log -8 --oneline
git rev-list --left-right --count origin/francisco...HEAD
git diff --stat origin/francisco
git diff --check
$env:JAVA_HOME = "$env:ProgramFiles\Android\Android Studio\jbr"
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest :app:assembleRelease
adb devices -l
# Confirmar el serial del teléfono antes de aplicar la redirección
$telefono = Read-Host 'Serial físico verificado'
adb -s $telefono reverse tcp:3001 tcp:3001
adb -s $telefono reverse --list
$archivos = @(
    '.gitignore'
    'app/build.gradle.kts'
    'app/src/androidTest/java/mx/com/gourmeet/ExampleInstrumentedTest.kt'
    'app/src/debug/res/raw/notificaciones_demo.json'
    'app/src/debug/res/values/notificaciones_demo.xml'
    'app/src/main/AndroidManifest.xml'
    'app/src/main/java/mx/com/gourmeet/app/AdapterResultados.kt'
    'app/src/main/java/mx/com/gourmeet/app/CoincidenciaAdapter.kt'
    'app/src/main/java/mx/com/gourmeet/app/ComentarioAdapter.kt'
    'app/src/main/java/mx/com/gourmeet/app/DetalleRecetaFragment.kt'
    'app/src/main/java/mx/com/gourmeet/app/Login.kt'
    'app/src/main/java/mx/com/gourmeet/app/MapaSeleccionActivity.kt'
    'app/src/main/java/mx/com/gourmeet/app/Menu_principal_free.kt'
    'app/src/main/java/mx/com/gourmeet/app/MiHogarActivity.kt'
    'app/src/main/java/mx/com/gourmeet/app/MiembrosHogarAdapter.kt'
    'app/src/main/java/mx/com/gourmeet/app/NotificacionVisual.kt'
    'app/src/main/java/mx/com/gourmeet/app/NotificacionesAdapter.kt'
    'app/src/main/java/mx/com/gourmeet/app/Registro.kt'
    'app/src/main/java/mx/com/gourmeet/app/RespuestaAdapter.kt'
    'app/src/main/java/mx/com/gourmeet/app/SesionUsuario.kt'
    'app/src/main/java/mx/com/gourmeet/app/UsuariosBusquedaAdapter.kt'
    'app/src/main/java/mx/com/gourmeet/app/data/api/ApiClient.kt'
    'app/src/main/java/mx/com/gourmeet/app/data/api/ApiService.kt'
    'app/src/main/java/mx/com/gourmeet/app/data/models/AgregarMiembroHogarResponse.kt'
    'app/src/main/java/mx/com/gourmeet/app/data/models/MiembroHogarResponse.kt'
    'app/src/main/java/mx/com/gourmeet/app/data/models/NotificacionesUsuariosRequest.kt'
    'app/src/main/java/mx/com/gourmeet/app/data/models/NotificacionesUsuariosResponse.kt'
    'app/src/main/java/mx/com/gourmeet/app/data/models/UsuarioRegistro.kt'
    'app/src/main/res/layout/activity_mapa.xml'
    'app/src/main/res/layout/activity_menu_principal_free.xml'
    'app/src/main/res/layout/activity_mi_hogar.xml'
    'app/src/main/res/layout/activity_registro.xml'
    'app/src/main/res/layout/dialog_avatar.xml'
    'app/src/main/res/layout/dialog_buscar_nuevos_usuarios.xml'
    'app/src/main/res/layout/dialog_mostrar_notificaciones_usuario.xml'
    'app/src/main/res/layout/dialog_registro_exitoso.xml'
    'app/src/main/res/layout/fragment_detalle_receta.xml'
    'app/src/main/res/layout/item_agregar_hogar.xml'
    'app/src/main/res/layout/item_estado_de_invitacion.xml'
    'app/src/main/res/layout/item_nueva_notifica.xml'
    'app/src/main/res/layout/item_receta_new.xml'
    'app/src/main/res/values/notificaciones_demo.xml'
    'app/src/main/res/values/strings.xml'
    'app/src/main/res/xml/network_security_config.xml'
    'REPORTE_AVANCES_ANDROID.md'
    'app/src/androidTest/java/mx/com/gourmeet/app/CocinaAlacenaLocalTest.kt'
    'app/src/androidTest/java/mx/com/gourmeet/app/EntornoLocalTest.kt'
    'app/src/androidTest/java/mx/com/gourmeet/app/HogaresHttpsTest.kt'
    'app/src/androidTest/java/mx/com/gourmeet/app/IndicadoresHogarTest.kt'
    'app/src/androidTest/java/mx/com/gourmeet/app/RecetasRelacionadasLocalTest.kt'
    'app/src/androidTest/java/mx/com/gourmeet/app/SeccionesInicioTest.kt'
    'app/src/debug/AndroidManifest.xml'
    'app/src/debug/java/mx/com/gourmeet/app/GourMeetLocal.kt'
    'app/src/debug/res/raw/gourmeet_local.crt'
    'app/src/debug/res/xml/network_security_config.xml'
    'app/src/main/java/mx/com/gourmeet/app/AvatarUsuario.kt'
    'app/src/main/java/mx/com/gourmeet/app/AvisosFcm.kt'
    'app/src/main/java/mx/com/gourmeet/app/CocinaAlacena.kt'
    'app/src/main/java/mx/com/gourmeet/app/RecetasRelacionadas.kt'
    'app/src/main/java/mx/com/gourmeet/app/RegistroTradicional.kt'
    'app/src/main/java/mx/com/gourmeet/app/data/api/SesionMovil.kt'
    'app/src/main/java/mx/com/gourmeet/app/data/models/RespuestaFcm.kt'
    'app/src/main/java/mx/com/gourmeet/app/data/models/RespuestaSalida.kt'
    'app/src/main/res/drawable/bg_contador_perfil.xml'
    'app/src/main/res/drawable/bg_tarjeta_aviso.xml'
    'app/src/main/res/drawable/cursor_hogar.xml'
    'app/src/main/res/drawable/punto_aviso.xml'
    'app/src/main/res/layout-sw600dp/detalle_receta_contenido.xml'
    'app/src/main/res/layout-w600dp/detalle_receta_superior.xml'
    'app/src/main/res/layout/detalle_receta_contenido.xml'
    'app/src/main/res/layout/detalle_receta_superior.xml'
    'app/src/main/res/values-sw600dp/detalle_receta.xml'
    'app/src/main/res/values-w600dp/registro.xml'
    'app/src/main/res/values-w840dp/detalle_receta.xml'
    'app/src/main/res/values/configuracion_push.xml'
    'app/src/main/res/values/detalle_receta.xml'
    'app/src/main/res/values/registro.xml'
    'app/src/release/AndroidManifest.xml'
    'app/src/release/java/mx/com/gourmeet/app/GourMeetProduccion.kt'
    'app/src/test/java/mx/com/gourmeet/app/AvatarUsuarioTest.kt'
    'app/src/test/java/mx/com/gourmeet/app/CocinaAlacenaTest.kt'
    'app/src/test/java/mx/com/gourmeet/app/ContadorAvisosTest.kt'
    'app/src/test/java/mx/com/gourmeet/app/NotificacionVisualTest.kt'
    'app/src/test/java/mx/com/gourmeet/app/RecetasRelacionadasTest.kt'
    'app/src/test/java/mx/com/gourmeet/app/RegistroTradicionalTest.kt'
)
git add --dry-run -- @archivos
# Solo después de autorización expresa
# git add -- @archivos
# git diff --cached --name-status
# git diff --cached --check
# git diff --cached
```

**Exclusiones.** Ninguna otra ruta del estado Git revisado. Dejar fuera app/build/, build/, .gradle/, local.properties, archivos locales del IDE, APK, AAB, capturas, volcados, cuentas.json, credenciales ADC, archivos de sesión, .env, claves privadas y almacenes de firma. Mantener app/google-services.json ya rastreado sin cambios. No incluir archivos de WEB.

**Mensaje de commit sugerido**

```text
feat(android): integrar sesiones HTTPS, hogares y avisos internos y adaptar registro y recetas

Unificar la sesión móvil, las invitaciones y los indicadores de lectura.
Adaptar registro y detalle, integrar recomendaciones de alacena y filtros.
Incluir pruebas y mantener desactivado el envío push.
```


### Incorporación y envío tras autorización

Ejecutar en PowerShell desde la raíz, con el arreglo $archivos definido arriba. Revisar el parche antes de continuar al segundo bloque. Si cambia la rama remota, detener el envío y revisar la divergencia.

```powershell
$ErrorActionPreference = 'Stop'
if ((git branch --show-current) -ne 'francisco' -or (git rev-parse HEAD) -ne '15f0421de28f1eb6ee68cebb2a2fa8d233a36cd0') { throw 'Cambió la base revisada' }
if (($archivos | Sort-Object -Unique).Count -ne 85) { throw 'Selección incorrecta' }
git diff --cached --quiet
if ($LASTEXITCODE -ne 0) { throw 'Revisar índice previo' }
git add -- @archivos
if ($LASTEXITCODE -ne 0) { throw 'Error al preparar las rutas' }
$indice = @(git diff --cached --name-only)
if ($LASTEXITCODE -ne 0 -or (Compare-Object $archivos $indice)) { throw 'El índice difiere de la selección' }
git diff --cached --check
if ($LASTEXITCODE -ne 0) { throw 'Revisar formato' }
git diff --cached --stat
git diff --cached
```

Solo después de revisar y autorizar el commit y, por separado, el envío a GitHub:

```powershell
git commit -m "feat(android): integrar sesiones HTTPS, hogares y avisos internos y adaptar registro y recetas"
if ($LASTEXITCODE -ne 0) { throw 'No se creó el commit' }
git show --stat -1
# Ejecutar solamente tras autorizar la subida
git push origin francisco:francisco
```

En esta validación no se ejecutaron git add, commit, push, merge ni publicación.
