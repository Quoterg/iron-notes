# JNA and the UniFFI bindings use reflection (structures, callbacks, native method lookup).
-dontwarn java.awt.**
-keep class com.sun.jna.** { *; }
-keepclassmembers class * extends com.sun.jna.** { public *; }
-keep class io.github.quoterg.ironnotes.core.** { *; }

# The open screens are kept in Android's saved state (AppState.save). A restored `data object` (Screen.Muscles)
# becomes the one object again through readResolve, which only Java serialization calls: R8 sees it as unused.
-keepclassmembers class io.github.quoterg.ironnotes.next.Screen$* {
    private java.lang.Object readResolve();
}
