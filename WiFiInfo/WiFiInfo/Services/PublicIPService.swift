import Foundation

/// Looks up the address the internet sees this device as.
///
/// This is the only part of the app that leaves the device, so it is never run
/// automatically — the user taps a button for it.
struct PublicIPService {
    enum LookupError: LocalizedError {
        case badResponse

        var errorDescription: String? {
            switch self {
            case .badResponse: return "Couldn't read a public IP from the response."
            }
        }
    }

    private let endpoint = URL(string: "https://api.ipify.org?format=json")!

    func fetch() async throws -> String {
        var request = URLRequest(url: endpoint)
        request.timeoutInterval = 10
        request.cachePolicy = .reloadIgnoringLocalCacheData

        let (data, response) = try await URLSession.shared.data(for: request)
        guard let http = response as? HTTPURLResponse, (200..<300).contains(http.statusCode) else {
            throw LookupError.badResponse
        }

        struct Payload: Decodable { let ip: String }
        guard let payload = try? JSONDecoder().decode(Payload.self, from: data),
              !payload.ip.isEmpty else {
            throw LookupError.badResponse
        }
        return payload.ip
    }
}
