package io.github.soclear.oneuix.ui.category

import io.github.soclear.oneuix.common.Package

enum class Category(val packageName: String) {
    Android(Package.ANDROID),
    SystemUI(Package.SYSTEMUI),
    Settings(Package.SETTINGS),
    Call(Package.DIALER),
    Camera(Package.CAMERA),
    Browser(Package.BROWSER),
    Calendar(Package.CALENDAR),
    DualApp(Package.DUAL_APP),
    Gallery(Package.GALLERY),
    GalaxyStore(Package.STORE),
    Wallet(Package.SPAY),
    SamsungHealth(Package.SHEALTH),
    HealthMonitor(Package.HEALTH_MONITOR),
    Messaging(Package.MESSAGING),
    Notes(Package.NOTES),
    PhotoRetouching(Package.PHOTO_RETOUCHING),
    SketchBook(Package.SKETCH_BOOK),
    Video(Package.VIDEO),
    WatchManager(Package.WATCH_MANAGER),
    Weather(Package.WEATHER),
}
