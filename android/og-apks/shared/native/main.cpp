#include <android_native_app_glue.h>
#include <android/native_window.h>
#include "telemetry.hpp"
#include <algorithm>
#include <cstdint>
#include <cstring>

#ifndef OG_ACCENT
#define OG_ACCENT 0x263746
#endif
#ifndef OG_PRODUCT_ID
#define OG_PRODUCT_ID 1
#endif

namespace {
using Color = uint32_t;
constexpr Color BG = 0xFF0B1020u;
constexpr Color PANEL = 0xFF151E31u;
constexpr Color PANEL_ALT = 0xFF1B2940u;
constexpr Color WHITE = 0xFFF1F5F9u;
constexpr Color MUTED = 0xFF9AAAC0u;
constexpr Color GREEN = 0xFF54D6A0u;
constexpr Color AMBER = 0xFFF2BD67u;

const char* product_name() {
#if OG_PRODUCT_ID == 2
    return "AEGIS NEXUS";
#elif OG_PRODUCT_ID == 3
    return "OMEGA GENESIS";
#else
    return "NULL VOID FORGE";
#endif
}
const char* product_role() {
#if OG_PRODUCT_ID == 2
    return "DEFENSIVE INTELLIGENCE";
#elif OG_PRODUCT_ID == 3
    return "POLICY AND EVIDENCE LAB";
#else
    return "SECURITY OPERATIONS";
#endif
}
const char* card_one() {
#if OG_PRODUCT_ID == 2
    return "SENTINEL";
#elif OG_PRODUCT_ID == 3
    return "POLICY LAB";
#else
    return "SENTINEL";
#endif
}
const char* card_two() {
#if OG_PRODUCT_ID == 2
    return "EVENT GRAPH";
#elif OG_PRODUCT_ID == 3
    return "EVIDENCE";
#else
    return "TRACKER";
#endif
}
const char* card_three() {
#if OG_PRODUCT_ID == 2
    return "SPIKE WATCH";
#elif OG_PRODUCT_ID == 3
    return "REPLAY";
#else
    return "RESTORER";
#endif
}

// Compact 3x5 uppercase bitmap font. Each character is 15 row-major bits.
uint16_t glyph(char c) {
    switch (c) {
        case 'A': return 0x7B6F; case 'B': return 0x6B6E;
        case 'C': return 0x7247; case 'D': return 0x6B6E;
        case 'E': return 0x73C7; case 'F': return 0x73C4;
        case 'G': return 0x72D7; case 'H': return 0x5BED;
        case 'I': return 0x7497; case 'J': return 0x2497;
        case 'K': return 0x5B6D; case 'L': return 0x4927;
        case 'M': return 0x5FFF; case 'N': return 0x5F7D;
        case 'O': return 0x7B6F; case 'P': return 0x7BC4;
        case 'Q': return 0x7B7B; case 'R': return 0x7BED;
        case 'S': return 0x72CE; case 'T': return 0x7492;
        case 'U': return 0x5B6F; case 'V': return 0x5B6A;
        case 'W': return 0x5B7F; case 'X': return 0x5AAD;
        case 'Y': return 0x5A92; case 'Z': return 0x74A7;
        case '0': return 0x7B7B; case '1': return 0x2697;
        case '2': return 0x72E7; case '3': return 0x72CE;
        case '4': return 0x5BC9; case '5': return 0x73CE;
        case '6': return 0x73EF; case '7': return 0x7492;
        case '8': return 0x7BEF; case '9': return 0x7BCF;
        case '-': return 0x01C0; case '/': return 0x1248;
        case ':': return 0x0410; case '.': return 0x0002;
        default: return 0;
    }
}

void pixel(ANativeWindow_Buffer& b, int x, int y, Color color) {
    if (x < 0 || y < 0 || x >= b.width || y >= b.height) return;
    auto* p = static_cast<uint32_t*>(b.bits);
    p[y * b.stride + x] = color;
}
void fill(ANativeWindow_Buffer& b, int x, int y, int w, int h, Color color) {
    const int x0 = std::max(0, x), y0 = std::max(0, y);
    const int x1 = std::min(b.width, x + w), y1 = std::min(b.height, y + h);
    auto* p = static_cast<uint32_t*>(b.bits);
    for (int yy = y0; yy < y1; ++yy)
        std::fill(p + yy * b.stride + x0, p + yy * b.stride + x1, color);
}
void outline(ANativeWindow_Buffer& b, int x, int y, int w, int h, Color c, int t) {
    fill(b, x, y, w, t, c); fill(b, x, y + h - t, w, t, c);
    fill(b, x, y, t, h, c); fill(b, x + w - t, y, t, h, c);
}
void draw_text(ANativeWindow_Buffer& b, int x, int y, const char* s, int scale, Color color) {
    if (!s) return;
    for (; *s; ++s, x += 4 * scale) {
        const uint16_t bits = glyph(*s);
        for (int yy = 0; yy < 5; ++yy)
            for (int xx = 0; xx < 3; ++xx)
                if ((bits & (1u << (14 - (yy * 3 + xx))) ) != 0)
                    fill(b, x + xx * scale, y + yy * scale, scale, scale, color);
    }
}
void card(ANativeWindow_Buffer& b, int x, int y, int w, int h,
          const char* heading, const char* detail, int scale, Color accent) {
    fill(b, x, y, w, h, PANEL);
    outline(b, x, y, w, h, 0xFF293850u, std::max(1, scale));
    fill(b, x + 12 * scale, y + 13 * scale, 4 * scale, h - 26 * scale, accent);
    draw_text(b, x + 25 * scale, y + 15 * scale, heading, scale, WHITE);
    draw_text(b, x + 25 * scale, y + 34 * scale, detail, std::max(1, scale - 1), MUTED);
}
void render(ANativeWindow* window) {
    if (window == nullptr) return;
    ANativeWindow_setBuffersGeometry(window, 0, 0, WINDOW_FORMAT_RGBA_8888);
    ANativeWindow_Buffer b{};
    if (ANativeWindow_lock(window, &b, nullptr) != 0) return;
    fill(b, 0, 0, b.width, b.height, BG);
    const int unit = std::max(1, std::min(b.width, b.height) / 420);
    const int margin = 18 * unit;
    const int width = b.width - 2 * margin;
    const int titleScale = std::max(2, unit * 3);

    fill(b, 0, 0, b.width, 7 * unit, static_cast<Color>(0xFF000000u | (OG_ACCENT & 0x00FFFFFFu)));
    fill(b, margin, 24 * unit, 38 * unit, 38 * unit,
         static_cast<Color>(0xFF000000u | (OG_ACCENT & 0x00FFFFFFu)));
    fill(b, margin + 8 * unit, 32 * unit, 22 * unit, 5 * unit, WHITE);
    fill(b, margin + 16 * unit, 25 * unit, 5 * unit, 22 * unit, WHITE);
    draw_text(b, margin, 78 * unit, product_name(), titleScale, WHITE);
    draw_text(b, margin, 78 * unit + 9 * titleScale, product_role(), std::max(1, unit * 2), MUTED);

    const int statusY = 125 * unit;
    fill(b, margin, statusY, width, 42 * unit, PANEL_ALT);
    fill(b, margin + 12 * unit, statusY + 15 * unit, 9 * unit, 9 * unit, GREEN);
    draw_text(b, margin + 29 * unit, statusY + 13 * unit, "LOCAL SHELL READY", std::max(1, unit * 2), WHITE);
    draw_text(b, margin + 29 * unit, statusY + 27 * unit, "NO NETWORK COLLECTION", std::max(1, unit), MUTED);

    const int gap = 10 * unit;
    const int cardH = 66 * unit;
    int y = statusY + 58 * unit;
    card(b, margin, y, width, cardH, card_one(), "OBSERVE AND FLAG", unit, static_cast<Color>(0xFF000000u | (OG_ACCENT & 0x00FFFFFFu)));
    y += cardH + gap;
    card(b, margin, y, width, cardH, card_two(), "TRACE AND REVIEW", unit, 0xFF4E9CE8u);
    y += cardH + gap;
    card(b, margin, y, width, cardH, card_three(), "PRESERVE AND RECOVER", unit, 0xFF54D6A0u);
    y += cardH + gap;

    const int panelH = std::max(78 * unit, b.height - y - 58 * unit);
    fill(b, margin, y, width, panelH, PANEL);
    outline(b, margin, y, width, panelH, 0xFF293850u, std::max(1, unit));
    draw_text(b, margin + 13 * unit, y + 13 * unit, "DEMO SIGNAL", std::max(1, unit * 2), WHITE);
    draw_text(b, margin + 13 * unit, y + 29 * unit, "SIMULATED VIEW - NO LIVE FEED", std::max(1, unit), AMBER);
    const int chartTop = y + 48 * unit;
    const int chartBottom = std::min(y + panelH - 12 * unit, chartTop + 38 * unit);
    const int chartWidth = width - 28 * unit;
    for (int i = 0; i < 4; ++i) {
        const int yy = chartTop + i * std::max(1, (chartBottom - chartTop) / 3);
        fill(b, margin + 14 * unit, yy, chartWidth, std::max(1, unit / 2), 0xFF2A3A52u);
    }
    const int values[12] = {18, 23, 20, 29, 25, 34, 30, 38, 32, 43, 37, 46};
    for (int i = 0; i < 11; ++i) {
        const int x0 = margin + 16 * unit + i * (chartWidth - 8 * unit) / 11;
        const int x1 = margin + 16 * unit + (i + 1) * (chartWidth - 8 * unit) / 11;
        const int y0 = chartBottom - values[i] * unit / 2;
        const int y1 = chartBottom - values[i + 1] * unit / 2;
        const int steps = std::max(1, x1 - x0);
        for (int s = 0; s <= steps; ++s) {
            const int yy = y0 + (y1 - y0) * s / steps;
            fill(b, x0 + s, yy, std::max(1, unit), std::max(1, unit), static_cast<Color>(0xFF000000u | (OG_ACCENT & 0x00FFFFFFu)));
        }
    }
    draw_text(b, margin, b.height - 30 * unit, "CONSENT OFF - NO DATA STORED", std::max(1, unit), MUTED);
    ANativeWindow_unlockAndPost(window);
}
void record(android_app* app, yoro::telemetry::EventKind kind) {
    auto* diagnostics = static_cast<yoro::telemetry::LocalDiagnostics*>(app->userData);
    if (diagnostics != nullptr) diagnostics->record(kind, yoro::telemetry::monotonic_time_ns());
}
void handle_cmd(android_app* app, int32_t cmd) {
    switch (cmd) {
        case APP_CMD_START: record(app, yoro::telemetry::EventKind::ActivityStart); break;
        case APP_CMD_RESUME: record(app, yoro::telemetry::EventKind::ActivityResume); break;
        case APP_CMD_PAUSE: record(app, yoro::telemetry::EventKind::ActivityPause); break;
        case APP_CMD_STOP: record(app, yoro::telemetry::EventKind::ActivityStop); break;
        case APP_CMD_INIT_WINDOW:
        case APP_CMD_WINDOW_RESIZED:
        case APP_CMD_CONTENT_RECT_CHANGED:
        case APP_CMD_CONFIG_CHANGED:
            record(app, yoro::telemetry::EventKind::WindowReady);
            if (app->window != nullptr) render(app->window);
            break;
        case APP_CMD_LOW_MEMORY: record(app, yoro::telemetry::EventKind::LowMemory); break;
        case APP_CMD_DESTROY: record(app, yoro::telemetry::EventKind::ActivityDestroy); break;
        default: break;
    }
}
} // namespace

void android_main(android_app* app) {
    app_dummy();
    yoro::telemetry::LocalDiagnostics diagnostics;
    app->userData = &diagnostics;
    app->onAppCmd = handle_cmd;
    while (true) {
        int events = 0;
        android_poll_source* source = nullptr;
        const int ident = ALooper_pollOnce(-1, nullptr, &events, reinterpret_cast<void**>(&source));
        if (ident >= 0 && source != nullptr) source->process(app, source);
        if (app->destroyRequested != 0) return;
    }
}
