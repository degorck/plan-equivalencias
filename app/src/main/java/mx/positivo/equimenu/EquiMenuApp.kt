package mx.positivo.equimenu

import android.app.Application
import mx.positivo.equimenu.data.PlanBackupRepository
import mx.positivo.equimenu.data.PlanRepository
import mx.positivo.equimenu.data.SeedImporter
import mx.positivo.equimenu.data.SettingsRepository
import mx.positivo.equimenu.data.db.AppDatabase

class EquiMenuApp : Application() {
    lateinit var database: AppDatabase
        private set
    lateinit var repository: PlanRepository
        private set
    lateinit var settings: SettingsRepository
        private set
    lateinit var seedImporter: SeedImporter
        private set
    lateinit var backupRepository: PlanBackupRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = AppDatabase.build(this)
        repository = PlanRepository(database)
        settings = SettingsRepository(this)
        seedImporter = SeedImporter(this, database, settings)
        backupRepository = PlanBackupRepository(this, database, settings, seedImporter)
    }
}
