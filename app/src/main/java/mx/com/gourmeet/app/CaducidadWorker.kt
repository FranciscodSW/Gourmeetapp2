package mx.com.gourmeet.app

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import mx.com.gourmeet.app.data.api.ApiClient
import mx.com.gourmeet.app.data.models.ListarAlacenasRequest
import mx.com.gourmeet.app.data.models.ListarIngredientesAlacenaRequest
import mx.com.gourmeet.app.utils.SesionUsuario
import java.util.concurrent.TimeUnit

class CaducidadWorker(
    private val appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val userId = SesionUsuario.obtenerId(appContext)
        if (userId <= 0) {
            return Result.success()
        }

        try {
            val alacenasResponse = ApiClient.apiService.listarAlacenas(
                ListarAlacenasRequest(ALC_CLI_ID = userId)
            )

            if (alacenasResponse.success) {
                for (alacena in alacenasResponse.alacenas) {
                    try {
                        val ingredientesResponse = ApiClient.apiService.listarIngredientesAlacena(
                            ListarIngredientesAlacenaRequest(
                                ALC_ID = alacena.ALC_ID,
                                ALC_CLI_ID = userId
                            )
                        )

                        if (ingredientesResponse.success) {
                            for (ingrediente in ingredientesResponse.ingredientes) {
                                NotificacionesAlacenaManager.evaluarYNotificarIngrediente(
                                    appContext,
                                    ingrediente
                                )
                            }
                        }
                    } catch (e: Exception) {
                        Log.e("CaducidadWorker", "Error evaluando ingredientes de alacena ${alacena.ALC_ID}", e)
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("CaducidadWorker", "Error consultando alacenas", e)
            return Result.retry()
        }

        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "caducidad_ingredientes_work"

        fun programarTrabajo(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val workRequest = PeriodicWorkRequestBuilder<CaducidadWorker>(
                12, TimeUnit.HOURS
            ).setConstraints(constraints).build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                workRequest
            )
        }

        fun ejecutarAhora(context: Context) {
            val workRequest = OneTimeWorkRequestBuilder<CaducidadWorker>().build()
            WorkManager.getInstance(context).enqueue(workRequest)
        }
    }
}
