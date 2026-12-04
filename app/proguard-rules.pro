# Waiting For Moranis
# Copyright (C) 2020-2026
#
# This program is free software: you can redistribute it and/or modify
# it under the terms of the GNU Affero General Public License as published by
# the Free Software Foundation, either version 3 of the License, or
# (at your option) any later version.
#
# This program is distributed in the hope that it will be useful,
# but WITHOUT ANY WARRANTY; without even the implied warranty of
# MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
# GNU Affero General Public License for more details.
#
# You should have received a copy of the GNU Affero General Public License
# along with this program. If not, see <http://www.gnu.org/licenses/>.


# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile

# Please add these rules to your existing keep rules in order to suppress warnings.
# This is generated automatically by the Android Gradle plugin.

# OKHttp5 proguard rules
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Shrink and optimize only: readable stack traces, and no renaming for Jackson's reflection to trip on
-dontobfuscate

# Jackson maps TMDB payloads and stored JSON onto these classes through reflection, generic signatures included
-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations,AnnotationDefault
-keep class org.adrienbricchi.waitingformoranis.models.** { *; }
-keep class org.adrienbricchi.waitingformoranis.service.tmdb.Tmdb* { *; }
-keep class org.adrienbricchi.waitingformoranis.service.tmdb.Tmdb*$* { *; }
-keep,allowobfuscation,allowshrinking class tools.jackson.core.type.TypeReference
-keep,allowobfuscation,allowshrinking class * extends tools.jackson.core.type.TypeReference

# Jackson only reads these JavaBeans annotations when present, Android has none
-dontwarn java.beans.ConstructorProperties
-dontwarn java.beans.Transient
