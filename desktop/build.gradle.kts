plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.compose")
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    // デスクトップ側で org.json を使うためのライブラリ
    implementation("org.json:json:20240303")
    implementation(compose.material3)
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.8.1")
}

compose.desktop {
    application {
        mainClass = "com.example.boardgame.desktop.MainKt"
    }
}

sourceSets {
    main {
        kotlin {
            srcDir("../app/src/main/java/com/example/boardgame/core")
            srcDir("../app/src/main/java/com/example/boardgame/ai")
            srcDir("../app/src/main/java/com/example/boardgame/ui")
            exclude("**/YakuRuleLoader.kt")
            exclude("**/UserSettings.kt")
            exclude("**/MainActivity.kt")
        }
        resources {
            srcDir("../app/src/main/assets")
        }
    }
}