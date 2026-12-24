# Keeps file names and line numbers in crash reports.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# kotlinx-datetime refers to a class that Android does not have, only to describe a time zone as text.
-dontwarn java.time.zone.ZoneRulesProvider
