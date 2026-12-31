//
//  CachedAsyncImage.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 14/01/2026.
//

import SwiftUI
import AVFoundation
import Nuke

struct CachedAsyncImage<Content: View, Placeholder: View>: View {
    private let url: URL?
    private let contentAlignment: Alignment
    private let content: (Image) -> Content
    private let placeholder: () -> Placeholder
    private let imageAppearanceDuration: TimeInterval = 0.1

    @State private var loadedImage: Image?
    @State private var loadFailed = false

    /// Where the artwork sits when it does not fill the frame it was given — which happens
    /// whenever a cover's real proportions differ from the frame reserved for it, and the
    /// content mode is `.fit`. Centred by default; a book standing on a shelf wants `.bottom`,
    /// or it floats above the plank.
    init(
        url: URL?,
        contentAlignment: Alignment = .center,
        @ViewBuilder content: @escaping (Image) -> Content,
        @ViewBuilder placeholder: @escaping () -> Placeholder
    ) {
        self.url = url
        self.contentAlignment = contentAlignment
        self.content = content
        self.placeholder = placeholder
    }

    var body: some View {
        ZStack(alignment: contentAlignment) {
            if loadedImage == nil && !loadFailed {
                placeholder()
                    .transition(
                        .asymmetric(
                            insertion: .identity,
                            removal: .opacity.animation(.easeOut(duration: imageAppearanceDuration))
                        )
                    )
            }

            if let loadedImage : Image {
                content(loadedImage)
                    .transition(.opacity.animation(.easeIn(duration: imageAppearanceDuration)))
            }
        }
        .background {
            GeometryReader { proxy in
                let isSized: Bool = proxy.size.width > 0 && proxy.size.height > 0
                Color.clear
                    .task(id: isSized ? url : nil) {
                        loadFailed = false
                        guard isSized, let url else { return }
                        let targetSize: CGSize = proxy.size
                        do {
                            let uiImage: UIImage = try await ImageLoader.shared.load(
                                url: url,
                                targetSize: targetSize
                            )
                            loadedImage = Image(uiImage: uiImage)
                        } catch {
                            // **A cancelled load is not a failure.** Lazy containers recycle
                            // their cells and a list re-diffing tears views down mid-flight, both
                            // of which cancel this task — and `loadFailed` renders *nothing*, not
                            // even the placeholder, while `.task(id:)` will not run again for the
                            // same id. Latching it left permanently blank frames: a pile of
                            // covers emptying itself as soon as several books moved at once.
                            // Left alone, the state is untouched and the next appearance retries,
                            // hitting Nuke's memory cache.
                            guard isCancellation(error) == false else { return }
                            loadedImage = nil
                            loadFailed = true
                        }
                    }
            }
        }
        .id(url)
    }
}

// MARK: - Cancellation

/// Whether an error means "this load was torn down", as opposed to "this image cannot be had".
/// The distinction matters because the two are rendered differently: a failure draws nothing at
/// all, deliberately, so that a broken URL does not leave a parchment slab on screen forever.
private func isCancellation(_ error: Error) -> Bool {
    if error is CancellationError { return true }
    if let loaderError = error as? ImageLoaderError, loaderError == .canceled { return true }
    if let urlError = error as? URLError, urlError.code == .cancelled { return true }
    return Task.isCancelled
}

// MARK: - Convenience Initializers

extension CachedAsyncImage where Content == Image {
    init(
        url: URL?,
        contentAlignment: Alignment = .center,
        @ViewBuilder placeholder: @escaping () -> Placeholder
    ) {
        self.init(
            url: url,
            contentAlignment: contentAlignment,
            content: { $0 },
            placeholder: placeholder
        )
    }
}

// MARK: - ImageLoader

enum ImageLoaderError: Error, Equatable {
    case canceled
    case undecodable
}

