package mx.com.gourmeet.app

import android.accessibilityservice.AccessibilityServiceInfo
import android.os.Bundle
import android.view.accessibility.AccessibilityNodeInfo
import android.app.Activity
import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Rect
import android.provider.CalendarContract
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import kotlinx.coroutines.runBlocking
import mx.com.gourmeet.app.data.api.ApiClient
import mx.com.gourmeet.app.data.models.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.concurrent.atomic.AtomicReference

@RunWith(AndroidJUnit4::class)
class RecipeInteractionsTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private lateinit var menu: Menu_principal_free
    private val cleanup = mutableListOf<Int>()

    private fun main(block: () -> Unit) = instrumentation.runOnMainSync(block)
    private fun waitUntil(message: String, predicate: () -> Boolean) {
        repeat(80) {
            var done = false
            main { done = predicate() }
            if (done) return
            Thread.sleep(100)
        }
        fail(message)
    }

    @Before fun openLocalMenu() {
        require(ApiClient.BASE_URL.startsWith("http://127.0.0.1:") || ApiClient.BASE_URL.startsWith("http://10.0.2.2:") ||
            (BuildConfig.LOCAL_ONLY && ApiClient.BASE_URL.startsWith("http://192.168.1.17:3001/")))
        instrumentation.targetContext.getSharedPreferences("user", Context.MODE_PRIVATE).edit()
            .putInt("id", 1).putString("nombre", "Usuario de pruebas")
            .putString("correo", "local@example.invalid").putInt("nivel", 1).commit()
        main {
            instrumentation.targetContext.startActivity(Intent(instrumentation.targetContext, Menu_principal_free::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        }
        waitUntil("Menu did not open") {
            ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED)
                .filterIsInstance<Menu_principal_free>().firstOrNull()?.let { menu = it; true } ?: false
        }
        Thread.sleep(1000)
    }

    @After fun close() {
        runBlocking { cleanup.forEach { ApiClient.apiService.eliminarColeccion(EliminarColeccionRequest(it, 1)) } }
        main { if (::menu.isInitialized) menu.finish() }
    }

    private fun openRecipe(): DetalleRecetaFragment {
        main { menu.abrirDetalleReceta(1) }
        waitUntil("Recipe did not load") {
            menu.supportFragmentManager.findFragmentById(R.id.containerDetalleReceta)?.view
                ?.findViewById<TextView>(R.id.txtTitulo)?.text?.toString() == "Arroz de laboratorio"
        }
        lateinit var fragment: DetalleRecetaFragment
        main { fragment = menu.supportFragmentManager.findFragmentById(R.id.containerDetalleReceta) as DetalleRecetaFragment }
        return fragment
    }

    private fun node(id: Int? = null, text: String? = null): AccessibilityNodeInfo {
        val automation = instrumentation.uiAutomation
        automation.serviceInfo = automation.serviceInfo.apply { flags = flags or AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS }
        repeat(80) {
            val root = automation.rootInActiveWindow
            val candidates = if (id != null) root?.findAccessibilityNodeInfosByViewId(instrumentation.targetContext.resources.getResourceName(id))
                else root?.findAccessibilityNodeInfosByText(requireNotNull(text))
            val found = candidates?.firstOrNull { it.isEnabled && (text == null || it.text?.toString() == text) }
            if (found != null) return found
            Thread.sleep(100)
        }
        error("Missing accessible control: id=$id text=$text")
    }

    private fun capture(label: String) {
        val phase = InstrumentationRegistry.getArguments().getString("phase") ?: "recipe-review"
        val directory = File(instrumentation.targetContext.getExternalFilesDir(null), "ui-evidence").apply { mkdirs() }
        instrumentation.waitForIdleSync()
        Thread.sleep(450)
        requireNotNull(instrumentation.uiAutomation.takeScreenshot()).let { bitmap ->
            File(directory, "$phase-$label.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
        }
    }

    private fun chooseSearchIngredient(ingredient: BuscarIngredientes) {
        main {
            Menu_principal_free::class.java.getDeclaredMethod("elegirIngredienteBusqueda", BuscarIngredientes::class.java)
                .apply { isAccessible = true }.invoke(menu, ingredient)
        }
    }

    private fun personalInventory() = runBlocking {
        ApiClient.apiService.listarIngredientesAlacena(ListarIngredientesAlacenaRequest(ALC_ID = 1, ALC_CLI_ID = 1))
            .also { assertTrue(it.success) }.ingredientes
    }

    @Test fun identityNavigationHasSixHomeDestinationsAndAccountOnlyProfile() {
        main {
            val bar = menu.findViewById<ViewGroup>(R.id.barraInferior)
            assertEquals(6, bar.childCount)
            assertEquals(listOf(R.id.btnHogar, R.id.btnColecciones, R.id.btnPlaneador, R.id.cardCentro, R.id.btnProveedores, R.id.btnPerfil),
                (0 until bar.childCount).map { bar.getChildAt(it).id })
            val profile = menu.findViewById<com.google.android.material.navigation.NavigationView>(R.id.navigationView).menu
            assertEquals(listOf("Detalles de perfil", "Nivel", "Detalles de experiencia", "Notificaciones",
                "Preferencias de cuenta", "Vuélvete Premium", "Cerrar sesión"),
                (0 until profile.size()).map { profile.getItem(it).title.toString() })
            menu.findViewById<View>(R.id.modoRecetas).performClick()
            assertTrue(menu.findViewById<View>(R.id.modoRecetas).isSelected)
            assertEquals(menu.getString(R.string.search_recipes), menu.findViewById<EditText>(R.id.editBusqueda).hint)
            menu.findViewById<View>(R.id.cardCentro).performClick()
            menu.findViewById<View>(R.id.modoIngredientes).performClick()
            assertTrue(menu.findViewById<View>(R.id.rvPrincipal).isShown)
            assertFalse(menu.findViewById<View>(R.id.panelAlacena).isShown)
        }
        capture("identity-navigation")
        main { menu.findViewById<View>(R.id.btnPerfil).performClick() }
        Thread.sleep(500)
        capture("identity-profile")
        main { menu.findViewById<androidx.drawerlayout.widget.DrawerLayout>(R.id.drawerLayout).closeDrawers() }
        Thread.sleep(500)
        for ((id, type) in listOf(R.id.btnHogar to MiHogarActivity::class.java,
            R.id.btnColecciones to MisColeccionesActivity::class.java,
            R.id.btnPlaneador to PlaneadorSemanalActivity::class.java)) {
            val monitor = instrumentation.addMonitor(type.name, null, false)
            try {
                main { menu.findViewById<View>(id).performClick() }
                val destination = requireNotNull(instrumentation.waitForMonitorWithTimeout(monitor, 7000))
                main { destination.finish() }
                Thread.sleep(500)
            } finally { instrumentation.removeMonitor(monitor) }
        }
    }

    @Test fun simulatingIngredientDoesNotChangePantry() {
        val before = personalInventory()
        assertFalse(before.any { it.ING_ID == 3 })
        chooseSearchIngredient(BuscarIngredientes(3, "Leche de prueba", categoria = "Lácteos"))
        node(text = "Solo simular")
        capture("ingredient-choice")
        node(text = "Solo simular").performAction(AccessibilityNodeInfo.ACTION_CLICK)
        Thread.sleep(700)
        assertEquals(before, personalInventory())
        main {
            val list = menu.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.rvSeleccionados)
            assertEquals(1, list.adapter?.itemCount)
        }
    }

    @Test fun savedIngredientKeepsPantryBadgeInSearchAndSelection() {
        main { menu.findViewById<EditText>(R.id.editBusqueda).setText("Pera") }
        waitUntil("Saved ingredient did not load") {
            val list = menu.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.rvResultados)
            list.findViewHolderForAdapterPosition(0)?.itemView?.findViewById<TextView>(R.id.txtEstadoAlacena)?.isShown == true
        }
        capture("saved-ingredient")
        val before = personalInventory()
        main {
            menu.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.rvResultados)
                .findViewHolderForAdapterPosition(0)!!.itemView.performClick()
        }
        waitUntil("Saved badge did not survive selection") {
            menu.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.rvSeleccionados)
                .findViewHolderForAdapterPosition(0)?.itemView?.findViewById<TextView>(R.id.txtEstadoAlacena)?.isShown == true
        }
        assertEquals(before, personalInventory())
    }

    @Test fun editingPrefilledIngredientRequiresCatalogSelection() {
        val before = personalInventory()
        chooseSearchIngredient(BuscarIngredientes(3, "Leche de prueba", categoria = "Lácteos"))
        node(text = "Agregar a mi alacena").performAction(AccessibilityNodeInfo.ACTION_CLICK)
        val changed = Bundle().apply { putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, "Ingrediente inventado") }
        node(id = R.id.edtIngrediente).performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, changed)
        Thread.sleep(500)
        node(id = R.id.btnGuardarIngrediente).performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SHOW_ON_SCREEN.id)
        node(id = R.id.btnGuardarIngrediente).performAction(AccessibilityNodeInfo.ACTION_CLICK)
        Thread.sleep(500)
        assertEquals(before, personalInventory())
    }

    @Test fun addingFromSearchRequiresConfirmationAndPersistsOnce() {
        val before = personalInventory()
        assertFalse(before.any { it.ING_ID == 3 })
        try {
            chooseSearchIngredient(BuscarIngredientes(3, "Leche de prueba", categoria = "Lácteos"))
            node(text = "Agregar a mi alacena").performAction(AccessibilityNodeInfo.ACTION_CLICK)
            node(id = R.id.edtIngrediente)
            assertEquals(before, personalInventory())
            assertEquals("Leche de prueba", node(id = R.id.edtIngrediente).text.toString())
            val quantity = Bundle().apply { putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, "250") }
            node(id = R.id.txtCantidad).performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, quantity)
            capture("prefilled-pantry-form")
            node(id = R.id.btnGuardarIngrediente).performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SHOW_ON_SCREEN.id)
            node(id = R.id.btnGuardarIngrediente).performAction(AccessibilityNodeInfo.ACTION_CLICK)
            repeat(50) {
                if (personalInventory().any { ingredient -> ingredient.ING_ID == 3 }) return@repeat
                Thread.sleep(100)
            }
            val stored = personalInventory()
            assertEquals(before.size + 1, stored.size)
            assertEquals(1, stored.count { it.ING_ID == 3 })
            chooseSearchIngredient(BuscarIngredientes(3, "Leche de prueba"))
            Thread.sleep(700)
            assertEquals(1, personalInventory().count { it.ING_ID == 3 })
        } finally {
            runBlocking { ApiClient.apiService.eliminarIngredienteAlacena(EliminarIngredienteAlacenaRequest(1, 3)) }
        }
    }

    @Test fun cookingHomeStartsWithPantryRecommendations() {
        val recipes = menu.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.rvPrincipal)
        waitUntil("Pantry recommendations did not reach the first section") {
            recipes.findViewHolderForAdapterPosition(0)?.itemView
                ?.findViewById<TextView>(R.id.txtCoincidencia)?.text == "Con lo que tienes en la alacena"
        }
        main {
            val header = menu.findViewById<TextView>(R.id.txtTitulo)
            val background = androidx.core.content.ContextCompat.getColor(menu, R.color.recipe_surface)
            assertTrue(androidx.core.graphics.ColorUtils.calculateContrast(header.currentTextColor, background) >= 4.5)
        }
        capture("cooking-home")
    }

    @Test fun nearbySupplierShowsPriceAndAcceptsReport() {
        val location = android.location.Location("laboratorio").apply { latitude = 0.0; longitude = 0.0 }
        main {
            Menu_principal_free::class.java.getDeclaredMethod("cargarProductosCercanos", android.location.Location::class.java)
                .apply { isAccessible = true }.invoke(menu, location)
        }
        val list = menu.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.rvPrincipal)
        waitUntil("Supplier recommendation was not added") {
            list.scrollToPosition(2)
            list.findViewHolderForAdapterPosition(2)?.itemView?.findViewById<TextView>(R.id.txtCoincidencia)?.text ==
                "Productos de nuestros proveedores"
        }
        waitUntil("Supplier price was not visible") {
            list.findViewHolderForAdapterPosition(2)?.itemView
                ?.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.rvCoincidencia)
                ?.findViewHolderForAdapterPosition(0)?.itemView
                ?.findViewById<TextView>(R.id.tiendaProductoCercano)?.text?.contains("25.50") == true
        }
        capture("supplier-products")
        main {
            list.findViewHolderForAdapterPosition(2)!!.itemView
                .findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.rvCoincidencia)
                .findViewHolderForAdapterPosition(0)!!.itemView.performClick()
        }
        lateinit var supplier: DetalleProveedorFragment
        waitUntil("Supplier profile did not load") {
            val fragment = menu.supportFragmentManager.findFragmentById(R.id.containerDetalleProveedor)
            if (fragment is DetalleProveedorFragment && fragment.view?.findViewById<View>(R.id.btnReportarProveedor)?.isEnabled == true) {
                supplier = fragment
                true
            } else false
        }
        waitUntil("Supplier name did not update") {
            supplier.requireView().findViewById<TextView>(R.id.txtNombreProveedor).text == "Tienda de pruebas GourMeet"
        }
        waitUntil("Supplier products are missing") {
            val sections = supplier.requireView().findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.rvProductosProveedor)
            val prices = sections.findViewHolderForAdapterPosition(0)?.itemView
                ?.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.rvIngredientesSeccion)
            prices?.findViewHolderForAdapterPosition(0)?.itemView
                ?.findViewById<TextView>(R.id.txtDescripcionIngrediente)?.text?.contains("25.50") == true
        }
        capture("supplier-profile")
        main { supplier.requireView().findViewById<View>(R.id.btnReportarProveedor).performClick() }
        val description = node(id = R.id.reportProviderDescription)
        assertTrue(description.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT,
            Bundle().apply { putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,
                "Prueba automática Pixel: validar el precio publicado con el proveedor ficticio.") }))
        capture("supplier-report")
        assertTrue(node(text = "Enviar reporte").performAction(AccessibilityNodeInfo.ACTION_CLICK))
        waitUntil("Report dialog did not close") {
            menu.window.decorView.hasWindowFocus()
        }
    }

    @Test fun readingPausesMicrophoneAndIgnoresOldCompletion() {
        val fragment = openRecipe()
        fun value(name: String) = DetalleRecetaFragment::class.java.getDeclaredField(name)
            .apply { isAccessible = true }.get(fragment)
        waitUntil("Speech engine did not initialize") { value("sintetizadorListo") == true }
        instrumentation.uiAutomation.grantRuntimePermission(instrumentation.targetContext.packageName,
            android.Manifest.permission.RECORD_AUDIO)
        main {
            fragment.requireView().findViewById<View>(R.id.btnVoz).performClick()
            fragment.requireView().findViewById<View>(R.id.btnParlante).performClick()
            assertNotNull("Reading must reserve the audio turn", value("lecturaId"))
            assertEquals(false, value("reconocimientoEnCurso"))
            val active = value("lecturaId")
            DetalleRecetaFragment::class.java.getDeclaredMethod("terminarLectura", String::class.java)
                .apply { isAccessible = true }.invoke(fragment, "lectura-anterior")
            assertEquals(active, value("lecturaId"))
        }
        main {
            fragment.requireView().findViewById<View>(R.id.btnParlante).performClick()
            fragment.requireView().findViewById<View>(R.id.btnVoz).performClick()
            assertNull(value("lecturaId"))
            assertEquals(false, value("escuchaContinua"))
        }
        Thread.sleep(900)
        main { assertEquals(false, value("reconocimientoEnCurso")) }
    }

    @Test fun detailHasReadableContentAndActions() {
        val fragment = openRecipe()
        main {
            val root = fragment.requireView()
            val title = root.findViewById<TextView>(R.id.txtTitulo)
            assertFalse(title is mx.com.gourmeet.app.views.StrokeTextView)
            val background = (root.background as android.graphics.drawable.ColorDrawable).color
            val night = root.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK
            if (night == android.content.res.Configuration.UI_MODE_NIGHT_YES) {
                assertTrue(androidx.core.graphics.ColorUtils.calculateLuminance(background) < 0.1)
            }
            assertTrue(androidx.core.graphics.ColorUtils.calculateContrast(title.currentTextColor, background) >= 4.5)
            val preparation = root.findViewById<androidx.cardview.widget.CardView>(R.id.cardPreparacion)
            root.findViewById<View>(R.id.btnVerTodo).performClick()
            val steps = root.findViewById<ViewGroup>(R.id.containerTodosLosPasos)
            val firstStep = steps.getChildAt(0) as TextView
            assertTrue(androidx.core.graphics.ColorUtils.calculateContrast(
                firstStep.currentTextColor, preparation.cardBackgroundColor.defaultColor
            ) >= 4.5)
            root.findViewById<View>(R.id.btnVerTodo).performClick()
            assertEquals(0, root.findViewById<View>(R.id.txtCoincidencia).visibility.let { if (it == View.GONE) 0 else 1 })
            for (id in listOf(R.id.layoutCompartir, R.id.layoutPlaneador, R.id.layoutColeccion, R.id.layoutFavoritos)) {
                val action = root.findViewById<View>(id)
                assertTrue("Recipe action has no click listener", action.hasOnClickListeners())
                assertTrue("Recipe action has no accessible label", !action.contentDescription.isNullOrBlank())
            }
        }
        capture("detail-top")
        main {
            val action = fragment.requireView().findViewById<View>(R.id.cardMasFunciones)
            val scroll = fragment.requireView() as android.widget.ScrollView
            val rect = Rect(); action.getDrawingRect(rect); scroll.offsetDescendantRectToMyCoords(action, rect)
            scroll.scrollTo(0, rect.top)
        }
        Thread.sleep(200)
        capture("detail-actions")
    }

    @Test fun unavailableRecipeExplainsHowToRetry() {
        main { menu.abrirDetalleReceta(2_000_000_000) }
        waitUntil("Missing recipe must explain the failure") {
            menu.findViewById<TextView>(R.id.recipeLoadStatus)?.text?.contains("No pudimos cargar") == true
        }
        main {
            val status = menu.findViewById<View>(R.id.recipeLoadStatus)
            assertTrue(status.isEnabled && status.hasOnClickListeners())
            assertFalse(menu.findViewById<View>(R.id.layoutCompartir).isEnabled)
            assertFalse(menu.findViewById<View>(R.id.layoutPlaneador).isEnabled)
        }
    }

    @Test fun keyboardSearchTouchesTheImeAndRestoresNavigation() {
        lateinit var input: EditText
        main {
            input = menu.findViewById(R.id.editBusqueda)
            input.requestFocus()
            (menu.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).showSoftInput(input, InputMethodManager.SHOW_IMPLICIT)
        }
        waitUntil("Keyboard did not open") {
            ViewCompat.getRootWindowInsets(menu.window.decorView)?.isVisible(WindowInsetsCompat.Type.ime()) == true
        }
        Thread.sleep(350)
        main {
            val decor = menu.window.decorView
            val ime = requireNotNull(ViewCompat.getRootWindowInsets(decor)).getInsets(WindowInsetsCompat.Type.ime()).bottom
            val search = menu.findViewById<View>(R.id.panelBusqueda)
            val location = IntArray(2); search.getLocationOnScreen(location)
            val topOfIme = decor.height - ime
            val gap = topOfIme - location[1] - search.height
            assertTrue("Search overlaps keyboard: gap=$gap", gap >= -2)
            assertTrue("Search floats above keyboard: gap=$gap", gap <= (16 * menu.resources.displayMetrics.density).toInt())
            assertEquals(0f, search.translationY, 0.01f)
            assertEquals(View.GONE, menu.findViewById<View>(R.id.barraInferior).visibility)
        }
        capture("keyboard")
        main { (menu.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).hideSoftInputFromWindow(input.windowToken, 0); input.clearFocus() }
        waitUntil("Navigation did not return after hiding keyboard") { menu.findViewById<View>(R.id.barraInferior).visibility == View.VISIBLE }
        main { assertEquals(0f, menu.findViewById<View>(R.id.panelBusqueda).translationY, 0.01f) }
    }

    @Test fun favoritesPersistAndCanBeRemoved() {
        val initial = runBlocking { ApiClient.apiService.verificarFavorito(VerificarFavoritoRequest(1, 1)).guardada }
        val fragment = openRecipe()
        val action = fragment.requireView().findViewById<View>(R.id.layoutFavoritos)
        waitUntil("Favorite state did not load") { action.isEnabled && action.isSelected == initial }
        try {
            main { action.performClick() }
            waitUntil("Favorite toggle did not finish") { action.isEnabled && action.isSelected != initial }
            assertEquals(!initial, runBlocking { ApiClient.apiService.verificarFavorito(VerificarFavoritoRequest(1, 1)).guardada })
            main { menu.supportFragmentManager.popBackStackImmediate() }
            val reopened = openRecipe().requireView().findViewById<View>(R.id.layoutFavoritos)
            waitUntil("Favorite did not persist on reopening") { reopened.isSelected != initial }
            main { reopened.performClick() }
            waitUntil("Removing favorite did not finish") { reopened.isEnabled && reopened.isSelected == initial }
            assertEquals(initial, runBlocking { ApiClient.apiService.verificarFavorito(VerificarFavoritoRequest(1, 1)).guardada })
        } finally {
            runBlocking {
                if (ApiClient.apiService.verificarFavorito(VerificarFavoritoRequest(1, 1)).guardada != initial)
                    ApiClient.apiService.gestionarFavorito(GestionarFavoritoRequest(1, 1))
            }
        }
    }

    @Test fun collectionCreationAndMembershipPersist() {
        val fragment = openRecipe()
        main { fragment.requireView().findViewById<View>(R.id.layoutColeccion).performClick() }
        val name = "Prueba UI ${System.currentTimeMillis()}"
        assertTrue(node(id = R.id.recipeCreateCollection).performAction(AccessibilityNodeInfo.ACTION_CLICK))
        assertTrue(node(id = R.id.recipeCollectionName).performAction(AccessibilityNodeInfo.ACTION_SET_TEXT,
            Bundle().apply { putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, name) }))
        assertTrue(node(text = "Crear y guardar").performAction(AccessibilityNodeInfo.ACTION_CLICK))
        var id: Int? = null
        repeat(50) {
            if (id == null) {
                id = runBlocking { ApiClient.apiService.listarColeccionesConRecetas(ListarColeccionesRecetasRequest(1)).colecciones.firstOrNull { it.COL_NOMBRE == name }?.COL_ID }
                if (id == null) Thread.sleep(100)
            }
        }
        val created = requireNotNull(id); cleanup.add(created)
        fun stored() = runBlocking { ApiClient.apiService.listarColeccionesConRecetas(ListarColeccionesRecetasRequest(1)).colecciones.first { it.COL_ID == created }.RECETAS.any { it.REC_ID == 1 } }
        fun waitForMembership(expected: Boolean) {
            repeat(50) {
                if (stored() == expected) return
                Thread.sleep(100)
            }
            fail("Collection membership did not persist")
        }
        assertTrue(stored())
        Thread.sleep(250)
        assertTrue(node(text = "$name · Guardada").performAction(AccessibilityNodeInfo.ACTION_CLICK))
        waitForMembership(false)
        Thread.sleep(250)
        assertTrue(node(text = name).performAction(AccessibilityNodeInfo.ACTION_CLICK))
        waitForMembership(true)
        Thread.sleep(250)
        assertNotNull(node(text = "$name · Guardada"))
        capture("collections")
        instrumentation.sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
        main { menu.supportFragmentManager.popBackStackImmediate() }
        val reopened = openRecipe()
        main { reopened.requireView().findViewById<View>(R.id.layoutColeccion).performClick() }
        Thread.sleep(500)
        assertNotNull(node(text = "$name · Guardada"))
    }

    @Test fun shareAndCalendarPrepareEditableIntents() {
        val fragment = openRecipe()
        val captured = AtomicReference<Intent>()
        val monitor = object : Instrumentation.ActivityMonitor() {
            override fun onStartActivity(intent: Intent): Instrumentation.ActivityResult? {
                if (intent.action == Intent.ACTION_CHOOSER || intent.action == Intent.ACTION_INSERT) {
                    captured.set(intent)
                    return Instrumentation.ActivityResult(Activity.RESULT_CANCELED, null)
                }
                return null
            }
        }
        instrumentation.addMonitor(monitor)
        try {
            main { fragment.requireView().findViewById<View>(R.id.layoutCompartir).performClick() }
            val chooser = requireNotNull(captured.get())
            assertEquals(Intent.ACTION_CHOOSER, chooser.action)
            val send = requireNotNull(chooser.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java))
            assertEquals(Intent.ACTION_SEND, send.action)
            assertEquals("text/plain", send.type)
            assertTrue(send.getStringExtra(Intent.EXTRA_TEXT)!!.contains("Arroz de laboratorio"))
            captured.set(null)
            main { fragment.requireView().findViewById<View>(R.id.layoutPlaneador).performClick() }
            val calendar = requireNotNull(captured.get())
            assertEquals(CalendarContract.Events.CONTENT_URI, calendar.data)
            assertEquals("vnd.android.cursor.dir/event", calendar.type)
            assertTrue(calendar.getStringExtra(CalendarContract.Events.TITLE)!!.contains("Arroz de laboratorio"))
            assertEquals(20 * 60_000L, calendar.getLongExtra(CalendarContract.EXTRA_EVENT_END_TIME, 0) - calendar.getLongExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, 0))
        } finally {
            instrumentation.removeMonitor(monitor)
        }
    }
}
