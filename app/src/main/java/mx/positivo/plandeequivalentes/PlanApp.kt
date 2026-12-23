package mx.positivo.plandeequivalentes

import android.app.Application
import mx.positivo.plandeequivalentes.data.PlanBackupRepository
import mx.positivo.plandeequivalentes.data.PlanRepository
import mx.positivo.plandeequivalentes.data.SeedImporter
import mx.positivo.plandeequivalentes.data.SettingsRepository
import mx.positivo.plandeequivalentes.data.db.AppDatabase

class PlanApp : Application() {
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
