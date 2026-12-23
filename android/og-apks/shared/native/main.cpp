#include <android_native_app_glue.h>
#include <android/native_window.h>
#include "telemetry.hpp"
#include <cstdint>

#ifndef OG_ACCENT
#define OG_ACCENT 0x263746
#endif

static void render(ANativeWindow* window) {
    if (window == nullptr) return;
    if (ANativeWindow_setBuffersGeometry(window, 0, 0, WINDOW_FORMAT_RGBA_8888) != 0) return;
    ANativeWindow_Buffer buffer{};
    if (ANativeWindow_lock(window, &buffer, nullptr) != 0) return;
    const uint32_t color = 0xFF000000u | (static_cast<uint32_t>(OG_ACCENT) & 0x00FFFFFFu);
    auto* pixels = static_cast<uint32_t*>(buffer.bits);
    for (int32_t y = 0; y < buffer.height; ++y) {
        auto* row = pixels + (y * buffer.stride);
        for (int32_t x = 0; x < buffer.width; ++x) row[x] = color;
    }
    ANativeWindow_unlockAndPost(window);
}

static void record(android_app* app, yoro::telemetry::EventKind kind) {
    auto* diagnostics = static_cast<yoro::telemetry::LocalDiagnostics*>(app->userData);
    if (diagnostics != nullptr)
        diagnostics->record(kind, yoro::telemetry::monotonic_time_ns());
}

static void handle_cmd(android_app* app, int32_t cmd) {
    switch (cmd) {
        case APP_CMD_START: record(app, yoro::telemetry::EventKind::ActivityStart); break;
        case APP_CMD_RESUME: record(app, yoro::telemetry::EventKind::ActivityResume); break;
        case APP_CMD_PAUSE: record(app, yoro::telemetry::EventKind::ActivityPause); break;
        case APP_CMD_STOP: record(app, yoro::telemetry::EventKind::ActivityStop); break;
        case APP_CMD_INIT_WINDOW:
            record(app, yoro::telemetry::EventKind::WindowReady);
            if (app->window != nullptr) render(app->window);
            break;
        case APP_CMD_LOW_MEMORY: record(app, yoro::telemetry::EventKind::LowMemory); break;
        case APP_CMD_CONFIG_CHANGED: record(app, yoro::telemetry::EventKind::ConfigurationChanged); break;
        case APP_CMD_DESTROY: record(app, yoro::telemetry::EventKind::ActivityDestroy); break;
        default: break;
    }
}

void android_main(android_app* app) {
    app_dummy();
    yoro::telemetry::LocalDiagnostics diagnostics;
    app->userData = &diagnostics;
    app->onAppCmd = handle_cmd;
    while (true) {
        int events = 0;
        android_poll_source* source = nullptr;
        while (ALooper_pollOnce(-1, nullptr, &events, reinterpret_cast<void**>(&source)) >= 0) {
            if (source != nullptr) source->process(app, source);
            if (app->destroyRequested != 0) return;
        }
    }
}
