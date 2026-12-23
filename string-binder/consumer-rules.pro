# StringBinder - Keep generated decrypt classes
-keep class **.StringBinder { *; }
-keep class io.github.lapdv3012.stringbinder.** { *; }

# Keep all StringBinder implementation classes
-keep class * implements io.github.lapdv3012.stringbinder.IStringBinder { *; }
