import XCTest
import SwiftData
@testable import Agasthiyar

@MainActor
final class AppRulesRepositoryTests: XCTestCase {
    private func makeRepository() -> AppRulesRepository {
        AppRulesRepository(context: PersistenceController.inMemory().mainContext)
    }

    func testUnknownAppDefaultsToOff() throws {
        let repo = makeRepository()
        XCTAssertEqual(try repo.getMode(id: "com.example.unknown"), .off)
    }

    func testSetModeThenGetModeRoundTrips() throws {
        let repo = makeRepository()
        try repo.setMode(id: "com.instagram.mac", displayName: "Instagram", mode: .restricted)
        XCTAssertEqual(try repo.getMode(id: "com.instagram.mac"), .restricted)

        try repo.setMode(id: "com.instagram.mac", displayName: "Instagram", mode: .block)
        XCTAssertEqual(try repo.getMode(id: "com.instagram.mac"), .block)
    }

    func testSetWorkOnNewEntryDefaultsModeToOff() throws {
        let repo = makeRepository()
        try repo.setWork(id: "com.slack.mac", displayName: "Slack", isWork: true)

        let entity = try repo.getEntity(id: "com.slack.mac")
        XCTAssertEqual(entity?.mode, .off)
        XCTAssertEqual(entity?.isWork, true)
    }

    func testSetWorkOnExistingEntryPreservesMode() throws {
        let repo = makeRepository()
        try repo.setMode(id: "com.example.app", displayName: "Example", mode: .restricted)

        try repo.setWork(id: "com.example.app", displayName: "Example", isWork: true)

        let entity = try repo.getEntity(id: "com.example.app")
        XCTAssertEqual(entity?.mode, .restricted, "setWork must not clobber an existing mode")
        XCTAssertEqual(entity?.isWork, true)
    }

    func testFetchAllReturnsEveryTrackedApp() throws {
        let repo = makeRepository()
        try repo.setMode(id: "a", displayName: "A", mode: .block)
        try repo.setMode(id: "b", displayName: "B", mode: .restricted)

        let all = try repo.fetchAll()
        XCTAssertEqual(Set(all.map(\.id)), ["a", "b"])
    }
}