actor ImageLoader {

    static let shared: ImageLoader = ImageLoader()

    private let pipeline: ImagePipeline

    init() {
        var configuration: ImagePipeline.Configuration = .withDataCache(
            name: "recit.imagecache",
            sizeLimit: 1024 * 1024 * 200 // 200 MB disk cache
        )

        let imageCache: ImageCache = .init(
            costLimit: 1024 * 1024 * 150, // 150 MB
            countLimit: 100 // Up to 100 images in memory
        )
        configuration.imageCache = imageCache

        self.pipeline = ImagePipeline(configuration: configuration)
    }

    /// Loads an image asynchronously with Nuke caching. The resulting image is "inflated" (decoded to pixels)
    /// before being returned, ensuring it renders quickly without scroll jank.
    func load(url: URL, targetSize: CGSize?) async throws -> UIImage {
        let request: ImageRequest = .init(url: url)

        if let cachedImage: UIImage = getCachedImage(for: request) {
            return try await processImage(cachedImage, targetSize: targetSize)
        }

        let downloadedImage: UIImage = try await downloadImage(from: url)
        cacheImage(downloadedImage, for: request)

        let processedImage: UIImage = try await processImage(downloadedImage, targetSize: targetSize)
        inflateImage(processedImage)

        return processedImage
    }

    /// The image held in memory for `url`, at the size it was downloaded, without waiting —
    /// what lets a screen opening on a cover already shown elsewhere draw it on its first frame.
    nonisolated func memoryCachedImage(for url: URL) -> UIImage? {
        pipeline.cache[ImageRequest(url: url)]?.image
    }

    /// The image at `url` as the server sent it, never resized to a frame: for a cover shown
    /// full screen, where the frame a placeholder happened to have is the wrong size to ask for.
    func loadOriginal(url: URL) async throws -> UIImage {
        let image: UIImage = try await load(url: url, targetSize: nil)
        inflateImage(image)
        return image
    }

    private func getCachedImage(for request: ImageRequest) -> UIImage? {
        pipeline.cache[request]?.image
    }

    /// Every picture is public, so none is asked for with the session's cookies (ADR 0008).
    private func downloadImage(from url: URL) async throws -> UIImage {
        let (data, _): (Data, URLResponse) = try await URLSession.cookieless.identifiedData(from: url)
        guard !Task.isCancelled else { throw ImageLoaderError.canceled }
        guard let uiImage = UIImage(data: data, scale: 1.0) else { throw ImageLoaderError.undecodable }
        guard !Task.isCancelled else { throw ImageLoaderError.canceled }
        return uiImage
    }

    private func cacheImage(_ image: UIImage, for request: ImageRequest) {
        let imageContainer: ImageContainer = .init(image: image)
        pipeline.cache[request] = imageContainer
    }

    private func processImage(_ image: UIImage, targetSize: CGSize?) async throws -> UIImage {
        guard let targetSize else { return image }

        let screenScale: CGFloat = await UIScreen.main.scale
        guard shouldResize(image, targetSize: targetSize, screenScale: screenScale) else {
            return image
        }

        guard !Task.isCancelled else { throw ImageLoaderError.canceled }

        if let resizedImage = resizedImage(uiImage: image, scale: screenScale, targetSize: targetSize) {
            return resizedImage
        }

        return image
    }

    private func shouldResize(_ image: UIImage, targetSize: CGSize, screenScale: CGFloat) -> Bool {
        image.size.width > targetSize.width * screenScale
            || image.size.height > targetSize.height * screenScale
    }

    private func inflateImage(_ image: UIImage) {
        // Inflate the UIImage by forcing decode to pixels
        // https://developer.apple.com/forums/thread/653738
        _ = image.cgImage?.dataProvider?.data
    }

    /// Resizes an image to fit within the target size while maintaining aspect ratio.
    /// https://nshipster.com/image-resizing/
    private func resizedImage(
        uiImage: UIImage,
        scale: CGFloat,
        targetSize: CGSize
    ) -> UIImage? {
        let scaledTargetSize: CGSize = .init(
            width: targetSize.width * scale,
            height: targetSize.height * scale
        )
        let scaledBounds: CGRect = AVMakeRect(
            aspectRatio: uiImage.size,
            insideRect: CGRect(origin: .zero, size: scaledTargetSize)
        )
        let format: UIGraphicsImageRendererFormat = .init()
        format.scale = scale
        let renderer: UIGraphicsImageRenderer = .init(
            bounds: scaledBounds,
            format: format
        )
        return renderer.image { _ in
            uiImage.draw(in: scaledBounds)
        }
    }
}
