# R8 keep rules for Indexium. The Android and AndroidX consumer rules cover the manifest components
# (MainActivity), ViewModel construction and Compose; this file only holds what the app itself needs.

# Stack traces from release builds stay readable once retraced with the mapping file.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Nothing else is looked up by class or member name at runtime: no serialization libraries, no Class.forName,
# no broadcast receivers or services. Resource lookups by name (IconPacks.getIdentifier) address other apps'
# icon packs, not this app's own resources, so resource shrinking does not affect them.
