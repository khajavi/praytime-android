package io.github.khajavi.praytime.appfunctions

import android.app.Application
import android.os.CancellationSignal
import androidx.appfunctions.AppFunctionData
import androidx.appfunctions.AppFunctionInvalidArgumentException
import androidx.appfunctions.AppFunctionName
import androidx.appfunctions.ExecuteAppFunctionRequest
import androidx.appfunctions.ExecuteAppFunctionResponse
import androidx.appfunctions.ExperimentalAppFunctionsApi
import androidx.appfunctions.metadata.AppFunctionMetadata
import androidx.appfunctions.metadata.AppFunctionPackageMetadata
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import io.github.khajavi.praytime.PrayTimeApplication
import io.github.khajavi.praytime.model.CalculationSettings
import io.github.khajavi.praytime.model.GeoLocation
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.suspendCancellableCoroutine
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.coroutines.resume

/**
 * End-to-end instrumented test executing the KSP-generated [PrayTimeAppFunctionService]
 * directly on an Android 16+ (API 36+) device/emulator with real AppFunctionData serialization,
 * real Jetpack DataStore persistence, and real AppFunctionException handling.
 */
@OptIn(ExperimentalAppFunctionsApi::class)
@RunWith(AndroidJUnit4::class)
class PrayTimeAppFunctionServiceTest {

    private lateinit var app: PrayTimeApplication
    private lateinit var service: PrayTimeAppFunctionService
    private lateinit var inventory: `$BasePrayTimeAppFunctionService_AppFunctionInventory`
    private lateinit var originalLocation: GeoLocation
    private lateinit var originalSettings: CalculationSettings

    @Before
    fun setUp() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        app = instrumentation.targetContext.applicationContext as PrayTimeApplication
        runBlocking {
            originalLocation = app.container.settingsRepository.getLocation()
            originalSettings = app.container.settingsRepository.getSettings()
            app.container.settingsRepository.updateLocation(GeoLocation.TEHRAN)
            app.container.settingsRepository.resetToDefaults()
        }

        inventory = `$BasePrayTimeAppFunctionService_AppFunctionInventory`()

