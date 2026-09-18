import XCTest
@testable import Agasthiyar

final class SecureApiKeyStoreTests: XCTestCase {
    override func tearDown() {
        SecureApiKeyStore().clearApiKey()
        super.tearDown()
    }

    func testNoKeySetReturnsNil() {
        let store = SecureApiKeyStore()
        store.clearApiKey()
        XCTAssertNil(store.getApiKey())
    }

    func testSetThenGetRoundTrips() {
        let store = SecureApiKeyStore()
        store.setApiKey("sk-ant-test-key-12345")
        XCTAssertEqual(store.getApiKey(), "sk-ant-test-key-12345")
    }

    func testSetTrimsWhitespace() {
        let store = SecureApiKeyStore()
        store.setApiKey("  sk-ant-test-key-with-spaces  \n")
        XCTAssertEqual(store.getApiKey(), "sk-ant-test-key-with-spaces")
    }

    func testUpdatingAnExistingKeyOverwrites() {
        let store = SecureApiKeyStore()
        store.setApiKey("sk-ant-first")
        store.setApiKey("sk-ant-second")
        XCTAssertEqual(store.getApiKey(), "sk-ant-second")
    }

    func testClearRemovesTheKey() {
        let store = SecureApiKeyStore()
        store.setApiKey("sk-ant-to-be-cleared")
        store.clearApiKey()
        XCTAssertNil(store.getApiKey())
    }
}
