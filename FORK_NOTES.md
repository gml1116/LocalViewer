# LocalViewer Plus: provenance and modifications

This community fork builds on LocalViewer and embeds selected Next Player modules in the same Android application. LocalViewer's existing browser, library, thumbnails and authentication remain the host. The upstream authors retain credit for their original code and features. `gml1116` maintains the integration changes listed below; upstream endorsement is not implied.

这是在 LocalViewer 和 Next Player 原作者代码上完善的社区修改版，并非从零编写。原作者署名、许可证及历史记录予以保留。

## Source citation

| Source | Exact reference | Use in this fork |
| --- | --- | --- |
| LocalViewer, by its contributors, including the inherited EhViewer work credited in NOTICE | [zmz125000/LocalViewer, tag 1.14.2, commit aaa815a](https://github.com/zmz125000/LocalViewer/tree/aaa815a7b95d6f67dc7de843e0add059b81511ea) | Host application and existing browsing, thumbnail, database, authentication and native code. |
| Next Player, by the Next Player contributors | [anilbeesetti/nextplayer at f0a8d72](https://github.com/anilbeesetti/nextplayer/tree/f0a8d72c7c8fe5b4129186d7e0302ac4187c5496) | Original playback implementation; the source declares version 0.21.0, without asserting a release tag. |
| Imported Next Player Plus snapshot | [gml1116/nextplayer at f3f61f4](https://github.com/gml1116/nextplayer/tree/f3f61f4f2cfe4499fe2ca62ce2a4732750693e79) | Selected modules under `nextplayer/`, followed by the integration changes recorded below. |

See [CITATION.cff](CITATION.cff), [NOTICE](NOTICE), [LICENSE](LICENSE), [nextplayer/UPSTREAM.txt](nextplayer/UPSTREAM.txt) and [nextplayer/LICENSE](nextplayer/LICENSE). Both projects retain their GNU GPL v3.0 licenses and pre-existing third-party notices. The attribution applies to the original work, not just the source files modified here.

## Modification record — 2026-12-03

- Route internal video launches to an embedded Next Player activity; no separate Next Player installation is required.
- Initialize the embedded playback dependencies in the host application and add lifecycle hooks for host playback history and progress.
- Adapt local, SMB and WebDAV items to stable internal content URIs, preserving credentials in the host, Chinese paths, queue selection and cross-directory queue entries. Open authenticated streams lazily.
- Preserve host browsing and thumbnails; add LocalViewer Plus identity and English/Chinese player labels.
- Align shared Android dependencies and enforce the matching Compose alpha platform to fix the reproduced SMB/WebDAV add-dialog `CustomStyle.applyStyle` crash.
- Add host queue/path tests and dialog tests covering opening, Chinese input, cancellation and reopening.

The standalone Next Player recursive-scanning screen is not imported into LocalViewer. This integration consumes the queue supplied by LocalViewer and retains its browsing UI. The embedded modules exclude Next Player's independent app and launcher. Work is on `codex/embedded-next-player`.

## Verification and limits

### Additional controls integration — 2026-12-03

The host General settings now expose long-press acceleration and Material You controls using the embedded playback preference repository. Long-press acceleration defaults to 2× when the preference is absent; an explicitly saved disabled value is preserved. Releasing or cancelling a hold restores the prior speed, including speeds other than 1×. Gesture state and pointer handlers follow setting changes. English, Simplified Chinese and Traditional Chinese labels are supplied.

The dedicated `embedded-player.yml` workflow builds Android/player sources using the same checksum-verified official native libraries described below. Its cloud-signed debug APK is a build intermediate; delivery is signed locally with the existing installation certificate. Personal signing keys are not uploaded.

Validation run: [47099391468](https://github.com/gml1116/LocalViewer/actions/runs/47099391468), source commit `cb3de1a7ff1e463f75c20f9ed6ca851a332d592a`. All 6 new checks passed: 2 preference/default persistence tests, 1 settings UI test and 3 temporary-speed tests. Together with the existing host/player checks, 218 of 219 tests passed; none were skipped. APK assembly and formatting checks succeeded, but the workflow correctly remains failed because of the screenshot timeout listed below. This is not a fully passing suite. The runtime source is unchanged by this validation-note update.

- Latest host integration checks: 3 queue/path tests and 2 SMB/WebDAV dialog tests passed.
- Android debug APK compilation, Spotless and the checked player/UI ktlint checks passed.
- Latest player suite: 211 of 212 tests passed; `VerticalProgressViewTest.disabledMaterialYouUsesThinWhiteTrack` timed out waiting for a Robolectric screenshot. This is the same failure observed before the controls addition, including an earlier isolated rerun. This suite is not reported as fully passing.
- Earlier full host suite: 1,204 passed, 16 failed and 16 skipped out of 1,236. Failures included initialization problems and assertion mismatches. No clean-baseline comparison established that every failure was pre-existing, and the entire suite was not repeated for publication.
- No connected phone, functional emulator or real SMB/WebDAV server was available. Device playback remains unverified.

## Native build provenance

The supplied debug APK rebuilt Android/player sources but reused unchanged `libehviewer.so` and `libffmpegJNI.so` from the [official LocalViewer 1.14.2 arm64 APK](https://github.com/zmz125000/LocalViewer/releases/download/1.14.2/LocalViewer-1.14.2-default-arm64-v8a.apk). Its SHA-256 was checked against official release metadata:

`1e57a1c68d404dc98bd8053dc4ffbad4014c16caed97c368206fed2262131e9f`

These binaries are not committed. For the equivalent optional build path, verify that APK, extract only those two libraries into `<prebuilt-directory>/arm64-v8a/`, and pass `-Plocalviewer.prebuiltNativeDir=<absolute-prebuilt-directory>`. Without that property the existing native-source build remains enabled and requires the upstream native toolchain. This does not claim a complete native rebuild.

The verified local build used JDK 26, Gradle 9.9.0 and SDK/Build Tools 37. Keep local SDK paths, personal credentials, new signing keys, generated APKs, native binaries and build caches out of commits. Existing files inherited from upstream remain attributable to upstream history.
