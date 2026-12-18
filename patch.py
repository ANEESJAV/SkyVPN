#!/usr/bin/env python3
"""Sky VPN ke chhote badlaav ics-openvpn par lagata hai. Har badlaav check hota hai;
agar upstream badal gaya ho to build yahin ruk kar wajah batata hai."""
import pathlib
import sys

ROOT = pathlib.Path(sys.argv[1] if len(sys.argv) > 1 else ".")


def patch(rel, pairs):
    p = ROOT / rel
    text = p.read_text()
    for old, new in pairs:
        if old not in text:
            raise SystemExit(f"PATCH FAILED in {rel}: not found:\n{old[:300]}")
        text = text.replace(old, new, 1)
    p.write_text(text)
    print(f"patched {rel}")


# ---------- main/build.gradle.kts ----------
patch("main/build.gradle.kts", [
    # Compose plugin
    (
        'plugins {\n    alias(libs.plugins.android.application)\n}',
        'plugins {\n    alias(libs.plugins.android.application)\n'
        '    id("org.jetbrains.kotlin.plugin.compose") version "2.4.10"\n}',
    ),
    # Compose on karo
    (
        "    buildFeatures {\n        aidl = true\n        buildConfig = true\n    }",
        "    buildFeatures {\n        aidl = true\n        buildConfig = true\n        compose = true\n    }",
    ),
    # yourvpn flavor (Sky VPN) + apna applicationId, naam, version
    (
        '        create("skeleton") {\n            dimension = "implementation"\n        }',
        '        create("skeleton") {\n            dimension = "implementation"\n        }\n\n'
        '        create("yourvpn") {\n'
        '            dimension = "implementation"\n'
        '            applicationId = "com.yourvpn.app"\n'
        '            minSdk = 24\n'
        '            versionCode = 1\n'
        '            versionName = "1.0"\n'
        '        }',
    ),
    # SWIG sirf ui flavor ke liye (Sky VPN OpenVPN 2 istemal karti hai, OpenVPN 3 nahi)
    (
        "    onVariants(selector().all()) { variant ->\n"
        "        val execTask = registerGenSwigTask(variant.name, variant.name.replace(\"-\", \"/\"))",
        "    onVariants(selector().all()) { variant ->\n"
        "        if (!variant.name.startsWith(\"ui\")) return@onVariants\n"
        "        val execTask = registerGenSwigTask(variant.name, variant.name.replace(\"-\", \"/\"))",
    ),
    # Sky VPN ki dependencies
    (
        "fun DependencyHandler.uiImplementation(dependencyNotation: Any): Dependency? =\n"
        "    add(\"uiImplementation\", dependencyNotation)",
        "fun DependencyHandler.uiImplementation(dependencyNotation: Any): Dependency? =\n"
        "    add(\"uiImplementation\", dependencyNotation)\n\n"
        "dependencies {\n"
        "    val composeBom = platform(\"androidx.compose:compose-bom:2026.12.00\")\n"
        "    add(\"yourvpnImplementation\", composeBom)\n"
        "    add(\"yourvpnImplementation\", \"androidx.compose.ui:ui\")\n"
        "    add(\"yourvpnImplementation\", \"androidx.compose.material3:material3\")\n"
        "    add(\"yourvpnImplementation\", \"androidx.compose.animation:animation\")\n"
        "    add(\"yourvpnImplementation\", \"androidx.activity:activity-compose:1.13.0\")\n"
        "    add(\"yourvpnImplementation\", libs.kotlin)\n"
        "    add(\"yourvpnImplementation\", \"org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2\")\n"
        "    add(\"yourvpnImplementation\", \"com.wireguard.android:tunnel:1.0.20260102\")\n"
        "}",
    ),
])

# ---------- main/src/main/cpp/CMakeLists.txt ----------
# OpenVPN 3 + SWIG sirf tab, jab flavor skeleton/yourvpn na ho (dono OpenVPN 2 only hain)
patch("main/src/main/cpp/CMakeLists.txt", [
    (
        'if (NOT ${CMAKE_LIBRARY_OUTPUT_DIRECTORY} MATCHES "build/intermediates/cmake/.*skeleton.*/")\n'
        "    FIND_PACKAGE(SWIG 3.0 REQUIRED)",
        'if (NOT ${CMAKE_LIBRARY_OUTPUT_DIRECTORY} MATCHES "build/intermediates/cmake/.*(skeleton|yourvpn).*/")\n'
        "    FIND_PACKAGE(SWIG 3.0 REQUIRED)",
    ),
    (
        'if (NOT ${CMAKE_LIBRARY_OUTPUT_DIRECTORY} MATCHES "build/intermediates/cmake/.*skeleton.*/")\n'
        "    add_library(osslspeedtest SHARED ovpnutil/sslspeed.c)",
        'if (NOT ${CMAKE_LIBRARY_OUTPUT_DIRECTORY} MATCHES "build/intermediates/cmake/.*(skeleton|yourvpn).*/")\n'
        "    add_library(osslspeedtest SHARED ovpnutil/sslspeed.c)",
    ),
])


# ---------- gradle.properties: D8 dex merge ke liye zyada heap ----------
# Run #3 mergeExtDex par OutOfMemoryError se fail hua tha (default heap chhota tha)
gp = ROOT / "gradle.properties"
gp_text = gp.read_text() if gp.exists() else ""
if "org.gradle.jvmargs" not in gp_text:
    gp.write_text(gp_text.rstrip() + "\norg.gradle.jvmargs=-Xmx6g -XX:MaxMetaspaceSize=1g -Dfile.encoding=UTF-8\norg.gradle.parallel=false\n")
    print("patched gradle.properties (heap 6g)")

print("All Sky VPN patches applied.")
