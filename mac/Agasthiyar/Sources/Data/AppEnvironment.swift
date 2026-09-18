import Foundation
import SwiftData

/// Manual service locator, mirroring Android's `AgasthiyarApplication` (no DI framework there
/// either — Hilt was deliberately skipped in favor of a plain application-scoped container).
@MainActor
final class AppEnvironment {
    static let shared = AppEnvironment(modelContainer: PersistenceController.shared)

    let modelContainer: ModelContainer
    let settingsStore: SettingsStore
    let appRulesRepository: AppRulesRepository
    let overrideHistoryRepository: OverrideHistoryRepository
    let scheduleRepository: ScheduleRepository
    let apiKeyStore: SecureApiKeyStore

    init(modelContainer: ModelContainer) {
        self.modelContainer = modelContainer
        let context = modelContainer.mainContext
        let settingsStore = SettingsStore()
        self.settingsStore = settingsStore
        self.appRulesRepository = AppRulesRepository(context: context)
        self.overrideHistoryRepository = OverrideHistoryRepository(context: context, settingsStore: settingsStore)
        self.scheduleRepository = ScheduleRepository(context: context, settingsStore: settingsStore)
        self.apiKeyStore = SecureApiKeyStore()
    }
}
