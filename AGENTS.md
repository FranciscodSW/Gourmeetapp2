# Instrucciones de desarrollo de GourMeet Android

- Responder siempre en español.
- Analizar completamente los archivos involucrados antes de programar.
- Resolver exclusivamente la tarea solicitada.
- No ampliar el alcance sin autorización.
- Mantener Kotlin y XML.
- Conservar la arquitectura y las funcionalidades existentes.
- Evitar código duplicado.
- Mantener el azul corporativo `#177AFF` y las fuentes actuales.
- Garantizar que las interfaces se adapten a diferentes tamaños de pantalla.
- Respetar los recortes de cámara y las barras del sistema.
- Garantizar la legibilidad de textos, botones y campos.
- No modificar `ApiClient`, `BASE_URL`, Firebase, Google Sign-In ni los endpoints sin autorización.
- No modificar dependencias sin autorización.
- No modificar permisos ajenos a la tarea.
- No sobrescribir cambios locales de otros desarrolladores.
- No realizar commits ni push sin autorización.
- No modificar las llaves de firma.
- No publicar en Google Play.
- Compilar el proyecto después de realizar modificaciones de código.
- Reportar los archivos modificados, las pruebas realizadas y los problemas pendientes.
- No afirmar que se realizaron pruebas que no se ejecutaron.

## Compatibilidad obligatoria con modo claro y oscuro

1. Diseñar toda interfaz nueva para que sea compatible desde su creación con el modo claro y oscuro nativo de Android.
2. Respetar automáticamente el tema configurado en el sistema Android.
3. No implementar selectores de apariencia ni forzar un tema sin autorización.
4. Usar los recursos de color semánticos existentes según la función del elemento.
5. Evitar valores hexadecimales directos en layouts XML y archivos Kotlin para colores dependientes del tema.
6. Evitar referencias directas a blanco o negro en fondos, textos, iconos y otros componentes dependientes del tema.
7. Comprobar si existe un recurso semántico equivalente antes de crear un color.
8. Definir cada nuevo color semántico en `res/values/colors.xml` y `res/values-night/colors.xml`.
9. Preservar en ambos modos el azul corporativo `#177AFF` establecido en las reglas generales.
10. Garantizar un contraste adecuado entre textos, iconos y fondos en ambos modos.
11. Compartir los layouts entre ambos modos sin duplicarlos.
12. Conservar los colores originales de fotografías, logotipos e ilustraciones y evitar su inversión automática.
13. Revisar los estados normal, seleccionado, presionado, enfocado y deshabilitado de los componentes.
14. Resolver los colores utilizados desde Kotlin mediante los recursos del contexto correspondiente a la vista o componente.
15. Aplicar el tema del sistema también a diálogos, `BottomSheet`, `PopupWindow`, adaptadores y componentes reutilizables.
16. Verificar el contraste de los iconos y el contenido visible detrás de las barras de estado y navegación.
17. Contemplar pruebas en modo claro y oscuro para toda modificación visual.
18. Mantener la implementación nativa sin recurrir a Force Dark como sustituto.
19. Conservar las excepciones intencionales de color independientes del tema, como las fotografías, la identidad gráfica y los documentos PDF.
20. Requerir autorización expresa para modificar la implementación actual del modo oscuro.
