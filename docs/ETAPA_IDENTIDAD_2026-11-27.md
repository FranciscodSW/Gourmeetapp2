# Siguiente etapa de GourMeet · 27 de noviembre de 2026

Rama: `codex/identidad-gourmeet`, tanto en Android como en web. Parte de las ramas de trabajo existentes y conserva sus correcciones. Este commit registra el alcance y la revisión; no cambia el comportamiento de la app, el servidor ni la BD. No se integra a main ni develop.

## Identidad, inicio y perfil

Tarjeta: https://trello.com/c/6WOkRUB9
Seguimiento de disposición adaptativa: https://trello.com/c/NCLGnW0p
Seguimiento de barra rectangular: https://trello.com/c/PCliJqOX

- Azul de marca #177aff y Caviar Dreams como tipografía base. Ambos recursos ya existen en Android, pero varias vistas nuevas usan sans-serif. Unificar sin perder legibilidad, contraste ni adaptación.
- Barra inferior con cuatro funciones: Administrar mi hogar, Mis colecciones, Planeador semanal y Mi alacena. Conservar botones rectangulares.
- Colocar Buscar por ingredientes y Buscar por receta abajo. Arriba quedan las categorías. Resolver el acceso al perfil y el regreso a recetas sin añadir una quinta función a la barra.
- Perfil únicamente con detalles de perfil, nivel, detalles de experiencia, notificaciones, preferencias de cuenta, Vuélvete premium y Cerrar sesión. Conservar las demás funciones en sus ubicaciones correspondientes.
- Revisar teclado, áreas seguras, modo oscuro, texto ampliado, pantalla horizontal y accesibilidad.

El modo oscuro anterior se considera implementado y su tarjeta se marcó completa. Sigue pendiente la autorización de Fran para publicarlo. Los cambios de identidad se validarán por separado.

## Alacena y búsqueda

Tarjeta: https://trello.com/c/DjLhtP2t
Relacionadas: https://trello.com/c/7rOrJiSH y https://trello.com/c/yxRQOoq4

El código de Android consulta la alacena seleccionada o la primera disponible, toma sus ingredientes y pide recomendaciones por coincidencia antes de las ideas generales. Cargar el inventario no registra ingredientes nuevos. La selección del buscador actualmente alimenta una consulta de recetas; falta el aviso solicitado de guardar o simular.

- Pregunta breve: ¿Agregar a tu alacena o solo buscar? Acciones Agregar a mi alacena, Solo simular y Cancelar.
- Guardar únicamente con confirmación explícita y respuesta correcta del servidor. Evitar duplicados; comprobar hogar/alacena activos y cantidades requeridas.
- Solo simular no modifica inventario. Destacar en azul los ingredientes que ya están guardados, con un indicador adicional al color.
- Verificar coincidencias y persistencia con servidor, inventario vacío y fallos de red.

## Aparición de recetas en web y app

Tarjeta: https://trello.com/c/XLRMkvF9

La API de inicio usa RAND() cuando recibe aleatorio=true. En el camino sin ese indicador prioriza cantidad de asociaciones activas de proveedor y después fecha de creación. Android solicita aleatorio=true y vuelve a mezclar las ideas. Esto no constituye todavía una selección aleatoria ponderada por patrocinio.

- Dar visibilidad a recetas nuevas y variedad entre consultas.
- Patrocinadas como falafel y barra energética deben aparecer con mayor frecuencia sin quedar siempre al frente.
- Proponer pesos para novedad, coincidencia y patrocinio; acordarlos con Fran antes de fijarlos.
- Comprobar cómo consume la web el algoritmo, filtros y paginación. No asumir que las asociaciones de proveedor equivalen exactamente al criterio comercial de patrocinio.
- Medir frecuencias y posiciones con un catálogo representativo. Mantener Más recientes cronológico cuando se rotule así.

## Reportes en espera

Tarjeta: https://trello.com/c/UCRsmeZn
Implementación pendiente de autorización: https://trello.com/c/jUKiloq1

No modificar ni desplegar el flujo que está en revisión. El endpoint actual recibe DESCRIPCION libre, con longitud de 10 a 1000 caracteres; no recibe todavía un motivo estructurado.

Propuesta para revisar: No respetó el precio publicado; Producto no disponible; Información del producto incorrecta; Otro. Otro debe permitir detalle breve. Antes de implementar, confirmar textos, necesidad de cambios en API/BD y cómo se consultarán en administración.

## Evidencia con el servidor del equipo

Tarjeta: https://trello.com/c/n7cC1qGt
Acceso pendiente: https://trello.com/c/xnDunbwD

El Pixel 10 Pro XL está detectado por USB el 27 de noviembre. No hay servicios locales escuchando en 3001 u 8081 durante esta revisión. No se dispone de una URL remota confirmada del servidor de oficina. No se hicieron pruebas nuevas contra ese servidor ni se generaron capturas que pretendan acreditarlas.

Al tener acceso autorizado, capturar inicio/categorías, cuatro accesos, búsquedas/teclado, perfil, coincidencias, aviso guardar/simular, recetas y proveedores/precios. Documentar fecha, commit, entorno y resultados en claro/oscuro, con texto ampliado y horizontal. No incluir credenciales ni datos personales. Las capturas del 20 de noviembre siguen siendo evidencia del laboratorio local.
