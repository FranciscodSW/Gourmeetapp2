package mx.com.gourmeet.app

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.navigation.NavigationView
import kotlinx.coroutines.runBlocking
import mx.com.gourmeet.app.data.api.ApiClient
import mx.com.gourmeet.app.data.models.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class TeamDatasetTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val args = InstrumentationRegistry.getArguments()
    private val cliente get() = requireNotNull(args.getString("cliente")).toInt()
    private val hogar get() = requireNotNull(args.getString("hogar")).toInt()
    private val alacena get() = requireNotNull(args.getString("alacena")).toInt()
    private val receta get() = requireNotNull(args.getString("receta")).toInt()
    private lateinit var menu: Menu_principal_free
    private fun main(block: () -> Unit) = instrumentation.runOnMainSync(block)
    private fun waitFor(message: String, predicate: () -> Boolean) {
        repeat(150) {
            var ready = false
            main { ready = predicate() }
            if (ready) return
            Thread.sleep(100)
        }
        fail(message)
    }
    private fun notifications() = runBlocking {
        ApiClient.apiService.listarNotificacionesUsuario(NotificacionesUsuariosRequest(cliente))
            .also { assertTrue(it.success) }.notificaciones
    }
    private fun node(text: String? = null, description: String? = null): AccessibilityNodeInfo {
        val automation = instrumentation.uiAutomation
        automation.serviceInfo = automation.serviceInfo.apply { flags = flags or AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS }
        fun find(root: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
            if (root == null) return null
            if (root.isEnabled && (text == null || root.text?.toString() == text) &&
                (description == null || root.contentDescription?.toString() == description)) return root
            for (i in 0 until root.childCount) find(root.getChild(i))?.let { return it }
            return null
        }
        repeat(100) {
            find(automation.rootInActiveWindow)?.let { return it }
            Thread.sleep(100)
        }
        error("Control ausente: $text $description")
    }
    private fun capture(label: String) {
        instrumentation.waitForIdleSync()
        Thread.sleep(400)
        val bitmap = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
        val dir = File(instrumentation.targetContext.getExternalFilesDir(null), "ui-evidence").apply { mkdirs() }
        File(dir, "${args.getString("phase") ?: "team-dec07"}-$label.png").outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        bitmap.recycle()
    }
    private fun openNotifications() {
        main { menu.findViewById<NavigationView>(R.id.navigationView).menu.performIdentifierAction(R.id.menu_notificaciones, 0) }
        waitFor("No cargaron las notificaciones de laboratorio") {
            menu.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.notificaciones_de_usuario).adapter?.itemCount == 7
        }
    }
    @Before fun openSyntheticSession() {
        require(BuildConfig.LOCAL_ONLY && ApiClient.BASE_URL == "http://127.0.0.1:8083/api/")
        require(cliente > 0 && hogar > 0)
        instrumentation.targetContext.getSharedPreferences("user", Context.MODE_PRIVATE).edit().clear()
            .putInt("id", cliente).putString("nombre", "Usuario de pruebas GourMeet")
            .putString("correo", "pruebas-dec07@example.invalid").putInt("nivel", 1).putInt("edad", 30).commit()
        main {
            instrumentation.targetContext.startActivity(Intent(instrumentation.targetContext, Menu_principal_free::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        }
        waitFor("No abrió el menú") {
            ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED)
                .filterIsInstance<Menu_principal_free>().firstOrNull()?.let { menu = it; true } ?: false
        }
    }
    @After fun close() {
        main {
            ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED).toList().forEach { it.finish() }
        }
    }
    @Test fun sixDestinationsAndPlannerStyleSheet() {
        waitFor("No se distribuyeron los seis accesos") { menu.findViewById<View>(R.id.barraInferior).width > 0 }
        main {
            val bar = menu.findViewById<android.view.ViewGroup>(R.id.barraInferior)
            for (i in 0 until bar.childCount) {
                val child = bar.getChildAt(i)
                assertTrue(child.width >= (48 * menu.resources.displayMetrics.density).toInt())
                assertTrue(child.isShown)
            }
        }
        waitFor("Los accesos no quedaron dentro de la pantalla") {
            val bar = menu.findViewById<android.view.ViewGroup>(R.id.barraInferior)
            (0 until bar.childCount).all { index ->
                val child = bar.getChildAt(index)
                val rect = android.graphics.Rect()
                child.getGlobalVisibleRect(rect) && rect.height() >= child.height - 1 && rect.width() >= child.width - 1
            }
        }
        Thread.sleep(1500)
        capture("seis-accesos")
        main {
            val bar = menu.findViewById<android.view.ViewGroup>(R.id.barraInferior)
            assertEquals(listOf(R.id.btnHogar, R.id.btnColecciones, R.id.btnPlaneador, R.id.cardCentro, R.id.btnProveedores, R.id.btnPerfil), (0 until bar.childCount).map { bar.getChildAt(it).id })
            Menu_principal_free::class.java.getDeclaredMethod("mostrarOpcionesIngrediente", BuscarIngredientes::class.java, kotlin.jvm.functions.Function0::class.java)
                .apply { isAccessible = true }.invoke(menu, BuscarIngredientes(999999, "Ingrediente de prueba"), { })
        }
        node(text = "Solo simular")
        node(text = "Agregar a mi alacena")
        capture("aviso-homologado")
        node(description = "Cancelar").performAction(AccessibilityNodeInfo.ACTION_CLICK)
    }
    @Test fun invitationLinkOnlyOpensOwnNotificationsAndShareIncludesFooter() {
        val text = mx.com.gourmeet.app.ui.HomeInvitation.share("Hogar de pruebas").getStringExtra(Intent.EXTRA_TEXT).orEmpty()
        assertTrue(text.endsWith(mx.com.gourmeet.app.ui.ShareIdentity.footer))
        val detail = runBlocking { ApiClient.apiService.getDetalleReceta(DetalleRecetaRequest(receta)) }
        assertTrue(mx.com.gourmeet.app.ui.RecipeIntents.share(detail.receta, detail.preparacion, true).getStringExtra(Intent.EXTRA_TEXT).orEmpty().endsWith(mx.com.gourmeet.app.ui.ShareIdentity.footer))
        main {
            menu.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(mx.com.gourmeet.app.ui.HomeInvitation.link)).setPackage(instrumentation.targetContext.packageName))
        }
        waitFor("No abrió el enlace de invitaciones") {
            ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED).filterIsInstance<Menu_principal_free>().firstOrNull()?.let { menu = it; menu.findViewById<View>(R.id.panelnotificaciones).isShown } ?: false
        }
        capture("enlace-invitaciones")
    }
    @Test fun suppliersCatalogIsAvailable() {
        val response = runBlocking { ApiClient.apiService.listarProveedores() }
        assertTrue(response.success)
        assertEquals(11, response.proveedores.size)
        assertEquals(11, response.total_proveedores)
    }
    @Test fun catalogAndPantryUseTeamData() {
        val inicio = runBlocking { ApiClient.apiService.getRecetasInicio(RecetasInicioRequest(aleatorio = true)) }
        assertTrue(inicio.success)
        assertEquals(30, inicio.coincidencia.size)
        val inventario = runBlocking { ApiClient.apiService.listarIngredientesAlacena(ListarIngredientesAlacenaRequest(alacena, cliente)) }
        assertTrue(inventario.success)
        assertEquals(3, inventario.ingredientes.size)
        waitFor("El catálogo no apareció en pantalla") { menu.findViewById<TextView>(R.id.txtCoincidencia) != null }
        capture("catalogo-equipo")
        main { menu.findViewById<View>(R.id.cardCentro).performClick() }
        waitFor("No abrió la alacena") { menu.findViewById<View>(R.id.panelAlacena).isShown }
        Thread.sleep(1200)
        capture("alacena-equipo")
    }
    @Test fun realRecipeDetailAndPlannerOpen() {
        main { menu.abrirDetalleReceta(receta) }
        waitFor("No cargó el detalle del catálogo") {
            menu.supportFragmentManager.findFragmentById(R.id.containerDetalleReceta)?.view
                ?.findViewById<TextView>(R.id.txtTitulo)?.text?.isNotBlank() == true
        }
        capture("receta-equipo")
        val planner = runBlocking { ApiClient.apiService.obtenerOCrearPlaneador(PlaneadorRequest(hogar, cliente)) }
        assertTrue(planner.success)
        assertNotNull(planner.PLA_ID)
        main {
            menu.startActivity(Intent(menu, PlaneadorSemanalActivity::class.java)
                .putExtra("CLI_ID", cliente).putExtra("HOG_ID", hogar)
                .putExtra("HOG_USU_ID", requireNotNull(args.getString("miembro")).toInt()))
        }
        waitFor("No abrió el planeador") {
            ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED).any { it is PlaneadorSemanalActivity }
        }
        Thread.sleep(1200)
        capture("planeador-equipo")
    }
    @Test fun notificationFiltersMatchReferenceAndKeepBounds() {
        openNotifications()
        val expected = listOf("Todas", "Proveedores", "Alacena", "Planeador", "Sistema")
        main {
            val chips = menu.findViewById<ChipGroup>(R.id.notificacionFiltros)
            assertEquals(expected, (0 until chips.childCount).map { (chips.getChildAt(it) as Chip).text.toString() })
            val root = menu.findViewById<View>(R.id.panelnotificaciones)
            val pos = IntArray(2); root.getLocationOnScreen(pos)
            val decor = menu.window.decorView
            val safe = requireNotNull(ViewCompat.getRootWindowInsets(decor)).getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            assertTrue(pos[1] >= safe.top)
            assertTrue(pos[1] + root.height <= decor.height - safe.bottom)
        }
        capture("notificaciones-todas")
        for (label in expected.drop(1)) {
            main {
                val group = menu.findViewById<ChipGroup>(R.id.notificacionFiltros)
                (0 until group.childCount).map { group.getChildAt(it) as Chip }.first { it.text.toString() == label }.performClick()
                val list = menu.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.notificaciones_de_usuario)
                assertEquals(if (label == "Sistema") 4 else 1, list.adapter?.itemCount)
            }
        }
        capture("notificaciones-sistema")
    }
    @Test fun notificationReadPersistsAndForeignUserCannotMarkIt() {
        val target = notifications().first { it.NOT_TIPO == "SISTEMA" }
        val other = requireNotNull(args.getString("otro_cliente")).toInt()
        val foreign = runBlocking { ApiClient.apiService.marcarNotificacionLeida(MarcarNotificacionLeidaRequest(target.NOT_ID, other)) }
        assertFalse(foreign.success)
        openNotifications()
        main {
            val group = menu.findViewById<ChipGroup>(R.id.notificacionFiltros)
            (0 until group.childCount).map { group.getChildAt(it) as Chip }.first { it.text == "Sistema" }.performClick()
            menu.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.notificaciones_de_usuario).post {
                menu.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.notificaciones_de_usuario)
                    .findViewHolderForAdapterPosition(0)?.itemView?.performClick()
            }
        }
        repeat(50) {
            if (notifications().first { n -> n.NOT_ID == target.NOT_ID }.NOT_LEIDA == 1) return@repeat
            Thread.sleep(100)
        }
        assertEquals(1, notifications().first { it.NOT_ID == target.NOT_ID }.NOT_LEIDA)
    }
    @Test fun invitationAcceptanceAndRejectionPersist() {
        openNotifications()
        main {
            val group = menu.findViewById<ChipGroup>(R.id.notificacionFiltros)
            (0 until group.childCount).map { group.getChildAt(it) as Chip }.first { it.text.toString() == "Sistema" }.performClick()
        }
        Thread.sleep(400)
        main { val list = menu.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.notificaciones_de_usuario); list.scrollToPosition(requireNotNull(list.adapter).itemCount - 1) }
        Thread.sleep(400)
        node(description = "Aceptar: Invitación de prueba A").performAction(AccessibilityNodeInfo.ACTION_CLICK)
        node(text = "Aceptar").performAction(AccessibilityNodeInfo.ACTION_CLICK)
        repeat(50) {
            if (notifications().first { n -> n.NOT_ID == requireNotNull(args.getString("invitacion_aceptar")).toInt() }.NOT_ESTADO == "ACEPTADA") return@repeat
            Thread.sleep(100)
        }
        assertEquals("ACEPTADA", notifications().first { it.NOT_ID == requireNotNull(args.getString("invitacion_aceptar")).toInt() }.NOT_ESTADO)
        main { val list = menu.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.notificaciones_de_usuario); list.scrollToPosition(requireNotNull(list.adapter).itemCount - 1) }
        Thread.sleep(400)
        node(description = "Rechazar: Invitación de prueba B").performAction(AccessibilityNodeInfo.ACTION_CLICK)
        node(text = "Rechazar").performAction(AccessibilityNodeInfo.ACTION_CLICK)
        Thread.sleep(700)
        assertEquals("RECHAZADA", notifications().first { it.NOT_ID == requireNotNull(args.getString("invitacion_rechazar")).toInt() }.NOT_ESTADO)
        capture("invitaciones-resueltas")
    }
}
