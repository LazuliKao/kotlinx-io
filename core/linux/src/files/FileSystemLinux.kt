/*
 * Copyright 2010-2023 JetBrains s.r.o. and Kotlin Programming Language contributors.
 * Use of this source code is governed by the Apache 2.0 license that can be found in the LICENSE.txt file.
 */

package kotlinx.io.files

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.cstr
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.toKString
public fun __xpg_basename(path: String): String {
    if (path.isEmpty()) return ""
    var cleanPath = path
    while (cleanPath.isNotEmpty() && (cleanPath.endsWith('/') || cleanPath.endsWith('\\'))) {
        cleanPath = cleanPath.dropLast(1)
    }
    val lastSeparator = maxOf(cleanPath.lastIndexOf('/'), cleanPath.lastIndexOf('\\'))
    return if (lastSeparator == -1) cleanPath else cleanPath.substring(lastSeparator + 1)
}

@OptIn(ExperimentalForeignApi::class)
internal actual fun dirnameImpl(path: String): String {
    if (!path.contains(SystemPathSeparator)) {
        return ""
    }
    memScoped {
        return dirname(path.cstr.ptr)?.toKString() ?: ""
    }
}

internal actual fun basenameImpl(path: String): String {
    return __xpg_basename(path)
}

internal actual fun isAbsoluteImpl(path: String): Boolean = path.startsWith('/')