        instrumentation.runOnMainSync {
            service = PrayTimeAppFunctionService()
            // Attach real Application context via Service.attachBaseContext/mApplication reflection
            val attachMethod = android.app.Service::class.java.getDeclaredMethod(
                "attach",
                android.content.Context::class.java,
                Class.forName("android.app.ActivityThread"),
                String::class.java,
                android.os.IBinder::class.java,
                Application::class.java,
                Any::class.java
            )
            attachMethod.isAccessible = true
            attachMethod.invoke(service, app, null, service.javaClass.name, null, app, null)
            service.onCreate()
        }
    }

    @After
    fun tearDown() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            if (::service.isInitialized) {
                service.onDestroy()
            }
        }
        runBlocking {
            app.container.settingsRepository.updateLocation(originalLocation)
            app.container.settingsRepository.updateSettings(originalSettings)
        }
    }

    @Test
    fun inventoryAndPackagedSchemaExposeAll12Functions() {
        val functionIds = inventory.functionIdToMetadataMap.keys
        assertThat(functionIds).hasSize(12)
        assertThat(functionIds).contains(PrayTimeAppFunctionService.FUNCTION_ID_GET_PRAYER_TIME)
        assertThat(functionIds).contains(PrayTimeAppFunctionService.FUNCTION_ID_SET_CITY_LOCATION)
        assertThat(functionIds).contains(PrayTimeAppFunctionService.FUNCTION_ID_UPDATE_PRAYER_KEY_SETTINGS)
        assertThat(functionIds).contains(PrayTimeAppFunctionService.FUNCTION_ID_RESET_SETTINGS)

        val xmlText = app.assets.open("praytime_app_function_service.xml").bufferedReader().use { it.readText() }
        assertThat(xmlText).contains("getPrayerTime")
        assertThat(xmlText).contains("When is Maghrib?")

        val xsdText = app.assets.open("app_functions_schema.xsd").bufferedReader().use { it.readText() }
        assertThat(xsdText).isNotEmpty()
    }

    @Test
    fun getPrayerTimeMaghribReturnsExactTimeThroughAppFunctionService() = runBlocking {
        val metadata = requireMetadata(PrayTimeAppFunctionService.FUNCTION_ID_GET_PRAYER_TIME)
        val params = AppFunctionData.Builder(metadata.parameters, metadata.components)
            .setString("prayerKey", "maghrib")
            .setString("dateIso", "2026-10-16")
            .setBoolean("includeSeconds", true)
            .build()

        val response = execute(metadata, params)
        assertThat(response).isInstanceOf(ExecuteAppFunctionResponse.Success::class.java)
        val data = (response as ExecuteAppFunctionResponse.Success).returnValue
            .getAppFunctionData(ExecuteAppFunctionResponse.Success.PROPERTY_RETURN_VALUE)!!

        assertThat(data.getString("prayerKey")).isEqualTo("maghreb")
        assertThat(data.getString("timeAscii")).isEqualTo("17:46:11")
        assertThat(data.getString("timeFormatted")).isEqualTo("۱۷:۴۶:۱۱")
        assertThat(data.getBoolean("usedSavedLocation")).isTrue()
    }

    @Test
    fun getPrayerTimeWithCityOverrideLeavesDataStoreUnchanged() = runBlocking {
        val metadata = requireMetadata(PrayTimeAppFunctionService.FUNCTION_ID_GET_PRAYER_TIME)
        val params = AppFunctionData.Builder(metadata.parameters, metadata.components)
            .setString("prayerKey", "fajr")
            .setString("dateIso", "2026-10-16")
            .setString("cityName", "Mashhad")
            .setBoolean("includeSeconds", true)
            .build()

        val response = execute(metadata, params)
        assertThat(response).isInstanceOf(ExecuteAppFunctionResponse.Success::class.java)
        val data = (response as ExecuteAppFunctionResponse.Success).returnValue
            .getAppFunctionData(ExecuteAppFunctionResponse.Success.PROPERTY_RETURN_VALUE)!!

        assertThat(data.getString("cityName")).isEqualTo("مشهد")
        assertThat(data.getString("timeAscii")).isEqualTo("04:15:05")
        assertThat(data.getBoolean("usedSavedLocation")).isFalse()
        assertThat(app.container.settingsRepository.getLocation().cityName).isEqualTo("تهران")
    }

    @Test
    fun getPrayerTimeRejectsUnknownKeyWithRealAppFunctionException() = runBlocking {
        val metadata = requireMetadata(PrayTimeAppFunctionService.FUNCTION_ID_GET_PRAYER_TIME)
        val params = AppFunctionData.Builder(metadata.parameters, metadata.components)
            .setString("prayerKey", "not_a_valid_prayer")
            .build()

        val response = execute(metadata, params)
        assertThat(response).isInstanceOf(ExecuteAppFunctionResponse.Error::class.java)
        val error = (response as ExecuteAppFunctionResponse.Error).error
        assertThat(error).isInstanceOf(AppFunctionInvalidArgumentException::class.java)
    }

    @Test
    fun setCityLocationAndGuardedResetPersistThroughRealDataStore() = runBlocking {
        val setCityMeta = requireMetadata(PrayTimeAppFunctionService.FUNCTION_ID_SET_CITY_LOCATION)
        val setCityParams = AppFunctionData.Builder(setCityMeta.parameters, setCityMeta.components)
            .setString("cityName", "Shiraz")
            .build()
        val setCityResp = execute(setCityMeta, setCityParams)
        assertThat(setCityResp).isInstanceOf(ExecuteAppFunctionResponse.Success::class.java)
        assertThat(app.container.settingsRepository.getLocation().cityName).isEqualTo("شیراز")

        val resetMeta = requireMetadata(PrayTimeAppFunctionService.FUNCTION_ID_RESET_SETTINGS)
        val unconfirmedParams = AppFunctionData.Builder(resetMeta.parameters, resetMeta.components)
            .setBoolean("confirm", false)
            .build()
        val unconfirmedResp = execute(resetMeta, unconfirmedParams) as ExecuteAppFunctionResponse.Success
        val unconfirmedData = unconfirmedResp.returnValue
            .getAppFunctionData(ExecuteAppFunctionResponse.Success.PROPERTY_RETURN_VALUE)!!
        assertThat(unconfirmedData.getBoolean("success")).isFalse()
        assertThat(app.container.settingsRepository.getLocation().cityName).isEqualTo("شیراز")

        val confirmedParams = AppFunctionData.Builder(resetMeta.parameters, resetMeta.components)
            .setBoolean("confirm", true)
            .build()
        val confirmedResp = execute(resetMeta, confirmedParams) as ExecuteAppFunctionResponse.Success
        val confirmedData = confirmedResp.returnValue
            .getAppFunctionData(ExecuteAppFunctionResponse.Success.PROPERTY_RETURN_VALUE)!!
        assertThat(confirmedData.getBoolean("success")).isTrue()
        assertThat(app.container.settingsRepository.getLocation().cityName).isEqualTo("تهران")
    }

    private fun requireMetadata(functionId: String): AppFunctionMetadata {
        val cm = inventory.functionIdToMetadataMap[functionId]
        assertThat(cm).isNotNull()
        val m = cm!!
        return AppFunctionMetadata(
            name = AppFunctionName(app.packageName, m.id),
            schema = m.schema,
            parameters = m.parameters,
            response = m.response,
            packageMetadata = AppFunctionPackageMetadata(
                packageName = app.packageName,
                components = inventory.componentsMetadata
            ),
            description = m.description,
            scope = m.scope,
            accessLevel = m.accessLevel,
            isCompatEnforcementEnabled = m.isCompatEnforcementEnabled
        )
    }

    private suspend fun execute(
        metadata: AppFunctionMetadata,
        parameters: AppFunctionData
    ): ExecuteAppFunctionResponse {
        val request = ExecuteAppFunctionRequest(
            targetPackageName = app.packageName,
            functionIdentifier = metadata.id,
            functionParameters = parameters
        )
        return suspendCancellableCoroutine { cont ->
            service.onExecuteFunction(
                request = request,
                metadata = metadata,
                cancellationSignal = CancellationSignal()
            ) { response ->
                cont.resume(response)
            }
        }
    }
}
