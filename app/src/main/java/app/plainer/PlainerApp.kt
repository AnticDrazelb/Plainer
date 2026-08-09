package app.plainer

import android.app.Application
import android.content.Context
import org.osmdroid.config.Configuration
import java.io.File

class PlainerApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        configureMapTiles()
        container.start()
    }

    /**
     * Keep osmdroid's cache on internal storage: it avoids the storage permission
     * entirely, and plenty of head units have no usable external volume.
     */
    private fun configureMapTiles() {
        runCatching {
            val config = Configuration.getInstance()
            config.load(this, getSharedPreferences("osmdroid", Context.MODE_PRIVATE))
            config.userAgentValue = packageName
            val base = File(filesDir, "osmdroid")
            config.osmdroidBasePath = base
            config.osmdroidTileCache = File(base, "tiles")
        }
    }

    companion object {
        fun container(context: Context): AppContainer =
            (context.applicationContext as PlainerApp).container
    }
}
