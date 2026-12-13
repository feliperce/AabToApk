package utils

import ca.gosyer.appdirs.AppDirs

fun getUserDataDirPath(): String {
    val appDirs = AppDirs {
        appName = "AabToApk"
        appAuthor = "feliperce"
    }
    return appDirs.getUserDataDir()
}
