// Kök build dosyası: kullanılacak eklentilerin (plugin) sürümlerini burada bir kez tanımlıyoruz.
// "apply false" = burada uygulama, sadece app modülü kullansın.
plugins {
    id("com.android.application") version "8.7.3" apply false
    id("org.jetbrains.kotlin.android") version "2.0.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21" apply false
}
