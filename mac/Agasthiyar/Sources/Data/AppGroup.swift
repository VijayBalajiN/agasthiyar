import Foundation

/// Shared container identifier so the main app and every extension (Shield config/action,
/// DeviceActivityMonitor, Safari extension — added in later build-order steps) read the same
/// local settings/mode data. Must match the App Group entitlement in project.yml.
enum AppGroup {
    static let identifier = "group.com.agasthiyar.guard"

    static var containerURL: URL {
        guard let url = FileManager.default.containerURL(forSecurityApplicationGroupIdentifier: identifier) else {
            fatalError("App Group '\(identifier)' is not provisioned — check the entitlement in project.yml and Signing & Capabilities.")
        }
        return url
    }

    static var userDefaults: UserDefaults {
        guard let defaults = UserDefaults(suiteName: identifier) else {
            fatalError("Could not open UserDefaults suite for App Group '\(identifier)'.")
        }
        return defaults
    }
}
